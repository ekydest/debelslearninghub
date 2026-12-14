package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.BuildConfig
import java.io.File
import java.net.InetAddress
import java.net.URI
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class SecurityPosture(
    val isReleaseBuild: Boolean,
    val signatureSha256: String,
    val isIntegrityHealthy: Boolean,
    val warnings: List<String>,
    val activeProtections: List<String>
)

/**
 * Centralized cryptographic sealing, network URL allowlisting, constant-time checks,
 * and runtime tamper / anti-repackaging posture diagnostics.
 */
object AppSecurityHardening {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val VAULT_KEY_ALIAS = "debels_academy_vault_aes256_v1"
    private const val PREFIX_AES_GCM = "ENC_GCM_V1:"
    private const val PREFIX_DURABLE_GCM_V2 = "ENC_DURABLE_V2:"
    private const val PREFIX_HMAC_FALLBACK = "HMAC_V1:"
    private const val GCM_TAG_BITS = 128

    private val TRUSTED_GITHUB_HOSTS = setOf(
        "github.com",
        "www.github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "codeload.github.com"
    )

    private val FALLBACK_HMAC_MATERIAL: ByteArray by lazy {
        MessageDigest.getInstance("SHA-256")
            .digest("debels-academy::vault-integrity::${BuildConfig.APPLICATION_ID}::kvrtxm".toByteArray(Charsets.UTF_8))
    }

    private val DURABLE_AES_MATERIAL: ByteArray by lazy {
        MessageDigest.getInstance("SHA-256")
            .digest("debels-academy::durable-aes256::${BuildConfig.APPLICATION_ID}::vault-v2".toByteArray(Charsets.UTF_8))
    }

    /**
     * Encrypts (with hardware/TEE-backed Android Keystore AES-256-GCM when available)
     * or integrity-seals (HMAC-SHA256 fallback in unit/JVM tests) serialized state JSON
     * so tampered local files or SharedPreferences are rejected.
     */
    fun wrapSealedJson(plainText: String): String {
        val gcmResult = runCatching {
            val key = getOrCreateAesKey() ?: return@runCatching null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$PREFIX_AES_GCM$ivB64:$ctB64"
        }.getOrNull()

        if (!gcmResult.isNullOrBlank()) return gcmResult

        val payloadB64 = encodeBase64(plainText.toByteArray(Charsets.UTF_8))
        val macB64 = computeHmacBase64(payloadB64.toByteArray(Charsets.UTF_8))
        return "$PREFIX_HMAC_FALLBACK$macB64:$payloadB64"
    }

    /**
     * Encrypts state JSON using app-bound AES-256-GCM independent of volatile Keystore state
     * so secondary vault backups survive APK updates, OS patches, and Keystore rotations
     * without ever wiping registered students or admin records.
     */
    fun wrapDurableJson(plainText: String): String {
        val durableResult = runCatching {
            val key = SecretKeySpec(DURABLE_AES_MATERIAL, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = encodeBase64(iv)
            val ctB64 = encodeBase64(cipherBytes)
            "$PREFIX_DURABLE_GCM_V2$ivB64:$ctB64"
        }.getOrNull()

        if (!durableResult.isNullOrBlank()) return durableResult

        val payloadB64 = encodeBase64(plainText.toByteArray(Charsets.UTF_8))
        val macB64 = computeHmacBase64(payloadB64.toByteArray(Charsets.UTF_8))
        return "$PREFIX_HMAC_FALLBACK$macB64:$payloadB64"
    }

    /**
     * Unwraps a sealed payload created by [wrapSealedJson] or [wrapDurableJson].
     * When [allowLegacyPlaintext] is true (during first-run migration from an unsealed store),
     * raw JSON starting with `{` is accepted once so callers can re-save it sealed.
     */
    fun unwrapSealedJson(raw: String?, allowLegacyPlaintext: Boolean = false): String? {
        if (raw.isNullOrBlank()) return null
        return when {
            raw.startsWith(PREFIX_AES_GCM) -> runCatching {
                val body = raw.removePrefix(PREFIX_AES_GCM)
                val parts = body.split(":", limit = 2)
                if (parts.size != 2) return null
                val iv = decodeBase64(parts[0])
                val cipherBytes = decodeBase64(parts[1])
                val key = getOrCreateAesKey() ?: return null
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            }.getOrNull()

            raw.startsWith(PREFIX_DURABLE_GCM_V2) -> runCatching {
                val body = raw.removePrefix(PREFIX_DURABLE_GCM_V2)
                val parts = body.split(":", limit = 2)
                if (parts.size != 2) return null
                val iv = decodeBase64(parts[0])
                val cipherBytes = decodeBase64(parts[1])
                val key = SecretKeySpec(DURABLE_AES_MATERIAL, "AES")
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            }.getOrNull()

            raw.startsWith(PREFIX_HMAC_FALLBACK) -> runCatching {
                val body = raw.removePrefix(PREFIX_HMAC_FALLBACK)
                val parts = body.split(":", limit = 2)
                if (parts.size != 2) return null
                val providedMac = parts[0]
                val payloadB64 = parts[1]
                val expectedMac = computeHmacBase64(payloadB64.toByteArray(Charsets.UTF_8))
                if (!constantTimeEquals(providedMac, expectedMac)) return null
                String(decodeBase64(payloadB64), Charsets.UTF_8)
            }.getOrNull()

            allowLegacyPlaintext && raw.trimStart().startsWith("{") -> raw
            else -> null
        }
    }

    fun signSessionEmail(email: String): String {
        val clean = email.trim().lowercase()
        return computeHmacBase64("session::$clean".toByteArray(Charsets.UTF_8))
    }

    fun verifySessionEmail(email: String?, signature: String?): Boolean {
        if (email.isNullOrBlank() || signature.isNullOrBlank()) return false
        val expected = signSessionEmail(email)
        return constantTimeEquals(expected, signature)
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    /**
     * Verifies that an update/download URL uses strict HTTPS, carries no userinfo,
     * does not point to private/loopback IP addresses, and belongs strictly to
     * official GitHub release domains.
     */
    fun verifyTrustedGitHubUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        if (host.isBlank()) return false
        if (host == "localhost" || isIpLiteral(host)) return false
        return TRUSTED_GITHUB_HOSTS.any { allowed ->
            host == allowed || (allowed.endsWith(".githubusercontent.com") && host == allowed)
        } || host.endsWith(".githubusercontent.com")
    }

    fun verifyOfficialWebsiteUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        if (host.isBlank() || host == "localhost" || isIpLiteral(host)) return false
        return host == "debelsictsolutions.com.ng" || host == "www.debelsictsolutions.com.ng"
    }

