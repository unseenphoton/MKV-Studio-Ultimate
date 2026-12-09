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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val tabTitles = listOf("Mux", "Tags", "Batch", "Attach", "Chapters", "Tools", "MediaInfo")
    var showAppearanceSheet by remember { mutableStateOf(false) }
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
        exportLogLauncher.launch("mkv_studio_logs_${System.currentTimeMillis()}.txt")
    }

    fun copyLogsToClipboard() {
        val text = vm.buildFullLogsText()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MKV Studio Task Logs", text))
        vm.statusMessage = "Copied task logs to clipboard."
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            uris.forEach { persistReadUriPermission(context.contentResolver, it) }
            vm.isBusy = true
            vm.isPercentMode = false
            vm.targetProgressFraction = 0f
            vm.statusMessage = "Scanning ${uris.size} file(s)..."
            scope.launch(Dispatchers.IO) {
                var loadedTrackCount = 0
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
                    val idx = vm.inputFiles.size
                    val probedTracks = probeAllStreams(cached, idx)
                    val (pm, pMore) = if (idx == 0) probeMetadataFields(cached) else Pair(vm.metaFields, emptyList())
                    val pch = if (idx == 0) probeChapters(cached) else emptyList()
                    val displayName = cached.name.substringAfter("_").substringAfter("_")
                    scanNotes.add("File[$idx] $displayName -> ${probedTracks.size} tracks, ${pch.size} chapters")
                    withContext(Dispatchers.Main) {
                        vm.inputFiles.add(InputMediaFile(idx, displayName, cached))
                        vm.tracks.addAll(probedTracks)
                        loadedTrackCount += probedTracks.size
                        if (idx == 0) {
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
                    vm.targetProgressFraction = 1f
                    val ok = loadedTrackCount > 0 || vm.inputFiles.isNotEmpty()
                    vm.statusMessage = if (ok) {
                        "Loaded ${uris.size} file(s), $loadedTrackCount tracks."
                    } else {
                        "Failed to load selected file(s)."
                    }
                    vm.isBusy = false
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
            scope.launch(Dispatchers.IO) {
                val cached = copyUriToCache(context, it, "att")
                if (cached != null) {
                    val clean = cached.name.substringAfter("_").substringAfter("_")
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    TopAppBar(
                        title = { Text("MKV Studio Expressive", fontWeight = FontWeight.Bold) },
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
                        },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    ScrollableTabRow(
                        selectedTabIndex = vm.selectedTab,
                        edgePadding = 8.dp,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabTitles.forEachIndexed { index, title ->
                            Tab(
                                selected = vm.selectedTab == index,
                                onClick = {
                                    vm.selectedTab = index
                                    vm.persistRetainedState()
                                },
                                text = { Text(title) }
                            )
                        }
                    }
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
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Box(modifier = Modifier.weight(1f)) {
                when (vm.selectedTab) {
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
                        { vm.clearAllSessionFiles() }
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
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                    ) {
                        Text(
                            text = vm.buildFullLogsText(),
                            style = MonospaceCodeStyle,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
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
