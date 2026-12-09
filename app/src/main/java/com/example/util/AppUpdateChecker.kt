package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.security.AppSecurityHardening
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlPageUrl: String,
    val assetName: String,
    val assetSizeBytes: Long,
    val isDirectApk: Boolean
)

data class ReleaseIssueEntry(
    val versionName: String,
    val tagName: String,
    val title: String,
    val summaryNotes: String,
    val publishedAt: String,
    val isNewerThanInstalled: Boolean,
    val isCurrentVersion: Boolean,
    val releaseInfo: ReleaseInfo
)

data class ReleaseIssuesCatalog(
    val entries: List<ReleaseIssueEntry>,
    val latestUpdate: ReleaseInfo?,
    val isOfflineFallback: Boolean,
    val statusDetail: String
)

sealed interface ApkDownloadResult {
    data class Ready(val apkFile: File) : ApkDownloadResult
    data class InvalidApk(val reason: String) : ApkDownloadResult
    data class NetworkError(val reason: String) : ApkDownloadResult
}

sealed interface ApkInstallDispatchResult {
    data object LaunchedInstaller : ApkInstallDispatchResult
    data object NeedsInstallPermission : ApkInstallDispatchResult
    data class Failed(val reason: String) : ApkInstallDispatchResult
}

object AppUpdateChecker {
    private const val GITHUB_RELEASES_API = "https://api.github.com/repos/destinyabels/debels-tech-academy/releases/latest"
    private const val GITHUB_RELEASES_LIST_API = "https://api.github.com/repos/destinyabels/debels-tech-academy/releases?per_page=8"
    private const val GITHUB_RELEASES_PAGE = "https://github.com/destinyabels/debels-tech-academy/releases"
    private const val UPDATE_PREFS = "debels_app_updater_prefs"
    private const val KEY_LAST_CHECK_MS = "last_auto_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version_name"
    private const val MIN_AUTO_CHECK_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes on resume
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
    private const val MIN_APK_BYTES = 100L * 1024L // 100 KB sanity minimum

    fun shouldAutoCheckOnResume(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        val lastMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        return (System.currentTimeMillis() - lastMs) >= MIN_AUTO_CHECK_INTERVAL_MS
    }

    fun recordCheckCompleted(context: Context) {
        context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
            .apply()
    }

