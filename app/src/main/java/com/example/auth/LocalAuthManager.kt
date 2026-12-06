package com.example.auth

import android.content.Context
import android.util.Base64
import android.util.Patterns
import com.example.data.model.UserRole
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

data class LocalAccount(
    val uid: String,
    val email: String,
    val fullName: String,
    val role: UserRole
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
        return clean == SUPER_ADMIN_EMAIL || clean == SECONDARY_SUPER_ADMIN_EMAIL
    }

    fun getActiveSessionEmail(): String? {
        val raw = prefs.getString(KEY_ACTIVE_EMAIL, null)?.trim()
        return raw?.takeIf { it.isNotBlank() }
    }

    fun setActiveSessionEmail(email: String?) {
        val editor = prefs.edit()
        if (email.isNullOrBlank()) {
            editor.remove(KEY_ACTIVE_EMAIL)
        } else {
            editor.putString(KEY_ACTIVE_EMAIL, normalizeEmail(email))
        }
        editor.apply()
    }

    fun clearSession() {
        setActiveSessionEmail(null)
    }

    fun getAccount(email: String): LocalAccount? {
        val clean = normalizeEmail(email)
        val obj = readAccountsMap().optJSONObject(clean) ?: return null
        return LocalAccount(
            uid = obj.optString("uid", deterministicUid(clean)),
            email = clean,
            fullName = obj.optString("fullName", defaultDisplayName(clean)),
            role = if (isSuperAdminEmail(clean)) UserRole.SUPER_ADMIN else UserRole.fromRaw(obj.optString("role"))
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
            ?: return Result.failure(IllegalStateException("No account found for $cleanEmail. Tap 'New student? Register account' to sign up."))

        val salt = record.optString("salt", "")
        val expectedHash = record.optString("passwordHash", "")
        val actualHash = hashPassword(password, salt)

        if (!constantTimeEquals(expectedHash, actualHash)) {
            val fails = prefs.getInt(failCountKey(cleanEmail), 0) + 1
            val editor = prefs.edit().putInt(failCountKey(cleanEmail), fails)
            if (fails >= MAX_FAILED_ATTEMPTS) {
                editor.putLong(lockKey(cleanEmail), now + LOCKOUT_DURATION_MS)
                editor.putInt(failCountKey(cleanEmail), 0)
            }
            editor.apply()
            return Result.failure(IllegalStateException("Incorrect password for $cleanEmail."))
        }

        prefs.edit()
            .remove(failCountKey(cleanEmail))
            .remove(lockKey(cleanEmail))
            .apply()

        val account = LocalAccount(
            uid = record.optString("uid", deterministicUid(cleanEmail)),
            email = cleanEmail,
            fullName = record.optString("fullName", defaultDisplayName(cleanEmail)),
            role = if (isSuperAdminEmail(cleanEmail)) UserRole.SUPER_ADMIN else UserRole.fromRaw(record.optString("role"))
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
        val role = if (isSuperAdminEmail(cleanEmail)) {
            UserRole.SUPER_ADMIN
        } else {
            UserRole.fromRaw(existing?.optString("role"))
        }
        val uid = preferredUid?.takeIf { it.isNotBlank() }
            ?: existing?.optString("uid")?.takeIf { it.isNotBlank() }
            ?: deterministicUid(cleanEmail)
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
            put("uid", uid)
            put("email", cleanEmail)
            put("fullName", resolvedName.take(100))
            put("role", role.name)
            put("salt", salt)
            if (hash.isNotBlank()) put("passwordHash", hash)
        }
        accounts.put(cleanEmail, updated)
        saveAccountsMap(accounts)
        setActiveSessionEmail(cleanEmail)
        return LocalAccount(uid = uid, email = cleanEmail, fullName = resolvedName.take(100), role = role)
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
        record.put("role", newRole.name)
        accounts.put(cleanEmail, record)
        saveAccountsMap(accounts)
    }

    private fun ensureSuperAdminSeeded() {
        val accounts = readAccountsMap()
        if (!accounts.has(SUPER_ADMIN_EMAIL)) {
            val salt = generateSalt()
            val hash = hashPassword(DEFAULT_ADMIN_SEED, salt)
            accounts.put(
                SUPER_ADMIN_EMAIL,
                JSONObject().apply {
                    put("uid", deterministicUid(SUPER_ADMIN_EMAIL))
                    put("email", SUPER_ADMIN_EMAIL)
                    put("fullName", "Debels Super Admin")
                    put("role", UserRole.SUPER_ADMIN.name)
                    put("salt", salt)
                    put("passwordHash", hash)
                    put("createdAtMs", System.currentTimeMillis())
                }
            )
            saveAccountsMap(accounts)
        }
    }

    private fun readAccountsMap(): JSONObject {
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
    }

    private fun saveAccountsMap(obj: JSONObject) {
        prefs.edit().putString(KEY_ACCOUNTS_JSON, obj.toString()).apply()
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$salt:$password".toByteArray(Charsets.UTF_8)
        repeat(HASH_ROUNDS) {
            digest.reset()
            current = digest.digest(current + salt.toByteArray(Charsets.UTF_8))
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    private fun failCountKey(email: String) = "fail_count_${email.hashCode()}"
    private fun lockKey(email: String) = "lock_until_${email.hashCode()}"

    companion object {
        const val SUPER_ADMIN_EMAIL = "debelstutorials@gmail.com"
        const val SECONDARY_SUPER_ADMIN_EMAIL = "destinyabels@gmail.com"
        private const val DEFAULT_ADMIN_SEED = "12345"
        private const val PREFS_NAME = "debels_secure_auth"
        private const val KEY_ACCOUNTS_JSON = "accounts_v1"
        private const val KEY_ACTIVE_EMAIL = "active_session_email"
        private const val HASH_ROUNDS = 2500
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L

        fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.US)

        fun deterministicUid(email: String): String {
            val clean = normalizeEmail(email).replace(Regex("[^a-z0-9]"), "_")
            return "usr_${clean.take(40)}"
        }

        fun defaultDisplayName(email: String): String {
            val clean = normalizeEmail(email)
            return when (clean) {
                SUPER_ADMIN_EMAIL, SECONDARY_SUPER_ADMIN_EMAIL -> "Debels Super Admin"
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
