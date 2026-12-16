package com.rahul.mkvstudioapp

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private data class PendingSaveRequest(
    val file: File,
    val suggestedName: String
)

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private var studioViewModel: MkvStudioViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val initialSettings = ThemePrefs.load(this)
        val viewModel = ViewModelProvider(this)[MkvStudioViewModel::class.java]
        studioViewModel = viewModel
        setContent {
            var themeSettings by remember { mutableStateOf(initialSettings) }
            val isDark = isDarkThemeActive(themeSettings.mode, isSystemInDarkTheme())
            val view = LocalView.current

            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }

            MkvStudioTheme(settings = themeSettings) {
                // Phone-first density scaling: on compact phones every dp
                // renders ~12% smaller, so cards, buttons and gaps consume
                // noticeably less vertical space. fontScale is compensated
                // so TEXT stays the same physical size -- only spacing,
                // paddings, chips and controls shrink. Tablet untouched.
                val compact = isCompactPhone()
                val baseDensity = LocalDensity.current
                val density = if (compact) {
                    object : androidx.compose.ui.unit.Density {
                        override val density: Float = baseDensity.density * 1.18f
                        override val fontScale: Float = baseDensity.fontScale / 1.18f
                    }
                } else baseDensity
                androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides density) {
                    MkvStudioWorkstationApp(
                        themeSettings = themeSettings,
                        onThemeSettingsChange = { updated ->
                            themeSettings = updated
                            ThemePrefs.save(this@MainActivity, updated)
                        },
                        vm = viewModel
                    )
                }
            }
        }
    }

    override fun onStop() {
        studioViewModel?.persistRetainedState()
        super.onStop()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MkvStudioWorkstationApp(
    themeSettings: ThemeSettings,
    onThemeSettingsChange: (ThemeSettings) -> Unit,
    vm: MkvStudioViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // rememberSaveable: rotation must NOT replay the splash (activity
    // recreation resets plain remember, making rotation look like a
    // restart). Saved values survive config changes.
    var showSplash by rememberSaveable { mutableStateOf(true) }
    // Random splash each launch: true = icon/logo splash, false = wordmark.
    var splashIconVariant by rememberSaveable {
        mutableStateOf(kotlin.random.Random.nextBoolean())
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900L)
        showSplash = false
    }
    val tabTitles = listOf("Mux", "Tags", "Batch", "Attach", "Chapters", "Tools", "MediaInfo")
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showLogsSheet by remember { mutableStateOf(false) }
    var pickingCoverArt by remember { mutableStateOf(false) }
    var pendingLogExportFile by remember { mutableStateOf<File?>(null) }
    val saveQueue = remember { mutableStateListOf<PendingSaveRequest>() }
    var activeSaveRequest by remember { mutableStateOf<PendingSaveRequest?>(null) }

    LaunchedEffect(vm.isBusy, vm.targetProgressFraction) {
        if (!vm.isBusy) {
            vm.displayProgress = 0f
            return@LaunchedEffect
        }
        val target = vm.targetProgressFraction.coerceIn(0f, 1f)
        while (abs(vm.displayProgress - target) > 0.0005f) {
            withFrameNanos {
                val diff = target - vm.displayProgress
                vm.displayProgress = (vm.displayProgress + diff * 0.25f).coerceIn(0f, 1f)
            }
        }
        vm.displayProgress = target
    }

    val smoothPercentText = remember(vm.displayProgress, vm.isPercentMode) {
        if (vm.isPercentMode) {
            formatPercentTwoDecimals((vm.displayProgress * 100.0).coerceIn(0.0, 100.0))
        } else {
            "Scanning..."
        }
    }

    val exportLogLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { destUri: Uri? ->
        val src = pendingLogExportFile
        pendingLogExportFile = null
        if (src == null) return@rememberLauncherForActivityResult
        if (destUri != null && src.exists()) {
            persistTreeUriPermission(context.contentResolver, destUri)
            scope.launch(Dispatchers.IO) {
                val ok = copyFileToUri(context, src, destUri)
                src.delete()
                withContext(Dispatchers.Main) {
                    vm.statusMessage = if (ok) "Exported task logs." else "Log export failed."
                }
            }
        } else {
            src.delete()
        }
    }

    fun triggerManualLogExport() {
        val logFile = vm.createExportableLogFile(context)
        pendingLogExportFile = logFile
        exportLogLauncher.launch("mkv_studio_ultimate_logs_${System.currentTimeMillis()}.txt")
    }

    fun copyLogsToClipboard() {
        val text = vm.buildFullLogsText()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MKV Studio Ultimate Task Logs", text))
        vm.statusMessage = "Copied task logs to clipboard."
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            uris.forEach { persistReadUriPermission(context.contentResolver, it) }
            vm.isBusy = true
            vm.isPercentMode = false
            vm.targetProgressFraction = 0f
            vm.statusMessage = "Scanning ${uris.size} file(s)..."
            val importGeneration = vm.queueGeneration
            scope.launch(Dispatchers.IO) {
                var loadedTrackCount = 0
                val wasFirstImportFile = vm.inputFiles.isEmpty()
                val hadExistingMeta = vm.metaFields != MetadataFields()
                val hadExistingChapters = vm.chapters.isNotEmpty()
                val scanNotes = mutableListOf<String>()
                uris.forEachIndexed { i, uri ->
                    val frac = (i.toFloat() / uris.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    withContext(Dispatchers.Main) {
                        vm.targetProgressFraction = frac
                        vm.statusMessage = "Scanning ${i + 1}/${uris.size}..."
                    }
                    val cached = copyUriToCache(context, uri, "in")
                    if (cached == null) {
                        scanNotes.add("URI[$i] ($uri): failed to copy to cache")
                        return@forEachIndexed
                    }
                    // Index is provisional here (IO thread must not read
                    // the snapshot list); the authoritative index is
                    // computed on Main at apply time below.
                    var idx = -1
                    val sourceDisplayName = cachedDisplayName(cached)
                    // Clean BOM/encoding/cue junk BEFORE probing+muxing so
                    // strict subtitle demuxers accept the file.
                    val cleanedCached = if (isSubtitleFileName(sourceDisplayName)) {
                        val n = normalizeSubtitleFile(cached)
                        if (n != null && n != cached) {
                            cached.delete()
                            n
                        } else {
                            cached
                        }
                    } else {
                        cached
                    }
                    val probedTracks = try {
                        probeAllStreams(cleanedCached, 0)
                    } catch (e: Exception) {
                        scanNotes.add("URI[$i]: probe failed (${e.message})")
                        try { cleanedCached.delete() } catch (_: Exception) { }
                        return@forEachIndexed
                    }
                    val (pm, pMore) = if (wasFirstImportFile) {
                        try {
                            probeMetadataFields(cleanedCached)
                        } catch (_: Exception) {
                            Pair(MetadataFields(), emptyList())
                        }
                    } else {
                        Pair(vm.metaFields, emptyList())
                    }
                    val pch = if (wasFirstImportFile) {
                        try {
                            probeChapters(cleanedCached)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    } else {
                        emptyList()
                    }
                    val displayName = sourceDisplayName
                    // Standalone subtitle files (.srt/.ass/.vtt...) probe to a
                    // subtitle-ONLY stream set. They must become subtitle
                    // tracks (fileIndex=idx, stream 0), never the primary
                    // media source -- otherwise mux has no video and the
                    // file looks "failed to import".
                    val kind = classifyImport(probedTracks, displayName)
                    val forceSubtitle = kind == ImportKind.SUBTITLE_ONLY
                    val effectiveTracks = when {
                        kind == ImportKind.MEDIA -> probedTracks
                        kind == ImportKind.SUBTITLE_ONLY && probedTracks.isNotEmpty() -> probedTracks
                        kind == ImportKind.SUBTITLE_ONLY -> listOfNotNull(
                            // Raw .srt/.ass often probes EMPTY via ffprobe
                            // -show_streams on this build: synthesise the
                            // track so it actually appears in the queue.
                            try {
                                MediaTrack(
                                    fileIndex = idx,
                                    streamIndex = 0,
                                    type = "subtitle",
                                    codec = subtitleCodecForFile(cleanedCached.name),
                                    details = describeCodecSummary(
                                        subtitleCodecForFile(cleanedCached.name),
                                        "subtitle"
                                    ),
                                    title = displayName.substringBeforeLast("."),
                                    language = "und",
                                    isSelected = true
                                )
                            } catch (_: Exception) {
                                null
                            }
                        )
                        kind == ImportKind.AUDIO_ONLY && probedTracks.isNotEmpty() -> probedTracks
                        kind == ImportKind.AUDIO_ONLY -> listOf(
                            try {
                                MediaTrack(
                                    fileIndex = idx,
                                    streamIndex = 0,
                                    type = "audio",
                                    codec = audioCodecForFile(displayName),
                                    details = describeCodecSummary(
                                        audioCodecForFile(displayName),
                                        "audio"
                                    ),
                                    title = displayName.substringBeforeLast("."),
                                    language = "und",
                                    isSelected = true
                                )
                            } catch (_: Exception) {
                                null
                            }
                        ).filterNotNull()
                        else -> if (kind == ImportKind.DATA_ONLY) {
                            // Probe gave streams but no v/a/s (data/unknown):
                            // keep them as tracks so nothing is lost.
                            probedTracks
                        } else {
                            emptyList()
                        }
                    }
                    val goToAttachments = kind == ImportKind.DATA_ONLY &&
                        effectiveTracks.isEmpty()
                    val isGenuineMedia = effectiveTracks.any {
                        it.type.equals("video", true) || it.type.equals("audio", true)
                    }
                    scanNotes.add(
                        "File[$idx] $displayName -> ${effectiveTracks.size} tracks, " +
                            "${pch.size} chapters (${kind.name})" +
                            if (goToAttachments) " [imported as attachment]" else ""
                    )
                    withContext(Dispatchers.Main) {
                        if (!vm.isQueueGenerationCurrent(importGeneration)) {
                            // Queue was cleared/changed while scanning:
                            // drop this late result instead of resurrecting
                            // deleted entries (crash source).
                            try { cleanedCached.delete() } catch (_: Exception) { }
                            return@withContext
                        }
                        idx = vm.inputFiles.size
                        val remappedTracks = effectiveTracks.map { tr ->
                            if (tr.fileIndex != idx) tr.copy(fileIndex = idx) else tr
                        }
                        if (goToAttachments) {
                            val mime = detectMimeType(displayName)
                            vm.attachments.add(
                                AttachmentItem(
                                    displayName,
                                    cleanedCached,
                                    mime,
                                    isCoverArt = mime.startsWith("image/")
                                )
                            )
                            loadedTrackCount += 1
                        } else {
                            vm.inputFiles.add(InputMediaFile(idx, displayName, cleanedCached))
                            vm.tracks.addAll(remappedTracks)
                            loadedTrackCount += remappedTracks.size
                        }
                        if (!goToAttachments && idx == 0 && isGenuineMedia) {
                            if (!hadExistingMeta) vm.metaFields = pm
                            vm.moreInfo.clear()
                            vm.moreInfo.addAll(pMore)
                            if (!hadExistingChapters && pch.isNotEmpty()) {
                                vm.chapters.clear()
                                vm.chapters.addAll(pch)
                            }
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    if (!vm.isQueueGenerationCurrent(importGeneration)) {
                        return@withContext
                    }
                    // Always release busy state even if some/all files failed.
                    vm.isBusy = false
                    vm.targetProgressFraction = 1f
                    val ok = loadedTrackCount > 0 || vm.inputFiles.isNotEmpty()
                    vm.statusMessage = if (ok) {
                        "Loaded ${uris.size} file(s), $loadedTrackCount tracks."
                    } else {
                        "Failed to load selected file(s)."
                    }
                    vm.recordTaskLog("Scan Source Files", ok, scanNotes.joinToString("\n"))
                }
            }
        }
    }

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val forceCover = pickingCoverArt
        pickingCoverArt = false
        uri?.let {
            persistReadUriPermission(context.contentResolver, it)
            vm.isBusy = true
            vm.isPercentMode = false
            vm.targetProgressFraction = 0.25f
            vm.statusMessage = if (forceCover) "Importing cover/album art..." else "Importing attachment..."
            val attachGeneration = vm.queueGeneration
            scope.launch(Dispatchers.IO) {
                val cached = copyUriToCache(context, it, "att")
                if (cached != null) {
                    val clean = cachedDisplayName(cached)
                    val attachCached = if (!forceCover && isSubtitleFileName(clean)) {
                        val n = normalizeSubtitleFile(cached)
                        if (n != null && n != cached) {
                            cached.delete()
                            n
                        } else {
                            cached
                        }
                    } else {
                        cached
                    }
                    if (!forceCover && isSubtitleFileName(clean)) {
                        // External subtitles added from Attach must become
                        // real subtitle tracks, not Matroska attachments
                        // (players ignore attached .srt files).
                        // Index resolved at apply time on Main below.
                        var subIdx = -1
                        val subTrack = MediaTrack(
                            fileIndex = subIdx,
                            streamIndex = 0,
                            type = "subtitle",
                            codec = subtitleCodecForFile(clean),
                            details = describeCodecSummary(
                                subtitleCodecForFile(clean),
                                "subtitle"
                            ),
                            title = clean.substringBeforeLast("."),
                            language = "und"
                        )
                        withContext(Dispatchers.Main) {
                            if (!vm.isQueueGenerationCurrent(attachGeneration)) {
                                try { attachCached.delete() } catch (_: Exception) { }
                                return@withContext
                            }
                            subIdx = vm.inputFiles.size
                            val appliedTrack = if (subTrack.fileIndex == 0 && subIdx != 0) {
                                subTrack.copy(fileIndex = subIdx)
                            } else {
                                subTrack
                            }
                            vm.inputFiles.add(InputMediaFile(subIdx, clean, attachCached))
                            vm.tracks.add(appliedTrack)
                            vm.targetProgressFraction = 1f
                            vm.isBusy = false
                            vm.statusMessage = "Added subtitle track: ${clean}"
                            vm.recordTaskLog(
                                "Add Subtitle Track",
                                true,
                                "File: $clean (${subTrack.codec})"
                            )
                        }
                        return@launch
                    }
                    val rawItem = AttachmentItem(clean, cached, detectMimeType(clean), isCoverArt = forceCover)
                    val finalItem = if (
                        forceCover ||
                        rawItem.mimeType.startsWith("image/", true) ||
                        listOf(".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".heic", ".heif").any { ext -> clean.endsWith(ext, true) }
                    ) {
                        normalizeCoverImageForAnyTarget(context, rawItem, markAsCover = forceCover)
                    } else {
                        rawItem
                    }
                    withContext(Dispatchers.Main) {
                        if (!vm.isQueueGenerationCurrent(attachGeneration)) {
                            try { finalItem.file.delete() } catch (_: Exception) { }
                            return@withContext
                        }
                        vm.attachments.add(finalItem)
                        vm.targetProgressFraction = 1f
                        vm.statusMessage = if (finalItem.isCoverArt) "Added cover/album art: ${finalItem.name}" else "Attached ${finalItem.name}"
                        vm.isBusy = false
                        vm.recordTaskLog(
                            if (forceCover) "Add Cover / Album Art" else "Add Attachment",
                            true,
                            "File: ${finalItem.name} (${finalItem.mimeType})"
                        )
                    }
                } else withContext(Dispatchers.Main) {
                    vm.targetProgressFraction = 0f
                    vm.isBusy = false
                    vm.recordTaskLog("Import Attachment", false, "Failed to copy attachment URI: $it")
                }
            }
        }
    }

    val saveFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { destUri: Uri? ->
        val currentReq = activeSaveRequest
        activeSaveRequest = null
        val src = currentReq?.file ?: vm.pendingSaveFile
        if (currentReq?.file == vm.pendingSaveFile) {
            vm.pendingSaveFile = null
        }

        if (src == null) return@rememberLauncherForActivityResult
        if (destUri != null && src.exists()) {
            persistTreeUriPermission(context.contentResolver, destUri)
            vm.isBusy = true
            vm.isPercentMode = false
            vm.targetProgressFraction = 0.4f
            vm.statusMessage = "Saving ${currentReq?.suggestedName ?: src.name}..."
            scope.launch(Dispatchers.IO) {
                val ok = copyFileToUri(context, src, destUri)
                src.delete()
                withContext(Dispatchers.Main) {
                    vm.targetProgressFraction = 1f
                    vm.statusMessage = if (ok) "Saved ${currentReq?.suggestedName ?: "file"}!" else "Save error."
                    vm.isBusy = false
                    vm.recordTaskLog("Save Output File", ok, "Destination URI: $destUri")
                }
            }
        } else {
            src.delete()
            vm.statusMessage = "Save cancelled."
            vm.recordTaskLog(
                "Save Output File",
                false,
                "Save cancelled or output missing (${currentReq?.suggestedName ?: "unknown"}). Remaining queued: ${saveQueue.size}"
            )
        }
    }

    LaunchedEffect(activeSaveRequest, saveQueue.size) {
        if (activeSaveRequest == null && saveQueue.isNotEmpty()) {
            val next = saveQueue.removeAt(0)
            activeSaveRequest = next
            vm.pendingSaveFile = next.file
            saveFileLauncher.launch(next.suggestedName)
        }
    }

    fun enqueueSave(file: File, suggestedName: String) {
        val req = PendingSaveRequest(file = file, suggestedName = suggestedName)
        if (activeSaveRequest == null && saveQueue.isEmpty()) {
            activeSaveRequest = req
            vm.pendingSaveFile = file
            saveFileLauncher.launch(suggestedName)
        } else {
            saveQueue.add(req)
        }
    }

    // Dynamic navigation by width: <380 icon-only bottom bar,
    // 380-719 labelled bottom bar, >=720 left NavigationRail.
    // Recomputed on every recomposition, so rotation/fold/resize
    // switches mode live with no restart.
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val useNavRail = screenWidthDp >= 720
    val compactNavLabels = screenWidthDp >= 440
    // One-thumb reach on phones: larger touch targets up top too.
    val navIconSize = if (screenWidthDp < 380) 26.dp else 22.dp
    val navHaptic = LocalHapticFeedback.current
    val tabIcons = listOf(
        Icons.Rounded.Movie,
        Icons.Rounded.Tune,
        Icons.Rounded.PlaylistPlay,
        Icons.Rounded.AttachFile,
        Icons.Rounded.Bookmarks,
        Icons.Rounded.Build,
        Icons.Rounded.Info
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    TopAppBar(
                        modifier = Modifier.height(if (isCompactPhone()) 52.dp else 64.dp),
                        title = { Text("MKV Studio Ultimate", fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.titleMedium) },
                        actions = {
                            IconButton(onClick = { showLogsSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = "Task Logs & Export"
                                )
                            }
                            IconButton(onClick = { showAppearanceSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Appearance & Colors"
                                )
                            }
                            IconButton(onClick = { showAboutSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About, Features & Updates"
                                )
                            }
                        },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        },
        bottomBar = {
            val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = vm.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (vm.isBusy) {
                            Text(
                                text = smoothPercentText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (vm.isBusy) {
                        LinearProgressIndicator(
                            progress = { vm.displayProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = trackColor
                        )
                    }
                }
                // Bottom navigation on phones (hidden on tablet rail).
                if (!useNavRail) NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = vm.selectedTab == index,
                            onClick = {
                                if (vm.selectedTab != index) {
                                    navHaptic.performHapticFeedback(
                                        HapticFeedbackType.TextHandleMove
                                    )
                                }
                                vm.selectedTab = index
                                vm.persistRetainedState()
                            },
                            icon = {
                                Icon(
                                    imageVector = tabIcons.getOrElse(index) { Icons.Rounded.Movie },
                                    contentDescription = title,
                                    modifier = Modifier.size(navIconSize)
                                )
                            },
                            label = {
                                Text(
                                    text = when (title) {
                                        "Chapters" -> "Chap."
                                        "MediaInfo" -> "Info"
                                        else -> title
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            alwaysShowLabel = compactNavLabels
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (showSplash) {
            // Splash background follows the ACTIVE theme (System/Light/
            // Dark/AMOLED + dynamic/custom accent), no extra flash.
            val splashBg = MaterialTheme.colorScheme.background
            val splashOnBg = MaterialTheme.colorScheme.onBackground
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(splashBg),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (splashIconVariant) {
                        // Icon splash: large logo mark only (+ spinner).
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(104.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Text(
                        text = "MKV Studio Ultimate",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = splashOnBg
                    )
                    Text(
                        text = "Mux · Tags · Chapters · Tools",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        } else {
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Spacer(Modifier.height(12.dp))
                    tabTitles.forEachIndexed { index, title ->
                        NavigationRailItem(
                            selected = vm.selectedTab == index,
                            onClick = {
                                if (vm.selectedTab != index) {
                                    navHaptic.performHapticFeedback(
                                        HapticFeedbackType.TextHandleMove
                                    )
                                }
                                vm.selectedTab = index
                                vm.persistRetainedState()
                            },
                            icon = {
                                Icon(
                                    imageVector = tabIcons.getOrElse(index) { Icons.Rounded.Movie },
                                    contentDescription = title
                                )
                            },
                            label = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
              Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = contentMaxWidth())
                    .fillMaxWidth()
              ) {
                AnimatedContent(
                    targetState = vm.selectedTab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { if (forward) it / 3 else -it / 3 } + fadeIn(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )) togetherWith (slideOutHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { if (forward) -it / 3 else it / 3 } + fadeOut(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ))
                    },
                    label = "tabContent"
                ) { selectedTab ->
                when (selectedTab) {
                    0 -> MuxTab(
                        vm.inputFiles, vm.tracks, vm.attachments, vm.metaFields, vm.moreInfo,
                        vm.outputName, { vm.outputName = it },
                        vm.wipeOldMetadata, { vm.wipeOldMetadata = it },
                        vm.keepChapters, { vm.keepChapters = it },
                        vm.stripOldAttachments, { vm.stripOldAttachments = it },
                        vm.videoAspectRatio, { vm.videoAspectRatio = it },
                        vm.displayWidth, { vm.displayWidth = it },
                        vm.displayHeight, { vm.displayHeight = it },
                        vm.videoRotation, { vm.videoRotation = it },
                        vm.stereoMode, { vm.stereoMode = it },
                        vm.isBusy,
                        { mediaPicker.launch(arrayOf("*/*")) },
                        { vm.clearAllSessionFiles() },
                        { fileIndex -> vm.removeSourceFile(fileIndex) }
                    ) {
                        vm.persistRetainedState()
                        val finalName = ensureMkvExtension(vm.outputName)
                        val outFile = File(context.cacheDir, "out_${System.currentTimeMillis()}_$finalName")
                        val args = buildMuxCommandList(
                            vm.inputFiles, vm.tracks, vm.attachments, vm.metaFields, vm.moreInfo,
                            vm.wipeOldMetadata, vm.keepChapters, vm.stripOldAttachments,
                            vm.videoAspectRatio, vm.displayWidth, vm.displayHeight,
                            vm.videoRotation, vm.stereoMode, outFile
                        )
                        vm.isBusy = true
                        vm.isPercentMode = true
                        vm.targetProgressFraction = 0f
                        vm.statusMessage = "Multiplexing..."
                        scope.launch(Dispatchers.IO) {
                            val totalMs = vm.inputFiles.firstOrNull()?.cacheFile?.let { probeDurationMs(it) } ?: 0L
                            withContext(Dispatchers.Main) {
                                executeFfmpegArgsWithProgress(
                                    args = args,
                                    totalDurationMs = totalMs,
                                    onProgress = { frac, _ ->
                                        vm.targetProgressFraction = if (totalMs > 0L) frac.coerceIn(0f, 1f) else 0f
                                    }
                                ) { ok, log ->
                                    if (!ok && log.contains("Invalid data", ignoreCase = true)) {
                                        // One bad standalone subtitle must not
                                        // kill the whole mux: rebuild once
                                        // without that input's tracks.
                                        val badFile = vm.inputFiles.firstOrNull { f ->
                                            log.contains(f.cacheFile.absolutePath) ||
                                                log.contains(f.cacheFile.name)
                                        }
                                        if (badFile != null) {
                                            vm.recordTaskLog(
                                                "Multiplex ($finalName) retry",
                                                false,
                                                "Skipping unreadable input ${badFile.name} and retrying.\nCMD: ffmpeg ${args.joinToString(" ")}\n\n$log"
                                            )
                                            val retryTracks = vm.tracks.filter {
                                                it.fileIndex != badFile.index
                                            }
                                            val retryFiles = vm.inputFiles.filter {
                                                it.index != badFile.index
                                            }
                                            // Renumber retry files contiguously.
                                            val remap = mutableMapOf<Int, Int>()
                                            retryFiles.forEachIndexed { ni, f ->
                                                remap[f.index] = ni
                                            }
                                            val renumberedFiles = retryFiles.map {
                                                it.copy(index = remap[it.index] ?: it.index)
                                            }
                                            val renumberedTracks = retryTracks.map { tr ->
                                                tr.copy(fileIndex = remap[tr.fileIndex] ?: tr.fileIndex)
                                            }
                                            val retryArgs = buildMuxCommandList(
                                                renumberedFiles, renumberedTracks,
                                                vm.attachments, vm.metaFields, vm.moreInfo,
                                                vm.wipeOldMetadata, vm.keepChapters,
                                                vm.stripOldAttachments,
                                                vm.videoAspectRatio, vm.displayWidth,
                                                vm.displayHeight, vm.videoRotation,
                                                vm.stereoMode, outFile
                                            )
                                            executeFfmpegArgsWithProgress(
                                                args = retryArgs,
                                                totalDurationMs = totalMs,
                                                onProgress = { frac2, _ ->
                                                    vm.targetProgressFraction =
                                                        if (totalMs > 0L) frac2.coerceIn(0f, 1f) else 0f
                                                }
                                            ) { ok2, log2 ->
                                                vm.isBusy = false
                                                vm.targetProgressFraction = if (ok2) 1f else 0f
                                                vm.recordTaskLog(
                                                    "Multiplex ($finalName)",
                                                    ok2,
                                                    "CMD: ffmpeg ${retryArgs.joinToString(" ")}\n\n$log2"
                                                )
                                                if (ok2 && outFile.exists()) {
                                                    vm.statusMessage =
                                                        "Muxed (skipped unreadable ${badFile.name})."
                                                    enqueueSave(outFile, finalName)
                                                } else {
                                                    outFile.delete()
                                                    vm.statusMessage =
                                                        "Failed: ${log2.lineSequence().firstOrNull { it.contains("error", true) } ?: log2.takeLast(100)}"
                                                }
                                            }
                                            return@executeFfmpegArgsWithProgress
                                        }
                                    }
                                    vm.isBusy = false
                                    vm.targetProgressFraction = if (ok) 1f else 0f
                                    vm.recordTaskLog("Multiplex ($finalName)", ok, "CMD: ffmpeg ${args.joinToString(" ")}\n\n$log")
                                    if (ok && outFile.exists()) {
                                        enqueueSave(outFile, finalName)
                                    } else {
                                        outFile.delete()
                                        vm.statusMessage = "Failed: ${log.lineSequence().firstOrNull { it.contains("error", true) } ?: log.takeLast(100)}"
                                    }
                                }
                            }
                        }
                    }
                    1 -> MetadataTabs(
                        vm.metaFields, { vm.metaFields = it }, vm.tracks, vm.moreInfo,
                        vm.wipeOldMetadata, { vm.wipeOldMetadata = it }, { vm.statusMessage = it }
                    )
                    2 -> BatchQueueTab(
                        vm = vm,
                        onStatusChange = { vm.statusMessage = it }
                    )
                    3 -> AttachmentsTab(
                        attachments = vm.attachments,
                        stripOldAttachments = vm.stripOldAttachments,
                        onStripOldAttachmentsChange = { vm.stripOldAttachments = it },
                        onAddAttachment = {
                            pickingCoverArt = false
                            attachmentPicker.launch(arrayOf("*/*"))
                        },
                        onAddCoverArt = {
                            pickingCoverArt = true
                            attachmentPicker.launch(arrayOf("image/*"))
                        },
                        onStatusChange = { vm.statusMessage = it }
                    )
                    4 -> ChaptersTab(
                        vm.inputFiles, vm.chapters, vm.isBusy, { vm.isBusy = it }, { vm.statusMessage = it }
                    ) { f, n ->
                        enqueueSave(f, n)
                    }
                    5 -> ToolsSplitExtractTab(
                        inputFiles = vm.inputFiles,
                        tracks = vm.tracks,
                        isBusy = vm.isBusy,
                        onBusyChange = { vm.isBusy = it },
                        onStatusChange = { vm.statusMessage = it },
                        onRecordLog = { title, ok, details -> vm.recordTaskLog(title, ok, details) },
                        onRequestSave = { f, n -> enqueueSave(f, n) }
                    )
                    6 -> InspectConsoleTab(
                        inputFiles = vm.inputFiles,
                        moreInfo = vm.moreInfo,
                        isBusy = vm.isBusy,
                        onBusyChange = { vm.isBusy = it },
                        onStatusChange = { vm.statusMessage = it }
                    )
                }
                }
              }
            }
        }
        }
        }

        if (showLogsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showLogsSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Task Logs & Auto-Export (${vm.taskLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-export after every task", style = MaterialTheme.typography.bodyMedium)
                            if (vm.lastAutoLogFilePath.isNotBlank()) {
                                Text(
                                    vm.lastAutoLogFilePath,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = vm.autoExportLogs,
                            onCheckedChange = {
                                vm.autoExportLogs = it
                                if (it) vm.writeAutoLogFile()
                                vm.persistRetainedState()
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { copyLogsToClipboard() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Logs")
                        }
                        Button(
                            onClick = {
                                showLogsSheet = false
                                triggerManualLogExport()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export File")
                        }
                        OutlinedButton(
                            onClick = {
                                vm.taskLogs.clear()
                                vm.persistRetainedState()
                            }
                        ) {
                            Text("Clear")
                        }
                    }
                    // Selectable logs: long-press / drag to select part,
                    // then Copy Selected (toolbar), or Copy All.
                    // Backed by an explicit TextFieldValue so the selection
                    // is real state (SelectionContainer alone doesn't
                    // reliably report it). Read-only: typing does nothing.
                    var logStatusFilter by remember { mutableStateOf("All") }
                    var logQuery by remember { mutableStateOf("") }
                    val fullLogs = vm.buildFilteredLogsText(logStatusFilter, logQuery)
                    var logFieldValue by remember(fullLogs) {
                        mutableStateOf(TextFieldValue(fullLogs))
                    }
                    val selectedLogText = logFieldValue.selection.let { sel ->
                        if (sel.collapsed) "" else fullLogs.substring(
                            sel.min.coerceIn(0, fullLogs.length),
                            sel.max.coerceIn(0, fullLogs.length)
                        )
                    }
                    val successCount = vm.taskLogs.count { it.success }
                    val failedCount = vm.taskLogs.size - successCount
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = logQuery,
                            onValueChange = { logQuery = it },
                            label = { Text("Search logs") },
                            placeholder = { Text("e.g. Multiplex, FAILED, encoder…") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (logQuery.isNotEmpty()) {
                                    IconButton(onClick = { logQuery = "" }) {
                                        Icon(
                                            Icons.Rounded.Clear,
                                            contentDescription = "Clear log search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = logStatusFilter == "All",
                                onClick = { logStatusFilter = "All" },
                                label = { Text("All (${vm.taskLogs.size})") }
                            )
                            FilterChip(
                                selected = logStatusFilter == "SUCCESS",
                                onClick = { logStatusFilter = "SUCCESS" },
                                label = { Text("Success ($successCount)") }
                            )
                            FilterChip(
                                selected = logStatusFilter == "FAILED",
                                onClick = { logStatusFilter = "FAILED" },
                                label = { Text("Failed ($failedCount)") }
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    logStatusFilter = "All"
                                    logQuery = ""
                                }
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                    ) {
                        BasicTextField(
                            value = logFieldValue,
                            onValueChange = { newValue ->
                                // Keep text immutable; only selection moves.
                                logFieldValue = newValue.copy(text = fullLogs)
                            },
                            readOnly = true,
                            textStyle = MonospaceCodeStyle.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val text = selectedLogText.ifBlank { fullLogs }
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "MKV Studio Ultimate Log Selection",
                                        text
                                    )
                                )
                                vm.statusMessage = if (selectedLogText.isNotBlank()) {
                                    "Copied selected log text."
                                } else {
                                    "Copied all logs (nothing selected)."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (selectedLogText.isNotBlank()) "Copy Selected" else "Copy All Logs")
                        }
                        TextButton(
                            onClick = {
                                logFieldValue = TextFieldValue(
                                    fullLogs,
                                    TextRange(fullLogs.length)
                                )
                            }
                        ) {
                            Text("Clear Selection")
                        }
                        TextButton(
                            onClick = {
                                val f = vm.createFilteredLogFile(
                                    context, logStatusFilter, logQuery
                                )
                                pendingLogExportFile = f
                                showLogsSheet = false
                                exportLogLauncher.launch(
                                    "mkv_studio_ultimate_logs_filtered_${System.currentTimeMillis()}.txt"
                                )
                            }
                        ) {
                            Text("Export Filtered")
                        }
                    }
                    Text(
                        text = "Tip: long-press the logs and drag to select part of them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showAboutSheet) {
            AboutSheet(onDismiss = { showAboutSheet = false })
        }
        if (showAppearanceSheet) {
            ThemeAppearanceBottomSheet(
                settings = themeSettings,
                onSettingsChange = onThemeSettingsChange,
                onDismiss = { showAppearanceSheet = false }
            )
        }
    }
}
