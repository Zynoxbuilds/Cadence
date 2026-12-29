package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.WebsiteBlocklist
import com.example.data.YouTubeAllowlistEntry
import com.example.data.YouTubeEntryType
import com.example.domain.DisciplineRuleEngine
import java.net.URI

private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{6,64}$")
private val ALLOWED_YOUTUBE_EMBED_HOSTS = setOf(
    "www.youtube-nocookie.com",
    "youtube-nocookie.com",
    "www.youtube.com",
    "youtube.com"
)

/**
 * Pure-Kotlin validator ensuring allowlisted YouTube video/playlist IDs cannot inject HTML or URLs.
 */
internal fun isValidYouTubeId(id: String): Boolean = YOUTUBE_ID_REGEX.matches(id.trim())

/**
 * Strict scheme + host + path validator for embedded YouTube Study Mode navigation.
 */
internal fun isAllowedYouTubeEmbedUrl(url: String): Boolean {
    val parsed = runCatching { URI(url.trim()) }.getOrNull() ?: return false
    val scheme = parsed.scheme?.lowercase() ?: return false
    val host = parsed.host?.lowercase() ?: return false
    val path = parsed.path ?: ""
    return scheme == "https" &&
        host in ALLOWED_YOUTUBE_EMBED_HOSTS &&
        path.startsWith("/embed")
}

/**
 * Normalizes a user-entered Study Browser URL and rejects unsafe schemes
 * such as javascript:, file:, content:, or data:. Returns null if invalid/unsafe.
 */
internal fun normalizeSafeBrowserUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(trimmed)
    val candidate = if (hasScheme) trimmed else "https://$trimmed"
    val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase() ?: return null
    val host = parsed.host?.takeIf { it.isNotBlank() } ?: return null
    if (scheme != "https" && scheme != "http") return null
    if (host.contains(' ')) return null
    return candidate
}

/**
 * Policy-compliant YouTube Study Mode IFrame player.
 * - Preserves standard YouTube controls & branding (never obscures player or bypasses ads).
 * - Uses HTTPS base URL for WebView referer integrity.
 * - Restricts playback exclusively to user-allowlisted videos/playlists.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeStudyPlayerDialog(
    entry: YouTubeAllowlistEntry,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val safeId = remember(entry.externalId) {
        entry.externalId.trim().takeIf { isValidYouTubeId(it) }
    }
    val embedUrl = remember(safeId, entry.entryType) {
        safeId?.let { id ->
            when (YouTubeEntryType.safeParse(entry.entryType)) {
                YouTubeEntryType.PLAYLIST ->
                    "https://www.youtube-nocookie.com/embed/videoseries?list=$id&rel=0&modestbranding=1"
                else ->
                    "https://www.youtube-nocookie.com/embed/$id?rel=0&modestbranding=1"
            }
        }
    }

    val html = remember(embedUrl) {
        embedUrl?.let { url ->
            """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <style>
                html, body { margin:0; padding:0; background:#0B0E17; height:100%; width:100%; overflow:hidden; }
                iframe { width:100%; height:100%; border:0; }
              </style>
            </head>
            <body>
              <iframe
                src="$url"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                allowfullscreen>
              </iframe>
            </body>
            </html>
            """.trimIndent()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("study_player_close_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Study Player")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Study Mode · No Home feed or Shorts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (html == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Invalid YouTube link",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "This allowlisted item does not have a valid YouTube video or playlist ID. Please remove it and add the link again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onClose) {
                        Text("Close")
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            @Suppress("DEPRECATION")
                            settings.allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            settings.allowUniversalAccessFromFileURLs = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val u = request?.url?.toString().orEmpty()
                                    // Keep navigation strictly inside verified HTTPS YouTube embed paths
                                    return !isAllowedYouTubeEmbedUrl(u)
                                }
                            }
                            loadDataWithBaseURL("https://cadence-study.app", html, "text/html", "UTF-8", null)
                        }
                    }
                )
            }
        }
    }
}

/**
 * Built-in Study Browser enforcing active Cadence domain blocklists / allowlists.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CadenceStudyBrowserDialog(
    websiteLists: List<WebsiteBlocklist>,
    onBlockedSite: (String, String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var addressInput by remember { mutableStateOf("https://khanacademy.org") }
    var activeUrl by remember { mutableStateOf("https://khanacademy.org") }
    var blockedReason by remember { mutableStateOf<Pair<String, String>?>(null) }
    var urlError by remember { mutableStateOf<String?>(null) }

    fun navigateTo(raw: String) {
        val candidate = normalizeSafeBrowserUrl(raw)
        if (candidate == null) {
            urlError = "Enter a valid http:// or https:// website address."
            return
        }
        urlError = null
        val (blocked, listName) = DisciplineRuleEngine.isUrlBlocked(candidate, websiteLists)
        if (blocked) {
            val host = DisciplineRuleEngine.normalizeDomain(candidate).ifBlank { candidate }
            blockedReason = host to listName
            onBlockedSite(listName, host)
        } else {
            blockedReason = null
            activeUrl = candidate
            addressInput = candidate
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("study_browser_close_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Study Browser")
                }
                OutlinedTextField(
                    value = addressInput,
                    onValueChange = {
                        addressInput = it
                        if (urlError != null) urlError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("study_browser_url_input"),
                    singleLine = true,
                    isError = urlError != null,
                    placeholder = { Text("Enter study URL...") },
                    leadingIcon = { Icon(Icons.Outlined.Public, null, modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = { navigateTo(addressInput) },
                    modifier = Modifier.testTag("study_browser_go_button")
                ) {
                    Text("Go")
                }
            }

            if (urlError != null) {
                Text(
                    text = urlError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (blockedReason != null) {
                val (host, rule) = blockedReason!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "$host is paused",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Protected by your \"$rule\" website list. Return to your study sites when you're ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = {
                        addressInput = "https://scholar.google.com"
                        navigateTo(addressInput)
                    }) {
                        Text("Open Google Scholar")
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    update = { webView ->
                        if (webView.tag != activeUrl) {
                            webView.tag = activeUrl
                            webView.loadUrl(activeUrl)
                        }
                    },
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            @Suppress("DEPRECATION")
                            settings.allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            settings.allowUniversalAccessFromFileURLs = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val target = request?.url?.toString().orEmpty()
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    if (scheme != "https" && scheme != "http") {
                                        return true
                                    }
                                    val (blocked, listName) = DisciplineRuleEngine.isUrlBlocked(target, websiteLists)
                                    if (blocked) {
                                        val host = DisciplineRuleEngine.normalizeDomain(target).ifBlank { target }
                                        blockedReason = host to listName
                                        onBlockedSite(listName, host)
                                        return true
                                    }
                                    return false
                                }
                            }
                            tag = activeUrl
                            loadUrl(activeUrl)
                        }
                    }
                )
            }
        }
    }
}
