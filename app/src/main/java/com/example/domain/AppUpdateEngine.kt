package com.example.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val displayVersion: String,
    val title: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val publishedAt: String
) {
    /** Always prefer the direct verified APK URL when present, otherwise open the GitHub Release page. */
    val preferredOpenUrl: String
        get() = apkDownloadUrl?.takeIf { AppUpdateEngine.isTrustedGitHubUrl(it) }
            ?: releasePageUrl

    val formattedApkSize: String?
        get() = if (apkSizeBytes <= 0L) null else {
            val mb = apkSizeBytes.toDouble() / (1024.0 * 1024.0)
            String.format(java.util.Locale.US, "%.1f MB", mb)
        }
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data object NotConfigured : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

/**
 * Policy-safe GitHub Releases update checker.
 * - Uses built-in HttpURLConnection (zero extra dependencies or APK bloat).
 * - Never downloads or executes code dynamically; always opens verified HTTPS GitHub URLs
 *   in the user's browser so Android's standard package verification stays intact.
 */
object AppUpdateEngine {
    /**
     * Set this single constant to your GitHub repository slug once created
     * (example: "ayushdev677/cadence").
     */
    const val DEFAULT_GITHUB_REPO: String = "Zynoxbuilds/Cadence"

    const val AUTO_CHECK_INTERVAL_MS: Long = 24L * 60L * 60L * 1000L
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val ALLOWED_GITHUB_HOSTS = setOf(
        "github.com",
        "www.github.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isConfiguredRepo(repoSlug: String): Boolean = REPO_SLUG_REGEX.matches(repoSlug.trim())

    fun releasesPageUrlFor(repoSlug: String): String? {
        val trimmed = repoSlug.trim()
        return if (isConfiguredRepo(trimmed)) "https://github.com/$trimmed/releases/latest" else null
    }

    fun isTrustedGitHubUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase() ?: return false
        val host = parsed.host?.lowercase() ?: return false
        return scheme == "https" && host in ALLOWED_GITHUB_HOSTS
    }

    fun normalizeVersionString(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+").trim()

    /**
     * Compares two numeric dot-separated versions (e.g. "1.2.0" vs "1.1").
     * Returns > 0 if [remote] is newer than [current], 0 if equal, < 0 if older.
     */
    fun compareVersions(remote: String, current: String): Int {
        val remoteParts = normalizeVersionString(remote).split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = normalizeVersionString(current).split(".").mapNotNull { it.toIntOrNull() }
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return 0
        val count = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until count) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    fun shouldAutoCheck(lastCheckEpochMs: Long, nowEpochMs: Long): Boolean {
        if (lastCheckEpochMs <= 0L) return true
        return (nowEpochMs - lastCheckEpochMs) >= AUTO_CHECK_INTERVAL_MS
    }

    fun shouldPromptUser(release: AppReleaseInfo, dismissedVersion: String): Boolean {
        if (dismissedVersion.isBlank()) return true
        return compareVersions(release.tagName, dismissedVersion) > 0
    }

    /**
     * Parses the GitHub `/releases/latest` JSON payload into an [UpdateCheckState].
     * Pure JVM compatible for unit testing.
     */
    fun parseLatestReleaseJson(
        rawJson: String,
        currentVersion: String
    ): UpdateCheckState {
        val json = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return UpdateCheckState.Error("Could not read release details.")
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
            return UpdateCheckState.UpToDate(currentVersion)
        }
        val tagName = json.optString("tag_name").trim()
        val htmlUrl = json.optString("html_url").trim()
        if (tagName.isBlank() || !isTrustedGitHubUrl(htmlUrl)) {
            return UpdateCheckState.Error("Release link could not be verified.")
        }
        if (compareVersions(tagName, currentVersion) <= 0) {
            return UpdateCheckState.UpToDate(currentVersion)
        }

        val assets = json.optJSONArray("assets")
        var apkUrl: String? = null
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").lowercase()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (name.endsWith(".apk") && isTrustedGitHubUrl(downloadUrl)) {
                    apkUrl = downloadUrl
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val rawNotes = json.optString("body").trim()
        val cleanNotes = rawNotes
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(8)
            .joinToString("\n")
            .take(600)
            .ifBlank { "Bug fixes and calm refinements for your daily focus." }

        val displayVer = normalizeVersionString(tagName).ifBlank { tagName }
        val title = json.optString("name").trim().ifBlank { "Cadence $displayVer" }
        val published = json.optString("published_at").take(10)

        return UpdateCheckState.UpdateAvailable(
            AppReleaseInfo(
                tagName = tagName,
                displayVersion = displayVer,
                title = title,
                releaseNotes = cleanNotes,
                releasePageUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                publishedAt = published
            )
        )
    }

    suspend fun fetchLatestRelease(
        repoSlug: String = DEFAULT_GITHUB_REPO,
        currentVersion: String
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        val trimmedRepo = repoSlug.trim()
        if (!isConfiguredRepo(trimmedRepo)) {
            return@withContext UpdateCheckState.NotConfigured
        }
        val endpoint = "https://api.github.com/repos/$trimmedRepo/releases/latest"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CadenceAndroid/$currentVersion")
            }
            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseLatestReleaseJson(body, currentVersion)
                }
                HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckState.UpToDate(currentVersion)
                403, 429 -> UpdateCheckState.Error("GitHub rate limit reached. Try again in a bit.")
                else -> UpdateCheckState.Error("Could not reach updates right now (HTTP $code).")
            }
        } catch (_: Exception) {
            UpdateCheckState.Error("No connection — check again when you're online.")
        } finally {
            connection?.disconnect()
        }
    }
}