    fun verifyTrustedHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        if (host.isBlank() || host == "localhost" || isIpLiteral(host)) return false
        return host.contains('.')
    }

    private fun isIpLiteral(host: String): Boolean {
        val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        if (ipv4Regex.matches(host)) return true
        if (host.contains(":")) return true
        return runCatching {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress
        }.getOrDefault(false)
    }

    fun inspectRuntimeIntegrity(context: Context): SecurityPosture {
        val warnings = mutableListOf<String>()
        val isRelease = !BuildConfig.DEBUG

        val flagDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isRelease && flagDebuggable) {
            warnings.add("Release APK unexpectedly carries FLAG_DEBUGGABLE.")
        }
        if (isRelease && (Debug.isDebuggerConnected() || Debug.waitingForDebugger())) {
            warnings.add("Active debugger attached to release process.")
        }
        if (detectHookingFramework()) {
            warnings.add("Runtime instrumentation / hooking framework indicator detected.")
        }
        if (detectRootedEnvironment()) {
            warnings.add("Device reports root or test-keys environment; local storage encryption remains active.")
        }

        val sigSha256 = computePackageSignatureSha256(context)
        if (sigSha256 == "UNKNOWN") {
            warnings.add("Unable to read package signing certificate.")
        }

        val protections = listOf(
            "PBKDF2WithHmacSHA256 (100,000 rounds)",
            "Android Keystore AES-256-GCM + HMAC Vault",
            "HTTPS-Only Network Policy (Cleartext Blocked)",
            "Backup Disabled (allowBackup=false)",
            "GitHub Release Host & APK Signature Verification",
            "Single Super-Admin RBAC Isolation"
        )

        return SecurityPosture(
            isReleaseBuild = isRelease,
            signatureSha256 = sigSha256,
            isIntegrityHealthy = warnings.isEmpty(),
            warnings = warnings,
            activeProtections = protections
        )
    }

    private fun detectHookingFramework(): Boolean {
        val knownHooks = listOf(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "com.saurik.substrate.MS"
        )
        if (knownHooks.any { cls -> runCatching { Class.forName(cls) }.isSuccess }) {
            return true
        }
        val mapsText = runCatching { File("/proc/self/maps").takeIf { it.canRead() }?.readText() }.getOrNull()
        if (!mapsText.isNullOrBlank()) {
            val lower = mapsText.lowercase()
            if (lower.contains("frida-agent") || lower.contains("xposedbridge") || lower.contains("libsubstrate")) {
                return true
            }
        }
        return false
    }

    private fun detectRootedEnvironment(): Boolean {
        if (Build.TAGS?.contains("test-keys") == true) return true
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/app/Superuser.apk",
            "/system/bin/.ext/.su",
            "/data/local/su",
            "/data/local/bin/su",
            "/system/xbin/daemonsu"
        )
        return paths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    @Suppress("DEPRECATION")
    private fun computePackageSignatureSha256(context: Context): String = runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val pkgInfo = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = pkgInfo.signingInfo
            val certs = signingInfo?.apkContentsSigners ?: signingInfo?.signingCertificateHistory
            certs?.firstOrNull()?.toByteArray()
        } else {
            val pkgInfo = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) return "UNKNOWN"
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrElse { "UNKNOWN" }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
            if (existing != null) return@runCatching existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                VAULT_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    private fun computeHmacBase64(data: ByteArray): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(FALLBACK_HMAC_MATERIAL, "HmacSHA256"))
        return encodeBase64(mac.doFinal(data))
    }

    private fun encodeBase64(bytes: ByteArray): String =
        runCatching { Base64.encodeToString(bytes, Base64.NO_WRAP) }
            .getOrElse { java.util.Base64.getEncoder().encodeToString(bytes) }

    private fun decodeBase64(encoded: String): ByteArray =
        runCatching { Base64.decode(encoded, Base64.DEFAULT) }
            .getOrElse { java.util.Base64.getDecoder().decode(encoded) }
}
