package com.example.auth

import android.content.Context
import android.util.Base64
import android.util.Patterns
import com.example.data.model.UserRole
import com.example.security.AppSecurityHardening
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val uid: String,
    val email: String,
    val fullName: String,
    val role: UserRole,
    val externalFirebaseUid: String? = null
)

/**
 * Manages salted password hashes, brute-force protection, super-admin bootstrap,
 * and persistent sign-in sessions across restarts. Works alongside Firebase Auth
 * so Email/Password authentication and Super Admin role access work reliably
 * even when the Firebase Email/Password provider is disabled or offline.
 */
class LocalAuthManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val random = SecureRandom()

    init {
        ensureSuperAdminSeeded()
    }

    fun isSuperAdminEmail(email: String?): Boolean {
        val clean = normalizeEmail(email.orEmpty())
        return clean == SUPER_ADMIN_EMAIL
    }

    fun getActiveSessionEmail(): String? {
        val raw = prefs.getString(KEY_ACTIVE_EMAIL, null)?.trim() ?: return null
        if (raw.isBlank()) return null
        val sig = prefs.getString(KEY_ACTIVE_EMAIL_SIG, null)
        // Verify HMAC signature on active session email; migrate legacy unsigned session once if vault not yet sealed
        if (sig == null && !prefs.getBoolean(KEY_AUTH_SEALED_INITIALIZED, false)) {
            setActiveSessionEmail(raw)
            return raw
        }
        return if (AppSecurityHardening.verifySessionEmail(raw, sig)) {
            raw
        } else {
            clearSession()
            null
        }
    }

    fun setActiveSessionEmail(email: String?) {
        val editor = prefs.edit()
        if (email.isNullOrBlank()) {
            editor.remove(KEY_ACTIVE_EMAIL)
            editor.remove(KEY_ACTIVE_EMAIL_SIG)
        } else {
            val clean = normalizeEmail(email)
            editor.putString(KEY_ACTIVE_EMAIL, clean)
            editor.putString(KEY_ACTIVE_EMAIL_SIG, AppSecurityHardening.signSessionEmail(clean))
        }
        editor.apply()
    }

    fun clearSession() {
        setActiveSessionEmail(null)
    }

    fun getAccount(email: String): LocalAccount? {
        val clean = normalizeEmail(email)
        val obj = readAccountsMap().optJSONObject(clean) ?: return null
        val canonicalUid = if (isSuperAdminEmail(clean)) {
            CANONICAL_SUPER_ADMIN_ID
        } else {
            obj.optString("uid", "").ifBlank { deterministicUid(clean) }
        }
        val storedRole = UserRole.fromRaw(obj.optString("role", UserRole.STUDENT.name))
        val resolvedRole = if (isSuperAdminEmail(clean)) {
            UserRole.SUPER_ADMIN
        } else if (storedRole == UserRole.SUPER_ADMIN) {
            UserRole.STUDENT
        } else {
            storedRole
        }
        return LocalAccount(
            uid = canonicalUid,
            email = clean,
            fullName = obj.optString("fullName", defaultDisplayName(clean)),
            role = resolvedRole,
            externalFirebaseUid = obj.optString("externalFirebaseUid", "").ifBlank { null }
        )
    }

    fun getAllAccounts(): List<LocalAccount> {
        val root = readAccountsMap()
        val list = mutableListOf<LocalAccount>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val email = keys.next()
            getAccount(email)?.let { list.add(it) }
        }
        return list.sortedBy { it.email }
    }

    fun registerAccount(
        fullName: String,
        email: String,
        password: String
    ): Result<LocalAccount> {
        val cleanEmail = normalizeEmail(email)
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name (at least 2 characters)."))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters long."))
        }
        val accounts = readAccountsMap()
        if (accounts.has(cleanEmail)) {
            return Result.failure(IllegalStateException("An account with $cleanEmail already exists. Please sign in."))
        }

        val role = if (isSuperAdminEmail(cleanEmail)) UserRole.SUPER_ADMIN else UserRole.STUDENT
        val uid = deterministicUid(cleanEmail)
        val salt = generateSalt()
        val hash = hashPassword(password, salt)

        val record = JSONObject().apply {
            put("uid", uid)
            put("email", cleanEmail)
            put("fullName", cleanName.take(100))
            put("role", role.name)
            put("salt", salt)
            put("passwordHash", hash)
            put("createdAtMs", System.currentTimeMillis())
        }
        accounts.put(cleanEmail, record)
        saveAccountsMap(accounts)
        setActiveSessionEmail(cleanEmail)

        return Result.success(LocalAccount(uid = uid, email = cleanEmail, fullName = cleanName.take(100), role = role))
    }

    fun verifyCredentials(email: String, password: String): Result<LocalAccount> {
        val cleanEmail = normalizeEmail(email)
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        // Brute-force cooldown check
        val lockUntil = prefs.getLong(lockKey(cleanEmail), 0L)
        val now = System.currentTimeMillis()
        if (lockUntil > now) {
            val waitSec = ((lockUntil - now) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Too many failed login attempts. Try again in ${waitSec}s."))
        }

        ensureSuperAdminSeeded()
        val accounts = readAccountsMap()
        val record = accounts.optJSONObject(cleanEmail)
            ?: return Result.failure(IllegalStateException("No account found for $cleanEmail. Tap 'Register' above to create an account."))

        val salt = record.optString("salt", "")
        val expectedHash = record.optString("passwordHash", "")
        if (expectedHash.isBlank()) {
            return Result.failure(IllegalStateException("This account uses Google Sign-In. Tap 'Continue with Google' above to sign in."))
        }
        val matches = verifyPasswordAgainstStored(password, salt, expectedHash)

        if (!matches) {
            val fails = prefs.getInt(failCountKey(cleanEmail), 0) + 1
            val editor = prefs.edit().putInt(failCountKey(cleanEmail), fails)
            if (fails >= MAX_FAILED_ATTEMPTS) {
                editor.putLong(lockKey(cleanEmail), now + LOCKOUT_DURATION_MS)
                editor.putInt(failCountKey(cleanEmail), 0)
            }
            editor.apply()
            return Result.failure(IllegalStateException("Incorrect password for $cleanEmail."))
        }

        // Transparently upgrade legacy SHA-256 hashes to PBKDF2WithHmacSHA256 on verified login
        if (!expectedHash.startsWith(PBKDF2_PREFIX)) {
            val upgradedSalt = generateSalt()
            record.put("salt", upgradedSalt)
            record.put("passwordHash", hashPassword(password, upgradedSalt))
            record.put("updatedAtMs", now)
            accounts.put(cleanEmail, record)
            saveAccountsMap(accounts)
        }

        prefs.edit()
            .remove(failCountKey(cleanEmail))
            .remove(lockKey(cleanEmail))
            .apply()

        val canonicalUid = if (isSuperAdminEmail(cleanEmail)) {
            CANONICAL_SUPER_ADMIN_ID
        } else {
            record.optString("uid", "").ifBlank { deterministicUid(cleanEmail) }
        }
        val storedRole = UserRole.fromRaw(record.optString("role", UserRole.STUDENT.name))
        val resolvedRole = when {
            isSuperAdminEmail(cleanEmail) -> UserRole.SUPER_ADMIN
            storedRole == UserRole.SUPER_ADMIN -> UserRole.STUDENT
            else -> storedRole
        }
        val account = LocalAccount(
            uid = canonicalUid,
            email = cleanEmail,
            fullName = record.optString("fullName", defaultDisplayName(cleanEmail)),
            role = resolvedRole,
            externalFirebaseUid = record.optString("externalFirebaseUid", "").ifBlank { null }
        )
        setActiveSessionEmail(cleanEmail)
        return Result.success(account)
    }

    fun syncExternalAccount(
        email: String,
        fullName: String?,
        passwordIfKnown: String?,
        preferredUid: String? = null
    ): LocalAccount {
        val cleanEmail = normalizeEmail(email)
        val accounts = readAccountsMap()
        val existing = accounts.optJSONObject(cleanEmail)
        val existingRole = UserRole.fromRaw(existing?.optString("role"))
        val role = when {
            isSuperAdminEmail(cleanEmail) -> UserRole.SUPER_ADMIN
            existing != null && existingRole != UserRole.SUPER_ADMIN -> existingRole
            else -> UserRole.STUDENT
        }
        // Keep primary academy UID immutable across Email/Password and Google Sign-In
        val canonicalUid = if (isSuperAdminEmail(cleanEmail)) {
            CANONICAL_SUPER_ADMIN_ID
        } else {
            existing?.optString("uid")?.takeIf { it.isNotBlank() }
                ?: deterministicUid(cleanEmail)
        }
        val externalUid = preferredUid?.takeIf { it.isNotBlank() && it != canonicalUid }
            ?: existing?.optString("externalFirebaseUid")?.takeIf { it.isNotBlank() }

        val resolvedName = fullName?.trim()?.takeIf { it.isNotBlank() }
            ?: existing?.optString("fullName")?.takeIf { it.isNotBlank() }
            ?: defaultDisplayName(cleanEmail)

        val salt = existing?.optString("salt")?.takeIf { it.isNotBlank() } ?: generateSalt()
        val hash = if (!passwordIfKnown.isNullOrBlank()) {
            hashPassword(passwordIfKnown, salt)
        } else {
            existing?.optString("passwordHash").orEmpty()
        }

        val updated = (existing ?: JSONObject()).apply {
            put("uid", canonicalUid)
            if (!externalUid.isNullOrBlank()) {
                put("externalFirebaseUid", externalUid)
            }
            put("email", cleanEmail)
            put("fullName", resolvedName.take(100))
            put("role", role.name)
            put("salt", salt)
            if (hash.isNotBlank()) put("passwordHash", hash)
        }
        accounts.put(cleanEmail, updated)
        saveAccountsMap(accounts)
        setActiveSessionEmail(cleanEmail)
        return LocalAccount(
            uid = canonicalUid,
            email = cleanEmail,
            fullName = resolvedName.take(100),
            role = role,
            externalFirebaseUid = externalUid
        )
    }

    fun changePassword(
        email: String,
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        val cleanEmail = normalizeEmail(email)
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters long."))
        }
        if (newPassword == DEFAULT_ADMIN_SEED && isSuperAdminEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please choose a stronger personal password instead of the default one."))
        }
        val verify = verifyCredentials(cleanEmail, currentPassword)
        if (verify.isFailure) {
            return Result.failure(IllegalStateException("Current password is incorrect."))
        }
        val accounts = readAccountsMap()
        val record = accounts.optJSONObject(cleanEmail)
            ?: return Result.failure(IllegalStateException("Account not found."))
        val newSalt = generateSalt()
        val newHash = hashPassword(newPassword, newSalt)
        record.put("salt", newSalt)
        record.put("passwordHash", newHash)
        record.put("updatedAtMs", System.currentTimeMillis())
        accounts.put(cleanEmail, record)
        saveAccountsMap(accounts)
        return Result.success(Unit)
    }

    fun updateRole(email: String, newRole: UserRole) {
        val cleanEmail = normalizeEmail(email)
        if (isSuperAdminEmail(cleanEmail)) return
        val accounts = readAccountsMap()
        val record = accounts.optJSONObject(cleanEmail) ?: return
        val enforced = if (newRole == UserRole.SUPER_ADMIN) UserRole.STUDENT else newRole
        record.put("role", enforced.name)
        accounts.put(cleanEmail, record)
        saveAccountsMap(accounts)
    }

    private fun ensureSuperAdminSeeded() {
        val accounts = readAccountsMap()
        var dirty = false
        val existingAdmin = accounts.optJSONObject(SUPER_ADMIN_EMAIL)
        if (existingAdmin == null) {
            val salt = generateSalt()
            val hash = hashPassword(DEFAULT_ADMIN_SEED, salt)
            accounts.put(
                SUPER_ADMIN_EMAIL,
                JSONObject().apply {
                    put("uid", CANONICAL_SUPER_ADMIN_ID)
                    put("email", SUPER_ADMIN_EMAIL)
                    put("fullName", "Debels Super Admin")
                    put("role", UserRole.SUPER_ADMIN.name)
                    put("salt", salt)
                    put("passwordHash", hash)
                    put("createdAtMs", System.currentTimeMillis())
                }
            )
            dirty = true
        } else {
            val currentAdminUid = existingAdmin.optString("uid", "")
            if (currentAdminUid != CANONICAL_SUPER_ADMIN_ID) {
                if (currentAdminUid.isNotBlank() && existingAdmin.optString("externalFirebaseUid", "").isBlank()) {
                    existingAdmin.put("externalFirebaseUid", currentAdminUid)
                }
                existingAdmin.put("uid", CANONICAL_SUPER_ADMIN_ID)
                existingAdmin.put("role", UserRole.SUPER_ADMIN.name)
                accounts.put(SUPER_ADMIN_EMAIL, existingAdmin)
                dirty = true
            }
        }
        // Prevent any non-super-admin account from holding SUPER_ADMIN while keeping INSTRUCTOR/ADMIN/STUDENT
        val keys = accounts.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (normalizeEmail(k) != SUPER_ADMIN_EMAIL) {
                val rec = accounts.optJSONObject(k)
                if (rec != null && rec.optString("role") == UserRole.SUPER_ADMIN.name) {
                    rec.put("role", UserRole.STUDENT.name)
                    accounts.put(k, rec)
                    dirty = true
                }
            }
        }
        if (dirty) saveAccountsMap(accounts)
    }

    /**
     * Ensures cloud-synced student accounts are also present in the local directory
     * without overwriting existing passwords or mutating existing primary IDs.
     */
    fun upsertDirectoryStudentsFromCloud(entries: List<Triple<String, String, String>>) {
        if (entries.isEmpty()) return
        synchronized(vaultLock) {
            val accounts = readAccountsMap()
            var dirty = false
            entries.forEach { (rawEmail, fullName, cloudUid) ->
                val cleanEmail = normalizeEmail(rawEmail)
                if (cleanEmail.isBlank() || isSuperAdminEmail(cleanEmail)) return@forEach
                val existing = accounts.optJSONObject(cleanEmail)
                if (existing == null) {
                    val rec = JSONObject().apply {
                        put("uid", deterministicUid(cleanEmail))
                        if (cloudUid.isNotBlank()) put("externalFirebaseUid", cloudUid)
                        put("email", cleanEmail)
                        put("fullName", fullName.ifBlank { defaultDisplayName(cleanEmail) }.take(100))
                        put("role", UserRole.STUDENT.name)
                        put("salt", generateSalt())
                        put("passwordHash", "")
                        put("createdAtMs", System.currentTimeMillis())
                    }
                    accounts.put(cleanEmail, rec)
                    dirty = true
                } else if (cloudUid.isNotBlank() && existing.optString("externalFirebaseUid", "").isBlank()) {
                    existing.put("externalFirebaseUid", cloudUid)
                    accounts.put(cleanEmail, existing)
                    dirty = true
                }
            }
            if (dirty) saveAccountsMap(accounts)
        }
    }

    private fun readAccountsMap(): JSONObject = synchronized(vaultLock) {
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null)
        val allowLegacy = !prefs.getBoolean(KEY_AUTH_SEALED_INITIALIZED, false)
        val unwrappedPrimary = AppSecurityHardening.unwrapSealedJson(raw, allowLegacyPlaintext = allowLegacy)
        if (!unwrappedPrimary.isNullOrBlank()) {
            val parsed = runCatching { JSONObject(unwrappedPrimary) }.getOrNull()
            if (parsed != null) {
                if ((allowLegacy && raw?.trimStart()?.startsWith("{") == true) ||
                    prefs.getString(KEY_ACCOUNTS_DURABLE_BACKUP, null).isNullOrBlank()
                ) {
                    saveAccountsMap(parsed)
                }
                return@synchronized parsed
            }
        }

        // Recover seamlessly from durable update-proof encrypted backup if primary Keystore vault rotated
        val rawBackup = prefs.getString(KEY_ACCOUNTS_DURABLE_BACKUP, null)
        val unwrappedBackup = AppSecurityHardening.unwrapSealedJson(rawBackup, allowLegacyPlaintext = false)
        if (!unwrappedBackup.isNullOrBlank()) {
            val recovered = runCatching { JSONObject(unwrappedBackup) }.getOrNull()
            if (recovered != null) {
                saveAccountsMap(recovered)
                return@synchronized recovered
            }
        }

        return@synchronized JSONObject()
    }

    private fun saveAccountsMap(obj: JSONObject) = synchronized(vaultLock) {
        val serialized = obj.toString()
        val sealed = AppSecurityHardening.wrapSealedJson(serialized)
        val durable = AppSecurityHardening.wrapDurableJson(serialized)
        prefs.edit()
            .putString(KEY_ACCOUNTS_JSON, sealed)
            .putString(KEY_ACCOUNTS_DURABLE_BACKUP, durable)
            .putBoolean(KEY_AUTH_SEALED_INITIALIZED, true)
            .commit()
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPassword(password: String, salt: String): String {
        return runCatching {
            val saltBytes = runCatching { Base64.decode(salt, Base64.DEFAULT) }
                .getOrElse { salt.toByteArray(Charsets.UTF_8) }
            val spec = PBEKeySpec(password.toCharArray(), saltBytes, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val derived = factory.generateSecret(spec).encoded
            spec.clearPassword()
            "$PBKDF2_PREFIX$PBKDF2_ITERATIONS:${Base64.encodeToString(derived, Base64.NO_WRAP)}"
        }.getOrElse {
            hashPasswordLegacySha256(password, salt)
        }
    }

    private fun verifyPasswordAgainstStored(password: String, salt: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return if (storedHash.startsWith(PBKDF2_PREFIX)) {
            val parts = storedHash.removePrefix(PBKDF2_PREFIX).split(":", limit = 2)
            if (parts.size != 2) return false
            val iterations = parts[0].toIntOrNull()?.coerceIn(10_000, 300_000) ?: PBKDF2_ITERATIONS
            val expectedB64 = parts[1]
            runCatching {
                val saltBytes = runCatching { Base64.decode(salt, Base64.DEFAULT) }
                    .getOrElse { salt.toByteArray(Charsets.UTF_8) }
                val spec = PBEKeySpec(password.toCharArray(), saltBytes, iterations, PBKDF2_KEY_BITS)
                val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                val derived = factory.generateSecret(spec).encoded
                spec.clearPassword()
                val actualB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
                constantTimeEquals(expectedB64, actualB64)
            }.getOrDefault(false)
        } else {
            val actualLegacy = hashPasswordLegacySha256(password, salt)
            constantTimeEquals(storedHash, actualLegacy)
        }
    }

    private fun hashPasswordLegacySha256(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$salt:$password".toByteArray(Charsets.UTF_8)
        repeat(LEGACY_HASH_ROUNDS) {
            digest.reset()
            current = digest.digest(current + salt.toByteArray(Charsets.UTF_8))
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        AppSecurityHardening.constantTimeEquals(a, b)

    private fun failCountKey(email: String) = "fail_count_${email.hashCode()}"
    private fun lockKey(email: String) = "lock_until_${email.hashCode()}"

    companion object {
        const val SUPER_ADMIN_EMAIL = "debelstutorials@gmail.com"
        const val CANONICAL_SUPER_ADMIN_ID = "usr_debelstutorials_gmail_com"
        private const val DEFAULT_ADMIN_SEED = "12345"
        private const val PREFS_NAME = "debels_secure_auth"
        private const val KEY_ACCOUNTS_JSON = "accounts_v1"
        private const val KEY_ACCOUNTS_DURABLE_BACKUP = "accounts_durable_v2"
        private const val KEY_ACTIVE_EMAIL = "active_session_email"
        private const val KEY_ACTIVE_EMAIL_SIG = "active_session_email_sig"
        private const val KEY_AUTH_SEALED_INITIALIZED = "auth_vault_sealed_v1"
        private const val PBKDF2_PREFIX = "pbkdf2_v2:"
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 256
        private const val LEGACY_HASH_ROUNDS = 2500
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
        private val vaultLock = Any()

        fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.US)

        fun deterministicUid(email: String): String {
            val normalized = normalizeEmail(email)
            if (normalized == SUPER_ADMIN_EMAIL) return CANONICAL_SUPER_ADMIN_ID
            val clean = normalized.replace(Regex("[^a-z0-9]"), "_")
            return "usr_${clean.take(40)}"
        }

        fun defaultDisplayName(email: String): String {
            val clean = normalizeEmail(email)
            return when (clean) {
                SUPER_ADMIN_EMAIL -> "Debels Super Admin"
                else -> clean.substringBefore("@")
                    .split('.', '_', '-')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part ->
                        part.replaceFirstChar { ch -> ch.uppercase(Locale.US) }
                    }
                    .ifBlank { "Debels Scholar" }
            }
        }
    }
}