    fun isVersionSkipped(context: Context, versionName: String): Boolean {
        val skipped = context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SKIPPED_VERSION, null)
        return skipped != null && skipped.equals(versionName.removePrefix("v").trim(), ignoreCase = true)
    }

    fun markVersionSkipped(context: Context, versionName: String) {
        context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKIPPED_VERSION, versionName.removePrefix("v").trim())
            .apply()
    }

    fun clearSkippedVersion(context: Context) {
        context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SKIPPED_VERSION)
            .apply()
    }

    fun parseSingleReleaseJson(json: JSONObject): ReleaseInfo? {
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
            return null
        }
        val tagName = json.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val releaseNotes = json.optString("body")
            .ifBlank { "New features, certificate improvements, and security updates available." }
            .trim()

        val rawPageUrl = json.optString("html_url").ifBlank { GITHUB_RELEASES_PAGE }
        val safePageUrl = if (AppSecurityHardening.verifyTrustedGitHubUrl(rawPageUrl)) rawPageUrl else GITHUB_RELEASES_PAGE

        var bestApkUrl: String? = null
        var bestApkName = ""
        var bestApkSize = 0L

        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val download = asset.optString("browser_download_url").trim()
                val size = asset.optLong("size", 0L)
                if (name.endsWith(".apk", ignoreCase = true) && AppSecurityHardening.verifyTrustedGitHubUrl(download)) {
                    bestApkUrl = download
                    bestApkName = name
                    bestApkSize = size
                    if (name.contains("release", ignoreCase = true)) {
                        break
                    }
                }
            }
        }

        val remoteVersion = tagName.removePrefix("v").trim()
        return ReleaseInfo(
            versionName = remoteVersion,
            tagName = tagName,
            releaseNotes = releaseNotes,
            downloadUrl = bestApkUrl ?: safePageUrl,
            htmlPageUrl = safePageUrl,
            assetName = bestApkName,
            assetSizeBytes = bestApkSize,
            isDirectApk = bestApkUrl != null
        )
    }

    fun parseReleaseIssuesJson(rawArrayJson: String, currentVersion: String = BuildConfig.VERSION_NAME): List<ReleaseIssueEntry> {
        val currentClean = currentVersion.removePrefix("v").trim()
        val arr = runCatching { JSONArray(rawArrayJson) }.getOrNull() ?: return emptyList()
        val list = mutableListOf<ReleaseIssueEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val info = parseSingleReleaseJson(obj) ?: continue
            val title = obj.optString("name").ifBlank { "Debels Tech Academy ${info.tagName}" }.trim()
            val publishedRaw = obj.optString("published_at").ifBlank { obj.optString("created_at") }.take(10)
            val isNewer = isVersionGreater(info.versionName, currentClean)
            val isCurrent = info.versionName.equals(currentClean, ignoreCase = true)
            list.add(
                ReleaseIssueEntry(
                    versionName = info.versionName,
                    tagName = info.tagName,
                    title = title,
                    summaryNotes = info.releaseNotes,
                    publishedAt = publishedRaw.ifBlank { "Recent" },
                    isNewerThanInstalled = isNewer,
                    isCurrentVersion = isCurrent,
                    releaseInfo = info
                )
            )
        }
        return list
    }

    fun bundledFallbackCatalog(currentVersion: String = BuildConfig.VERSION_NAME): ReleaseIssuesCatalog {
        val verClean = currentVersion.removePrefix("v").trim()
        val fallbackEntry = ReleaseIssueEntry(
            versionName = verClean,
            tagName = "v$verClean",
            title = "Debels Tech Academy v$verClean",
            summaryNotes = """
                • Locked Super Admin account ID across Email/Password and Google Sign-In
                • Preserved all registered students, payments & certificates across updates
                • Startup auto-update verification & Student Update Issues loader
                • Official certificate verification via debelsictsolutions.com.ng
            """.trimIndent(),
            publishedAt = "Installed",
            isNewerThanInstalled = false,
            isCurrentVersion = true,
            releaseInfo = ReleaseInfo(
                versionName = verClean,
                tagName = "v$verClean",
                releaseNotes = "Installed build v$verClean.",
                downloadUrl = GITHUB_RELEASES_PAGE,
                htmlPageUrl = GITHUB_RELEASES_PAGE,
                assetName = "",
                assetSizeBytes = 0L,
                isDirectApk = false
            )
        )
        return ReleaseIssuesCatalog(
            entries = listOf(fallbackEntry),
            latestUpdate = null,
            isOfflineFallback = true,
            statusDetail = "Tap 'Load Update Issues' with internet connected to fetch live release fixes."
        )
    }

    suspend fun fetchReleaseIssuesAndUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): ReleaseIssuesCatalog = withContext(Dispatchers.IO) {
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(GITHUB_RELEASES_LIST_API)) {
            return@withContext bundledFallbackCatalog(currentVersion)
        }
        var connection: HttpsURLConnection? = null
        try {
            val url = URL(GITHUB_RELEASES_LIST_API)
            connection = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 7000
                readTimeout = 7000
            }
            if (connection.responseCode == 200) {
                val responseJson = connection.inputStream.bufferedReader().use { it.readText() }
                val entries = parseReleaseIssuesJson(responseJson, currentVersion)
                val latestUpdate = entries.firstOrNull { it.isNewerThanInstalled }?.releaseInfo
                    ?: checkForUpdate(currentVersion)
                if (entries.isEmpty()) {
                    bundledFallbackCatalog(currentVersion).copy(
                        latestUpdate = latestUpdate,
                        isOfflineFallback = false,
                        statusDetail = if (latestUpdate != null) {
                            "Update v${latestUpdate.versionName} is ready to install on startup."
                        } else {
                            "You are running the latest version (v$currentVersion)."
                        }
                    )
                } else {
                    ReleaseIssuesCatalog(
                        entries = entries,
                        latestUpdate = latestUpdate,
                        isOfflineFallback = false,
                        statusDetail = if (latestUpdate != null) {
                            "New update v${latestUpdate.versionName} detected (${entries.size} releases loaded)."
                        } else {
                            "Loaded ${entries.size} release issue changelogs. App v$currentVersion is up to date."
                        }
                    )
                }
            } else {
                bundledFallbackCatalog(currentVersion).copy(
                    statusDetail = "Could not load remote release issues (HTTP ${connection.responseCode})."
                )
            }
        } catch (e: Exception) {
            Log.w("AppUpdateChecker", "Failed to load release issues: ${e.message}")
            bundledFallbackCatalog(currentVersion).copy(
                statusDetail = "Offline or GitHub unreachable (${e.localizedMessage ?: "network error"})."
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun checkForUpdate(currentVersion: String = BuildConfig.VERSION_NAME): ReleaseInfo? = withContext(Dispatchers.IO) {
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(GITHUB_RELEASES_API)) return@withContext null
        var connection: HttpsURLConnection? = null
        try {
            val url = URL(GITHUB_RELEASES_API)
            connection = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 7000
                readTimeout = 7000
            }

            if (connection.responseCode == 200) {
                val responseJson = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseJson)
                val parsed = parseSingleReleaseJson(json) ?: return@withContext null
                val currentClean = currentVersion.removePrefix("v").trim()
                if (isVersionGreater(parsed.versionName, currentClean)) parsed else null
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("AppUpdateChecker", "Failed to check for updates: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadVerifiedApk(
        context: Context,
        releaseInfo: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!releaseInfo.isDirectApk || !AppSecurityHardening.verifyTrustedGitHubUrl(releaseInfo.downloadUrl)) {
            return@withContext ApkDownloadResult.InvalidApk("Untrusted or non-APK download URL.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale APKs before downloading
        updatesDir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile && oldFile.name.endsWith(".apk")) {
                oldFile.delete()
            }
        }
        val safeVersion = releaseInfo.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val destFile = File(updatesDir, "debels-academy-$safeVersion.apk")

        var currentUrl = releaseInfo.downloadUrl
        var redirects = 0
        var activeConn: HttpsURLConnection? = null

        try {
            while (redirects < 6) {
                if (!AppSecurityHardening.verifyTrustedGitHubUrl(currentUrl)) {
                    return@withContext ApkDownloadResult.InvalidApk("Blocked redirect to untrusted domain.")
                }
                val conn = (URL(currentUrl).openConnection() as HttpsURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream")
                    setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                activeConn = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    conn.disconnect()
                    if (location.isBlank()) {
                        return@withContext ApkDownloadResult.NetworkError("Empty redirect location from GitHub.")
                    }
                    val nextUrl = URL(URL(currentUrl), location).toString()
                    currentUrl = nextUrl
                    redirects++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext ApkDownloadResult.NetworkError("Server returned HTTP $code while downloading update.")
                }

                val expectedTotal = conn.contentLengthLong.takeIf { it > 0 } ?: releaseInfo.assetSizeBytes
                if (expectedTotal > MAX_APK_BYTES) {
                    return@withContext ApkDownloadResult.InvalidApk("APK file exceeds maximum allowed package size.")
                }

                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)
                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                destFile.delete()
                                return@withContext ApkDownloadResult.InvalidApk("Downloaded APK exceeded safety size cap.")
                            }
                            output.write(buffer, 0, read)
                            if (expectedTotal > 0L) {
                                onProgress((downloaded.toFloat() / expectedTotal.toFloat()).coerceIn(0.02f, 0.99f))
                            }
                        }
                    }
                }
                break
            }

            if (!destFile.exists() || destFile.length() < MIN_APK_BYTES) {
                destFile.delete()
                return@withContext ApkDownloadResult.InvalidApk("Downloaded APK is incomplete or too small.")
            }

            // Verify ZIP / APK magic header ('P','K',0x03,0x04)
            val header = ByteArray(4)
            destFile.inputStream().use { it.read(header) }
            val isZipMagic = header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
            if (!isZipMagic) {
                destFile.delete()
                return@withContext ApkDownloadResult.InvalidApk("Downloaded file failed APK archive integrity check.")
            }

            // Verify matching applicationId and non-downgrade versionCode
            val archiveInfo = getPackageArchiveInfoCompat(context, destFile)
            if (archiveInfo == null) {
                destFile.delete()
                return@withContext ApkDownloadResult.InvalidApk("Unable to parse downloaded APK manifest.")
            }
            if (archiveInfo.packageName != context.packageName) {
                destFile.delete()
                return@withContext ApkDownloadResult.InvalidApk("Package ID mismatch (${archiveInfo.packageName}); install blocked for security.")
            }
            val newVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }
            if (newVersionCode < BuildConfig.VERSION_CODE.toLong()) {
                destFile.delete()
                return@withContext ApkDownloadResult.InvalidApk("Blocked potential version downgrade (APK vCode $newVersionCode).")
            }

            onProgress(1f)
            ApkDownloadResult.Ready(destFile)
        } catch (e: Exception) {
            destFile.delete()
            ApkDownloadResult.NetworkError(e.message ?: "Network error while downloading APK.")
        } finally {
            activeConn?.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageArchiveInfoCompat(context: Context, apkFile: File) = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }
    }.getOrNull()

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(intent)
            }
        }
    }

    fun installDownloadedApk(context: Context, apkFile: File): ApkInstallDispatchResult {
        if (!apkFile.exists()) return ApkInstallDispatchResult.Failed("Update APK file not found.")
        if (!canInstallPackages(context)) return ApkInstallDispatchResult.NeedsInstallPermission
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            ApkInstallDispatchResult.LaunchedInstaller
        }.getOrElse { err ->
            ApkInstallDispatchResult.Failed(
                (err.message ?: "Unable to launch package installer.") +
                    " If an earlier test build conflicts, uninstall the older app first."
            )
        }
    }

    fun isVersionGreater(remote: String, current: String): Boolean {
        try {
            val remoteParts = remote.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val currentParts = current.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        } catch (_: Exception) {
            return false
        }
    }

    fun openDownloadPage(context: Context, url: String) {
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(url)) {
            Log.w("AppUpdateChecker", "Blocked untrusted update URL: $url")
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("AppUpdateChecker", "Failed to open update URL", e)
        }
    }
}
