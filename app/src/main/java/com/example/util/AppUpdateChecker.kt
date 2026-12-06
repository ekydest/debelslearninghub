package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        try {
            val url = URL(GITHUB_RELEASES_API)
            val connection = url.openConnection() as HttpsURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "DebelsTechAcademy-Android")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            if (connection.responseCode == 200) {
                val responseJson = connection.inputStream.bufferedReader().use { it.readText() }
                val tagRegex = """"tag_name"\s*:\s*"([^"]+)"""".toRegex()
                val bodyRegex = """"body"\s*:\s*"([^"]+)"""".toRegex()
                val htmlUrlRegex = """"html_url"\s*:\s*"([^"]+)"""".toRegex()

                val tagName = tagRegex.find(responseJson)?.groupValues?.get(1)?.trim() ?: return@withContext null
                val releaseNotes = bodyRegex.find(responseJson)?.groupValues?.get(1)?.trim() ?: "New bug fixes and improvements available."
                val downloadUrl = htmlUrlRegex.find(responseJson)?.groupValues?.get(1)?.trim() ?: GITHUB_RELEASES_PAGE

                val remoteVersion = tagName.removePrefix("v").trim()
                val currentClean = currentVersion.removePrefix("v").trim()

                if (isVersionGreater(remoteVersion, currentClean)) {
                    ReleaseInfo(versionName = remoteVersion, releaseNotes = releaseNotes, downloadUrl = downloadUrl)
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("AppUpdateChecker", "Failed to check for updates: ${e.message}")
            null
        }
    }

    private fun isVersionGreater(remote: String, current: String): Boolean {
        try {
            val remoteParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
            val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
        } catch (_: Exception) {}
        return remote != current
    }

    fun openDownloadPage(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("AppUpdateChecker", "Failed to open update URL", e)
        }
    }
}
