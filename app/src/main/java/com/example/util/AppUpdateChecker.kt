package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ReleaseInfo(
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

object AppUpdateChecker {
    private const val GITHUB_RELEASES_API = "https://api.github.com/repos/destinyabels/debels-tech-academy/releases/latest"
    private const val GITHUB_RELEASES_PAGE = "https://github.com/destinyabels/debels-tech-academy/releases"

    suspend fun checkForUpdate(currentVersion: String): ReleaseInfo? = withContext(Dispatchers.IO) {
        var connection: HttpsURLConnection? = null
        try {
            val url = URL(GITHUB_RELEASES_API)
            connection = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android")
                connectTimeout = 5000
                readTimeout = 5000
            }

            if (connection.responseCode == 200) {
                val responseJson = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseJson)

                val tagName = json.optString("tag_name").trim()
                if (tagName.isBlank()) return@withContext null

                val releaseNotes = json.optString("body")
                    .ifBlank { "New bug fixes and improvements available." }
                    .trim()

                val pageUrl = json.optString("html_url").ifBlank { GITHUB_RELEASES_PAGE }
                var apkDownloadUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        val download = asset.optString("browser_download_url")
                        if (name.endsWith(".apk", ignoreCase = true) && download.isNotBlank()) {
                            apkDownloadUrl = download
                            if (name.contains("release", ignoreCase = true)) {
                                break
                            }
                        }
                    }
                }

                val remoteVersion = tagName.removePrefix("v").trim()
                val currentClean = currentVersion.removePrefix("v").trim()

                if (isVersionGreater(remoteVersion, currentClean)) {
                    ReleaseInfo(
                        versionName = remoteVersion,
                        releaseNotes = releaseNotes,
                        downloadUrl = apkDownloadUrl ?: pageUrl
                    )
                } else {
                    null
                }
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

    private fun isVersionGreater(remote: String, current: String): Boolean {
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
