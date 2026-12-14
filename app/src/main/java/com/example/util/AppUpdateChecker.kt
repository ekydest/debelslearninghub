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
import com.example.R
import com.example.data.model.CmsContent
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
    val statusDetail: String,
    val activeRepository: String = BuildConfig.GITHUB_REPOSITORY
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
    const val CMS_SLUG_GITHUB_REPO_CONFIG = "github-repo-config"
    const val CMS_DOC_ID_GITHUB_REPO_CONFIG = "cms_github_repo_config"
    const val CMS_SLUG_APP_RELEASE_PREFIX = "app-release-"

    private const val UPDATE_PREFS = "debels_app_updater_prefs"
    private const val KEY_LAST_CHECK_MS = "last_auto_check_ms"
    private const val KEY_SKIPPED_VERSION = "skipped_version_name"
    private const val KEY_CONFIGURED_REPO = "configured_github_repo"
    private const val MIN_AUTO_CHECK_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes on resume
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB safety cap
    private const val MIN_APK_BYTES = 100L * 1024L // 100 KB sanity minimum
    private const val MAX_REDIRECTS = 8

    private val FALLBACK_REPO_CANDIDATES = listOf(
        "destinyabels/debels-tech-academy",
        "destinyabels/debels-tech-academy-android",
        "debelstutorials/debels-tech-academy"
    )

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

    fun normalizeGitHubRepo(raw: String?): String? {
        val cleaned = raw?.trim().orEmpty()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("https://www.github.com/")
            .removePrefix("https://api.github.com/repos/")
            .trim('/')
            .substringBefore("/releases")
            .substringBefore("/tags")
            .removeSuffix(".git")
            .trim()
        return cleaned.takeIf { REPO_SLUG_REGEX.matches(it) }
    }

    fun getConfiguredGitHubRepo(context: Context): String {
        val saved = runCatching {
            context.applicationContext
                .getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_CONFIGURED_REPO, null)
        }.getOrNull()?.let(::normalizeGitHubRepo)
        if (!saved.isNullOrBlank()) return saved

        val buildRepo = normalizeGitHubRepo(BuildConfig.GITHUB_REPOSITORY)
        if (!buildRepo.isNullOrBlank()) return buildRepo

        val resRepo = runCatching {
            normalizeGitHubRepo(context.getString(R.string.github_repository))
        }.getOrNull()
        return resRepo ?: FALLBACK_REPO_CANDIDATES.first()
    }

    fun setConfiguredGitHubRepo(context: Context, rawRepo: String?): String? {
        val prefs = context.applicationContext.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        val normalized = normalizeGitHubRepo(rawRepo)
        if (normalized == null) {
            prefs.edit().remove(KEY_CONFIGURED_REPO).apply()
            return null
        }
        prefs.edit().putString(KEY_CONFIGURED_REPO, normalized).apply()
        return normalized
    }

    fun resolveCandidateRepos(context: Context? = null, preferredRepo: String? = null): List<String> {
        val candidates = LinkedHashSet<String>()
        normalizeGitHubRepo(preferredRepo)?.let(candidates::add)
        if (context != null) {
            candidates.add(getConfiguredGitHubRepo(context))
            runCatching { normalizeGitHubRepo(context.getString(R.string.github_repository)) }
                .getOrNull()?.let(candidates::add)
        }
        normalizeGitHubRepo(BuildConfig.GITHUB_REPOSITORY)?.let(candidates::add)
        FALLBACK_REPO_CANDIDATES.forEach(candidates::add)
        return candidates.toList()
    }

    fun extractRepoOverrideFromCms(cmsContent: List<CmsContent>): String? {
        val item = cmsContent.firstOrNull {
            it.published && it.slug.equals(CMS_SLUG_GITHUB_REPO_CONFIG, ignoreCase = true)
        } ?: return null
        return normalizeGitHubRepo(item.title) ?: normalizeGitHubRepo(item.subtitle)
    }

    fun parseCmsReleaseEntries(
        cmsContent: List<CmsContent>,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): List<ReleaseIssueEntry> {
        val currentClean = currentVersion.removePrefix("v").trim()
        return cmsContent
            .filter {
                it.published && it.slug.startsWith(CMS_SLUG_APP_RELEASE_PREFIX, ignoreCase = true)
            }
            .mapNotNull { item ->
                val rawTag = item.slug.removePrefix(CMS_SLUG_APP_RELEASE_PREFIX).trim()
                    .ifBlank { item.title.trim() }
                val versionClean = rawTag.removePrefix("v").removePrefix("V").trim()
                if (versionClean.isBlank() || !versionClean.first().isDigit()) return@mapNotNull null
                val tagName = if (rawTag.startsWith("v", ignoreCase = true)) rawTag else "v$versionClean"
                val candidateUrl = item.subtitle.trim()
                val isTrustedDirect = candidateUrl.endsWith(".apk", ignoreCase = true) &&
                    (AppSecurityHardening.verifyTrustedGitHubUrl(candidateUrl) ||
                        AppSecurityHardening.verifyOfficialWebsiteUrl(candidateUrl))
                val isTrustedPage = AppSecurityHardening.verifyTrustedGitHubUrl(candidateUrl) ||
                    AppSecurityHardening.verifyOfficialWebsiteUrl(candidateUrl)
                val fallbackPage = "https://github.com/${normalizeGitHubRepo(BuildConfig.GITHUB_REPOSITORY) ?: FALLBACK_REPO_CANDIDATES.first()}/releases"
                val safeUrl = if (isTrustedPage) candidateUrl else fallbackPage
                val isNewer = isVersionGreater(versionClean, currentClean)
                val isCurrent = versionClean.equals(currentClean, ignoreCase = true)
                val releaseInfo = ReleaseInfo(
                    versionName = versionClean,
                    tagName = tagName,
                    releaseNotes = item.body.ifBlank { "Cloud-published update v$versionClean." }.trim(),
                    downloadUrl = safeUrl,
                    htmlPageUrl = if (isTrustedPage && !isTrustedDirect) safeUrl else fallbackPage,
                    assetName = if (isTrustedDirect) safeUrl.substringAfterLast('/') else "",
                    assetSizeBytes = 0L,
                    isDirectApk = isTrustedDirect
                )
                ReleaseIssueEntry(
                    versionName = versionClean,
                    tagName = tagName,
                    title = item.title.ifBlank { "Debels Tech Academy $tagName" },
                    summaryNotes = releaseInfo.releaseNotes,
                    publishedAt = "Cloud Sync",
                    isNewerThanInstalled = isNewer,
                    isCurrentVersion = isCurrent,
                    releaseInfo = releaseInfo
                )
            }
            .sortedWith { a, b ->
                when {
                    isVersionGreater(a.versionName, b.versionName) -> -1
                    isVersionGreater(b.versionName, a.versionName) -> 1
                    else -> 0
                }
            }
    }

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

    fun parseSingleReleaseJson(json: JSONObject, repoSlug: String = BuildConfig.GITHUB_REPOSITORY): ReleaseInfo? {
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
            return null
        }
        val tagName = json.optString("tag_name").trim()
        if (tagName.isBlank()) return null

        val cleanRepo = normalizeGitHubRepo(repoSlug) ?: FALLBACK_REPO_CANDIDATES.first()
        val defaultReleasesPage = "https://github.com/$cleanRepo/releases"

        val releaseNotes = json.optString("body")
            .ifBlank { "New features, modular AI lessons, and security updates available." }
            .trim()

        val rawPageUrl = json.optString("html_url").ifBlank { defaultReleasesPage }
        val safePageUrl = if (AppSecurityHardening.verifyTrustedGitHubUrl(rawPageUrl)) rawPageUrl else defaultReleasesPage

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

        val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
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

    fun parseReleaseIssuesJson(
        rawArrayJson: String,
        currentVersion: String = BuildConfig.VERSION_NAME,
        repoSlug: String = BuildConfig.GITHUB_REPOSITORY
    ): List<ReleaseIssueEntry> {
        val currentClean = currentVersion.removePrefix("v").trim()
        val arr = runCatching { JSONArray(rawArrayJson) }.getOrNull() ?: return emptyList()
        val list = mutableListOf<ReleaseIssueEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val info = parseSingleReleaseJson(obj, repoSlug) ?: continue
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

    /**
     * Parses GitHub's public `https://github.com/<owner>/<repo>/releases.atom` feed so release checks
     * continue working even if `api.github.com` returns HTTP 403 unauthenticated rate-limit errors.
     */
    fun parseAtomReleasesXml(
        atomXml: String,
        repoSlug: String,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): List<ReleaseIssueEntry> {
        val cleanRepo = normalizeGitHubRepo(repoSlug) ?: return emptyList()
        val currentClean = currentVersion.removePrefix("v").trim()
        val entryRegex = Regex("""<entry>(.*?)</entry>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val linkRegex = Regex("""<link[^>]*href="([^"]+)"[^>]*/?>""", RegexOption.IGNORE_CASE)
        val updatedRegex = Regex("""<updated[^>]*>(.*?)</updated>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val contentRegex = Regex("""<content[^>]*>(.*?)</content>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        val parsed = mutableListOf<ReleaseIssueEntry>()
        for (match in entryRegex.findAll(atomXml)) {
            val block = match.groupValues[1]
            val rawLink = linkRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val tagFromLink = rawLink.substringAfterLast('/', "").trim()
            val rawTitle = decodeXmlEntities(titleRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty())
            val tagName = when {
                tagFromLink.isNotBlank() && tagFromLink.any(Char::isDigit) -> tagFromLink
                rawTitle.startsWith("v", ignoreCase = true) -> rawTitle.substringBefore(' ').trim()
                else -> rawTitle.split(Regex("\\s+")).firstOrNull { it.any(Char::isDigit) }?.trim().orEmpty()
            }
            if (tagName.isBlank()) continue
            val versionName = tagName.removePrefix("v").removePrefix("V").trim()
            if (versionName.isBlank() || !versionName.first().isDigit()) continue

            val safeHtmlUrl = if (AppSecurityHardening.verifyTrustedGitHubUrl(rawLink)) {
                rawLink
            } else {
                "https://github.com/$cleanRepo/releases/tag/$tagName"
            }
            val rawContent = contentRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val notes = decodeXmlEntities(rawContent)
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""</(p|li|h[1-6]|div)>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""<li[^>]*>""", RegexOption.IGNORE_CASE), "• ")
                .replace(Regex("""<[^>]+>"""), "")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
                .ifBlank { "Debels Tech Academy $tagName release available on GitHub." }
            val publishedDate = updatedRegex.find(block)?.groupValues?.getOrNull(1)?.trim()?.take(10).orEmpty()
                .ifBlank { "Recent" }

            val isNewer = isVersionGreater(versionName, currentClean)
            val isCurrent = versionName.equals(currentClean, ignoreCase = true)
            val info = ReleaseInfo(
                versionName = versionName,
                tagName = tagName,
                releaseNotes = notes,
                downloadUrl = safeHtmlUrl,
                htmlPageUrl = safeHtmlUrl,
                assetName = "",
                assetSizeBytes = 0L,
                isDirectApk = false
            )
            parsed.add(
                ReleaseIssueEntry(
                    versionName = versionName,
                    tagName = tagName,
                    title = rawTitle.ifBlank { "Debels Tech Academy $tagName" },
                    summaryNotes = notes,
                    publishedAt = publishedDate,
                    isNewerThanInstalled = isNewer,
                    isCurrentVersion = isCurrent,
                    releaseInfo = info
                )
            )
        }
        return parsed
    }

    private fun decodeXmlEntities(input: String): String = input
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")

    fun bundledFallbackCatalog(
        currentVersion: String = BuildConfig.VERSION_NAME,
        activeRepo: String = BuildConfig.GITHUB_REPOSITORY
    ): ReleaseIssuesCatalog {
        val verClean = currentVersion.removePrefix("v").trim()
        val cleanRepo = normalizeGitHubRepo(activeRepo) ?: FALLBACK_REPO_CANDIDATES.first()
        val releasesPage = "https://github.com/$cleanRepo/releases"
        val fallbackEntry = ReleaseIssueEntry(
            versionName = verClean,
            tagName = "v$verClean",
            title = "Debels Tech Academy v$verClean",
            summaryNotes = """
                • Modular 3-Level Course Architecture (Courses → Modules → Submodules)
                • Firebase AI Logic + App Check Lesson Script, Summary & Quiz Engine
                • Automated Lesson-to-Video Studio (TTS narration + 960x544 slides + MP4)
                • Resilient GitHub Release Auto-Updater & Cloud Release Sync ($cleanRepo)
                • Locked Super Admin ID & Update-Safe Student Database Preservation
            """.trimIndent(),
            publishedAt = "Installed",
            isNewerThanInstalled = false,
            isCurrentVersion = true,
            releaseInfo = ReleaseInfo(
                versionName = verClean,
                tagName = "v$verClean",
                releaseNotes = "Installed build v$verClean.",
                downloadUrl = releasesPage,
                htmlPageUrl = releasesPage,
                assetName = "",
                assetSizeBytes = 0L,
                isDirectApk = false
            )
        )
        return ReleaseIssuesCatalog(
            entries = listOf(fallbackEntry),
            latestUpdate = null,
            isOfflineFallback = true,
            statusDetail = "Tap 'Load Update Issues' with internet connected to fetch live release fixes.",
            activeRepository = cleanRepo
        )
    }

    suspend fun fetchReleaseIssuesAndUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME,
        context: Context? = null,
        preferredRepo: String? = null,
        cmsEntries: List<CmsContent> = emptyList()
    ): ReleaseIssuesCatalog = withContext(Dispatchers.IO) {
        val cmsRepoOverride = extractRepoOverrideFromCms(cmsEntries)
        if (context != null && cmsRepoOverride != null) {
            setConfiguredGitHubRepo(context, cmsRepoOverride)
        }
        val cmsReleaseEntries = parseCmsReleaseEntries(cmsEntries, currentVersion)
        val candidates = resolveCandidateRepos(context, preferredRepo ?: cmsRepoOverride)
        val primaryRepo = candidates.firstOrNull() ?: FALLBACK_REPO_CANDIDATES.first()

        var lastHttpCode: Int? = null
        var lastErrorMsg: String? = null

        for (repo in candidates) {
            val apiResult = fetchReleasesFromGitHubApi(repo, currentVersion)
            when (apiResult) {
                is RepoFetchOutcome.Found -> {
                    val merged = mergeReleaseEntries(apiResult.entries, cmsReleaseEntries)
                    val latestUpdate = merged.firstOrNull { it.isNewerThanInstalled }?.releaseInfo
                    return@withContext ReleaseIssuesCatalog(
                        entries = merged,
                        latestUpdate = latestUpdate,
                        isOfflineFallback = false,
                        statusDetail = if (latestUpdate != null) {
                            "New update v${latestUpdate.versionName} ready from $repo (${merged.size} releases loaded)."
                        } else {
                            "Connected to $repo (${merged.size} releases loaded). App v$currentVersion is up to date."
                        },
                        activeRepository = repo
                    )
                }
                is RepoFetchOutcome.EmptyButReachable -> {
                    val tagEntries = fetchTagsFallback(repo, currentVersion)
                    if (tagEntries.isNotEmpty() || cmsReleaseEntries.isNotEmpty()) {
                        val merged = mergeReleaseEntries(tagEntries, cmsReleaseEntries)
                        val latestUpdate = merged.firstOrNull { it.isNewerThanInstalled }?.releaseInfo
                        return@withContext ReleaseIssuesCatalog(
                            entries = merged,
                            latestUpdate = latestUpdate,
                            isOfflineFallback = false,
                            statusDetail = if (latestUpdate != null) {
                                "Detected v${latestUpdate.versionName} tag on $repo."
                            } else {
                                "Connected to $repo. App v$currentVersion is up to date."
                            },
                            activeRepository = repo
                        )
                    }
                }
                is RepoFetchOutcome.HttpFailure -> {
                    lastHttpCode = apiResult.code
                    // Try public Atom feed when REST API returns 403 rate-limit or 404/error
                    val atomEntries = fetchAtomFeedFallback(repo, currentVersion)
                    if (atomEntries.isNotEmpty()) {
                        val hydrated = hydrateAtomApkAsset(atomEntries, repo)
                        val merged = mergeReleaseEntries(hydrated, cmsReleaseEntries)
                        val latestUpdate = merged.firstOrNull { it.isNewerThanInstalled }?.releaseInfo
                        return@withContext ReleaseIssuesCatalog(
                            entries = merged,
                            latestUpdate = latestUpdate,
                            isOfflineFallback = false,
                            statusDetail = if (latestUpdate != null) {
                                "New update v${latestUpdate.versionName} loaded from $repo releases feed."
                            } else {
                                "Loaded ${merged.size} releases from $repo. App v$currentVersion is up to date."
                            },
                            activeRepository = repo
                        )
                    }
                }
                is RepoFetchOutcome.NetworkFailure -> {
                    lastErrorMsg = apiResult.message
                }
            }
        }

        if (cmsReleaseEntries.isNotEmpty()) {
            val latestCms = cmsReleaseEntries.firstOrNull { it.isNewerThanInstalled }?.releaseInfo
            return@withContext ReleaseIssuesCatalog(
                entries = cmsReleaseEntries,
                latestUpdate = latestCms,
                isOfflineFallback = false,
                statusDetail = if (latestCms != null) {
                    "Update v${latestCms.versionName} synced from Academy Cloud Release Feed."
                } else {
                    "Synced ${cmsReleaseEntries.size} release notes from Academy Cloud."
                },
                activeRepository = primaryRepo
            )
        }

        val diagnostic = when {
            lastHttpCode == 404 ->
                "GitHub repo '$primaryRepo' returned HTTP 404 (make repository Public or publish Release v$currentVersion on GitHub). Showing bundled v$currentVersion notes."
            lastHttpCode == 403 ->
                "GitHub API rate limit reached (HTTP 403). Showing bundled v$currentVersion release notes."
            lastHttpCode != null ->
                "GitHub release check returned HTTP $lastHttpCode for $primaryRepo. Showing bundled v$currentVersion notes."
            !lastErrorMsg.isNullOrBlank() ->
                "Offline or GitHub unreachable ($lastErrorMsg)."
            else ->
                "Showing installed v$currentVersion release notes."
        }
        bundledFallbackCatalog(currentVersion, primaryRepo).copy(statusDetail = diagnostic)
    }

    private sealed interface RepoFetchOutcome {
        data class Found(val entries: List<ReleaseIssueEntry>) : RepoFetchOutcome
        data object EmptyButReachable : RepoFetchOutcome
        data class HttpFailure(val code: Int) : RepoFetchOutcome
        data class NetworkFailure(val message: String) : RepoFetchOutcome
    }

    private fun fetchReleasesFromGitHubApi(repo: String, currentVersion: String): RepoFetchOutcome {
        val listUrl = "https://api.github.com/repos/$repo/releases?per_page=8"
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(listUrl)) {
            return RepoFetchOutcome.NetworkFailure("Blocked untrusted URL")
        }
        var connection: HttpsURLConnection? = null
        return try {
            connection = (URL(listUrl).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 7000
                readTimeout = 7000
            }
            val code = connection.responseCode
            if (code == 200) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val entries = parseReleaseIssuesJson(body, currentVersion, repo)
                if (entries.isNotEmpty()) RepoFetchOutcome.Found(entries) else RepoFetchOutcome.EmptyButReachable
            } else {
                RepoFetchOutcome.HttpFailure(code)
            }
        } catch (e: Exception) {
            Log.w("AppUpdateChecker", "GitHub API fetch failed for $repo: ${e.message}")
            RepoFetchOutcome.NetworkFailure(e.localizedMessage ?: "network error")
        } finally {
            connection?.disconnect()
        }
    }

    private fun fetchTagsFallback(repo: String, currentVersion: String): List<ReleaseIssueEntry> {
        val tagsUrl = "https://api.github.com/repos/$repo/tags?per_page=5"
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(tagsUrl)) return emptyList()
        var conn: HttpsURLConnection? = null
        return try {
            conn = (URL(tagsUrl).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode != 200) return emptyList()
            val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            val currentClean = currentVersion.removePrefix("v").trim()
            val list = mutableListOf<ReleaseIssueEntry>()
            for (i in 0 until arr.length()) {
                val tagName = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                val versionClean = tagName.removePrefix("v").removePrefix("V").trim()
                if (versionClean.isBlank() || !versionClean.first().isDigit()) continue
                val pageUrl = "https://github.com/$repo/releases/tag/$tagName"
                val probedApk = probeDirectApkUrl(repo, tagName)
                val info = ReleaseInfo(
                    versionName = versionClean,
                    tagName = tagName,
                    releaseNotes = "Tagged release $tagName on GitHub ($repo).",
                    downloadUrl = probedApk ?: pageUrl,
                    htmlPageUrl = pageUrl,
                    assetName = probedApk?.substringAfterLast('/').orEmpty(),
                    assetSizeBytes = 0L,
                    isDirectApk = probedApk != null
                )
                list.add(
                    ReleaseIssueEntry(
                        versionName = versionClean,
                        tagName = tagName,
                        title = "Debels Tech Academy $tagName",
                        summaryNotes = info.releaseNotes,
                        publishedAt = "GitHub Tag",
                        isNewerThanInstalled = isVersionGreater(versionClean, currentClean),
                        isCurrentVersion = versionClean.equals(currentClean, ignoreCase = true),
                        releaseInfo = info
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchAtomFeedFallback(repo: String, currentVersion: String): List<ReleaseIssueEntry> {
        val atomUrl = "https://github.com/$repo/releases.atom"
        if (!AppSecurityHardening.verifyTrustedGitHubUrl(atomUrl)) return emptyList()
        var conn: HttpsURLConnection? = null
        return try {
            conn = (URL(atomUrl).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/atom+xml, application/xml, text/xml")
                setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 7000
                readTimeout = 7000
            }
            if (conn.responseCode == 200) {
                val xml = conn.inputStream.bufferedReader().use { it.readText() }
                parseAtomReleasesXml(xml, repo, currentVersion)
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    private fun hydrateAtomApkAsset(entries: List<ReleaseIssueEntry>, repo: String): List<ReleaseIssueEntry> {
        val first = entries.firstOrNull() ?: return entries
        if (!first.isNewerThanInstalled || first.releaseInfo.isDirectApk) return entries
        val probed = probeDirectApkUrl(repo, first.tagName) ?: return entries
        val updatedInfo = first.releaseInfo.copy(
            downloadUrl = probed,
            assetName = probed.substringAfterLast('/'),
            isDirectApk = true
        )
        return listOf(first.copy(releaseInfo = updatedInfo)) + entries.drop(1)
    }

    private fun probeDirectApkUrl(repo: String, tagName: String): String? {
        val candidates = listOf(
            "https://github.com/$repo/releases/download/$tagName/debels-tech-academy-$tagName-release.apk",
            "https://github.com/$repo/releases/download/$tagName/debels-tech-academy-$tagName.apk"
        )
        for (candidate in candidates) {
            if (!AppSecurityHardening.verifyTrustedGitHubUrl(candidate)) continue
            var conn: HttpsURLConnection? = null
            try {
                conn = (URL(candidate).openConnection() as HttpsURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    setRequestProperty("User-Agent", "DebelsTechAcademy-Android/${BuildConfig.VERSION_NAME}")
                    connectTimeout = 4000
                    readTimeout = 4000
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_OK || code in 300..399) {
                    return candidate
                }
            } catch (_: Exception) {
                // Ignore probe failure and continue
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun mergeReleaseEntries(
        primary: List<ReleaseIssueEntry>,
        secondary: List<ReleaseIssueEntry>
    ): List<ReleaseIssueEntry> {
        if (secondary.isEmpty()) return primary
        val map = LinkedHashMap<String, ReleaseIssueEntry>()
        primary.forEach { map[it.versionName] = it }
        secondary.forEach { entry ->
            val existing = map[entry.versionName]
            if (existing == null || (!existing.releaseInfo.isDirectApk && entry.releaseInfo.isDirectApk)) {
                map[entry.versionName] = entry
            }
        }
        return map.values.toList()
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
        context: Context? = null
    ): ReleaseInfo? = withContext(Dispatchers.IO) {
        val catalog = fetchReleaseIssuesAndUpdates(currentVersion = currentVersion, context = context)
        catalog.latestUpdate
    }

    suspend fun downloadVerifiedApk(
        context: Context,
        releaseInfo: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        val trustedDownload = AppSecurityHardening.verifyTrustedGitHubUrl(releaseInfo.downloadUrl) ||
            AppSecurityHardening.verifyOfficialWebsiteUrl(releaseInfo.downloadUrl)
        if (!releaseInfo.isDirectApk || !trustedDownload) {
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
            while (redirects < MAX_REDIRECTS) {
                val trustedRedirect = AppSecurityHardening.verifyTrustedGitHubUrl(currentUrl) ||
                    AppSecurityHardening.verifyOfficialWebsiteUrl(currentUrl)
                if (!trustedRedirect) {
                    return@withContext ApkDownloadResult.InvalidApk("Blocked redirect to untrusted domain.")
                }
                val conn = (URL(currentUrl).openConnection() as HttpsURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/octet-stream, */*")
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
                        return@withContext ApkDownloadResult.NetworkError("Empty redirect location while downloading APK.")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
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

            if (redirects >= MAX_REDIRECTS) {
                destFile.delete()
                return@withContext ApkDownloadResult.NetworkError("Too many redirects while downloading APK.")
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
        val trusted = AppSecurityHardening.verifyTrustedGitHubUrl(url) ||
            AppSecurityHardening.verifyOfficialWebsiteUrl(url)
        if (!trusted) {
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
