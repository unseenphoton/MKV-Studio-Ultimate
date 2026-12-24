package com.rahul.mkvstudioapp

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** App identity constants used across About + update checks. */
object AppInfo {
    const val NAME = "MKV Studio Ultimate"
    const val VERSION = "1.20.2701"
    const val VERSION_CODE = 2701
    const val CHANNEL = "stable (long-term)"
    const val REPO = "unseenphoton/MKV-Studio-Ultimate"
    const val REPO_URL = "https://github.com/unseenphoton/MKV-Studio-Ultimate"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"
    const val DEVELOPER_URL = "https://github.com/unseenphoton"
}

/** Latest-release info fetched from GitHub. */
data class LatestRelease(val tag: String = "", val url: String = AppInfo.RELEASES_URL, val error: String? = null)

/** Parse "v1.20" / "1.20.2701" into comparable int list. */
internal fun parseVersionTag(tag: String): IntArray {
    val clean = tag.trim().removePrefix("v").removePrefix("V")
    val parts = clean.split(".", "-", "+").mapNotNull { it.trim().takeWhile { c -> c.isDigit() }.toIntOrNull() }
    return intArrayOf(
        parts.getOrElse(0) { 0 },
        parts.getOrElse(1) { 0 },
        parts.getOrElse(2) { 0 },
        parts.getOrElse(3) { 0 }
    )
}

internal fun isNewer(a: String, b: String): Boolean {
    val va = parseVersionTag(a); val vb = parseVersionTag(b)
    for (i in 0..3) if (va[i] != vb[i]) return va[i] > vb[i]
    return false
}

@Composable
fun rememberUpdateCheck(currentVersion: String): Triple<LatestRelease?, Boolean, () -> Unit> {
    val scope = rememberCoroutineScope()
    var release by remember { mutableStateOf<LatestRelease?>(null) }
    var loading by remember { mutableStateOf(false) }
    fun check() {
        if (loading) return
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(AppInfo.LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = true
                        connectTimeout = 8000
                        readTimeout = 8000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                        setRequestProperty("User-Agent", "${AppInfo.NAME}-Android")
                    }
                    when (val code = conn.responseCode) {
                        200 -> {
                            val text = conn.inputStream.bufferedReader().use { it.readText() }
                            val obj = JSONObject(text)
                            LatestRelease(
                                tag = obj.optString("tag_name", "").removePrefix("v").removePrefix("V"),
                                url = obj.optString("html_url", AppInfo.RELEASES_URL).ifBlank { AppInfo.RELEASES_URL }
                            )
                        }
                        404 -> LatestRelease(
                            tag = currentVersion,
                            url = AppInfo.RELEASES_URL
                        )
                        else -> LatestRelease(error = "HTTP $code")
                    }
                } catch (t: Throwable) {
                    LatestRelease(error = t.message ?: "Network error")
                } finally {
                    conn?.disconnect()
                }
            }
            release = result
            loading = false
        }
    }
    LaunchedEffect(Unit) { check() }
    return Triple(release, loading, ::check)
}

private data class FeatureEntry(val icon: ImageVector, val title: String, val desc: String)

private val appFeatures = listOf(
    FeatureEntry(Icons.Rounded.Movie, "MKV Muxing", "Combine video, audio, subtitle & attachment tracks into MKV, MP4, WEBM and more -- codec-aware copy or re-encode."),
    FeatureEntry(Icons.Rounded.Tune, "Precision Tracks", "Per-track codec, language, default & forced flags with full ffmpeg command preview."),
    FeatureEntry(Icons.Rounded.Info, "MediaInfo & More Info", "Deep container/track inspection plus custom key-value metadata for any target."),
    FeatureEntry(Icons.Rounded.ContentCut, "Split / Cut", "Frame-accurate cutting with re-encode or lossless segment export, chapter keeping."),
    FeatureEntry(Icons.Rounded.Download, "Track Extraction", "Extract any audio/subtitle track to AAC, FLAC, OPUS, MP3, SRT, ASS, VTT and more."),
    FeatureEntry(Icons.Rounded.Bookmarks, "Chapters", "Chapter editor & generator -- manual, import/export, or auto-generate by interval & count."),
    FeatureEntry(Icons.Rounded.Label, "Rich Tagging", "General, Cast & Crew and Series metadata (Title, Artist, Season, Episode, Genre, Year...) written straight into the container."),
    FeatureEntry(Icons.Rounded.AttachFile, "Attachments", "Cover art / album art handling plus font & file attachment for any mux."),
    FeatureEntry(Icons.Rounded.Bolt, "Smart Encoding", "Never re-encodes unless the codec actually changes; original FPS always preserved."),
    FeatureEntry(Icons.Rounded.Queue, "Safe Queue", "Crash-proof multi-file export queue with generation guards and per-file save prompts."),
    FeatureEntry(Icons.Rounded.Palette, "Premium UI", "Glass themes, dynamic accent colors, AMOLED black, random splash art, adaptive phone/tablet layouts."),
    FeatureEntry(Icons.Rounded.Translate, "Multilingual", "Type-to-replace language picker with pinned, recent & common groups."),
)

/**
 * Professional About sheet: identity, version, in-app update
 * notification, GitHub links and the full feature highlights.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) { }
    }
    val (release, loading, recheck) = rememberUpdateCheck(AppInfo.VERSION)
    val updateAvailable = release != null && release.error == null &&
        release.tag.isNotBlank() && isNewer(release.tag, AppInfo.VERSION)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- Identity: logo + name + version ----
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = AppInfo.NAME,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = AppInfo.NAME,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Version ${AppInfo.VERSION} (${AppInfo.VERSION_CODE}) · ${AppInfo.CHANNEL}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "A professional MKV toolkit in your pocket: mux, tag, split, " +
                    "extract, chapterize and inspect -- without unnecessary re-encodes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            // ---- Update status ----
            Spacer(Modifier.height(16.dp))
            when {
                loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Checking for updates...", style = MaterialTheme.typography.bodySmall)
                }
                updateAvailable -> ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "New version available: v${release?.tag}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "You are on v${AppInfo.VERSION}. Update for the latest features & fixes.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(onClick = { open(release?.url ?: AppInfo.RELEASES_URL) }) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("View Release")
                        }
                    }
                }
                release != null && release.error != null -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Could not check for updates (${release.error}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = recheck) { Text("Retry") }
                }
                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "You're on the latest version.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = recheck) { Text("Re-check") }
                }
            }

            // ---- Links ----
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { open(AppInfo.REPO_URL) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GitHub", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { open(AppInfo.RELEASES_URL) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Releases", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { open(AppInfo.DEVELOPER_URL) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Developer", maxLines = 1)
                }
            }

            // ---- Features ----
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Features",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            appFeatures.forEach { f ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = f.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            f.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            f.desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Made with care by ${AppInfo.REPO.substringBefore('/')}\n${AppInfo.NAME} v${AppInfo.VERSION} · ${AppInfo.CHANNEL} build",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
