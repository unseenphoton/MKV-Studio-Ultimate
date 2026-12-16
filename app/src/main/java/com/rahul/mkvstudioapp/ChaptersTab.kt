package com.rahul.mkvstudioapp

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun parseChapterText(rawText: String): List<ChapterItem> {
    val parsed = mutableListOf<ChapterItem>()

    if (rawText.contains("[CHAPTER]", ignoreCase = true)) {
        var startMs: Long? = null
        var endMs: Long? = null
        var title = ""
        fun flush() {
            if (startMs != null) {
                val sSec = startMs!! / 1000.0
                val eSec = (endMs ?: startMs!!) / 1000.0
                parsed.add(
                    ChapterItem(
                        formatSecondsToTimestamp(sSec),
                        formatSecondsToTimestamp(eSec),
                        title.ifBlank { "Chapter ${parsed.size + 1}" }
                    )
                )
            }
            startMs = null
            endMs = null
            title = ""
        }
        rawText.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.equals("[CHAPTER]", ignoreCase = true)) {
                flush()
            } else if (trimmed.startsWith("START=", ignoreCase = true)) {
                startMs = trimmed.substringAfter("=").trim().toLongOrNull()
            } else if (trimmed.startsWith("END=", ignoreCase = true)) {
                endMs = trimmed.substringAfter("=").trim().toLongOrNull()
            } else if (trimmed.startsWith("title=", ignoreCase = true)) {
                title = trimmed.substringAfter("=").trim()
            }
        }
        flush()
    }

    if (parsed.isEmpty()) {
        val ogmTimes = linkedMapOf<String, String>()
        val ogmNames = linkedMapOf<String, String>()
        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) return@forEach
            val ogmTimeMatch = Regex("""^(?i)CHAPTER(\d+)\s*=\s*(.+)$""").find(line)
            val ogmNameMatch = Regex("""^(?i)CHAPTER(\d+)NAME\s*=\s*(.+)$""").find(line)
            if (ogmNameMatch != null) {
                ogmNames[ogmNameMatch.groupValues[1]] = ogmNameMatch.groupValues[2].trim()
            } else if (ogmTimeMatch != null) {
                ogmTimes[ogmTimeMatch.groupValues[1]] = ogmTimeMatch.groupValues[2].trim()
            } else {
                val tsMatch = Regex("""^(\d{1,2}:\d{2}(?::\d{2}(?:[.,]\d{1,3})?)?)\s*(?:[-–|]\s*)?(.*)$""").find(line)
                if (tsMatch != null) {
                    val startStr = tsMatch.groupValues[1].replace(',', '.')
                    val titleStr = tsMatch.groupValues[2].trim().ifBlank { "Chapter ${parsed.size + 1}" }
                    parsed.add(ChapterItem(startStr, startStr, titleStr))
                }
            }
        }
        if (parsed.isEmpty() && ogmTimes.isNotEmpty()) {
            val keys = ogmTimes.keys.sorted()
            keys.forEachIndexed { i, k ->
                val startStr = ogmTimes[k] ?: "00:00:00.000"
                val nextStartStr = keys.getOrNull(i + 1)?.let { ogmTimes[it] } ?: startStr
                val chTitle = ogmNames[k] ?: "Chapter ${i + 1}"
                parsed.add(ChapterItem(startStr, nextStartStr, chTitle))
            }
        }
    }

    for (i in 0 until parsed.size) {
        val cur = parsed[i]
        if (cur.endTime == cur.startTime && i < parsed.lastIndex) {
            parsed[i] = cur.copy(endTime = parsed[i + 1].startTime)
        }
    }

    return parsed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersTab(
    inputFiles: List<InputMediaFile>,
    chapters: MutableList<ChapterItem>,
    isBusy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    onStatusChange: (String) -> Unit,
    onRequestSave: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    var intervalMins by remember { mutableStateOf("5") }
    var totalChapters by remember { mutableStateOf("12") }
    var injectProgress by remember { mutableStateOf(0f) }
    var injectPercentText by remember { mutableStateOf("0.00 %") }
    var draggingChapterUid by remember { mutableStateOf<String?>(null) }
    var chapterDragOffsetPx by remember { mutableFloatStateOf(0f) }
    var chapterSwipeOffsetPx by remember { mutableFloatStateOf(0f) }
    var pendingDeleteChapterUid by remember { mutableStateOf<String?>(null) }
    val busyState by rememberUpdatedState(isBusy)

    val chapterItemOffset = 1

    val chapterFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        persistReadUriPermission(context.contentResolver, uri)
        scope.launch(Dispatchers.IO) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            } catch (_: Exception) {
                null
            }
            if (text.isNullOrBlank()) {
                withContext(Dispatchers.Main) { onStatusChange("Could not read chapter file.") }
                return@launch
            }
            val imported = parseChapterText(text)
            withContext(Dispatchers.Main) {
                if (imported.isNotEmpty()) {
                    chapters.clear()
                    chapters.addAll(imported)
                    onStatusChange("Imported ${imported.size} chapter(s).")
                } else {
                    onStatusChange("No chapters found in selected file.")
                }
            }
        }
    }

    val pendingChapter = pendingDeleteChapterUid?.let { uid ->
        chapters.firstOrNull { it.uid == uid }
    }
    if (pendingChapter != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteChapterUid = null },
            title = { Text("Delete this chapter?") },
            text = {
                Text(
                    "\"${pendingChapter.title}\" (${pendingChapter.startTime} -> ${pendingChapter.endTime})" +
                        "\nIt will be removed from the chapter list."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cur = chapters.indexOfFirst { it.uid == pendingChapter.uid }
                        if (cur >= 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            chapters.removeAt(cur)
                            onStatusChange("Chapter deleted.")
                        }
                        pendingDeleteChapterUid = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteChapterUid = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val listHPad = if (isCompactPhone()) 8.dp else if (isLandscapeShort()) 10.dp else 14.dp
    val listVPad = if (isCompactPhone()) 6.dp else if (isLandscapeShort()) 6.dp else 10.dp
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(horizontal = listHPad, vertical = listVPad),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "chapter_header") {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Chapter Editor & Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val last = chapters.lastOrNull()?.endTime ?: "00:00:00.000"
                                chapters.add(ChapterItem(last, last, "Chapter ${chapters.size + 1}"))
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val mins = intervalMins.toIntOrNull() ?: 5
                                val count = totalChapters.toIntOrNull() ?: 12
                                chapters.clear()
                                for (i in 0 until count) {
                                    chapters.add(
                                        ChapterItem(
                                            formatSecondsToTimestamp(i * mins * 60.0),
                                            formatSecondsToTimestamp((i + 1) * mins * 60.0),
                                            "Chapter ${i + 1}"
                                        )
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Auto-Generate", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val sorted = chapters.sortedBy { timestampToMillis(it.startTime) }
                                chapters.clear()
                                chapters.addAll(sorted)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStatusChange("Chapters sorted by start time.")
                            },
                            enabled = !isBusy && chapters.size > 1,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sort by Start", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                chapters.reverse()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStatusChange("Chapters reversed.")
                            },
                            enabled = !isBusy && chapters.size > 1,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reverse", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { chapterFilePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val sb = StringBuilder(";FFMETADATA1\n")
                                chapters.forEach { ch ->
                                    sb.append("[CHAPTER]\nTIMEBASE=1/1000\nSTART=${timestampToMillis(ch.startTime)}\nEND=${timestampToMillis(ch.endTime)}\ntitle=${ch.title}\n")
                                }
                                val exportFile = File(context.cacheDir, "chapters_${System.currentTimeMillis()}.txt").apply {
                                    writeText(sb.toString())
                                }
                                onRequestSave(exportFile, "chapters_ffmetadata.txt")
                            },
                            enabled = chapters.isNotEmpty() && !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(intervalMins, { intervalMins = it }, label = { Text("Interval (Mins)") }, modifier = Modifier.weight(1f), trailingIcon = { if (intervalMins.isNotEmpty()) IconButton(onClick = { intervalMins = "" }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                        OutlinedTextField(totalChapters, { totalChapters = it }, label = { Text("Count") }, modifier = Modifier.weight(1f), trailingIcon = { if (totalChapters.isNotEmpty()) IconButton(onClick = { totalChapters = "" }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                    }
                }
            }
        }

        itemsIndexed(
            items = chapters,
            key = { _, ch -> ch.uid }
        ) { idx, ch ->
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        fadeOutSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        placementSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                    .then(
                        if (draggingChapterUid == ch.uid) {
                            Modifier.graphicsLayer {
                                translationY = chapterDragOffsetPx
                                translationX = chapterSwipeOffsetPx
                                shadowElevation = 12.dp.toPx()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chapter #${idx + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row {
                            Box(
                                modifier = Modifier
                                    .size(width = 28.dp, height = 46.dp)
                                    .pointerInput(ch.uid) {
                                        if (busyState) return@pointerInput
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingChapterUid = ch.uid
                                                chapterDragOffsetPx = 0f
                                                chapterSwipeOffsetPx = 0f
                                            },
                                            onDragEnd = {
                                                if (kotlin.math.abs(chapterSwipeOffsetPx) > 110.dp.toPx()) {
                                                    pendingDeleteChapterUid = ch.uid
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                draggingChapterUid = null
                                                chapterDragOffsetPx = 0f
                                                chapterSwipeOffsetPx = 0f
                                            },
                                            onDragCancel = {
                                                draggingChapterUid = null
                                                chapterDragOffsetPx = 0f
                                                chapterSwipeOffsetPx = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) {
                                                    chapterSwipeOffsetPx += dragAmount.x
                                                } else {
                                                    chapterDragOffsetPx += dragAmount.y
                                                    chapterSwipeOffsetPx = 0f
                                                }
                                                val threshold = 70.dp.toPx()
                                                var guard = 0
                                                while (chapterDragOffsetPx > threshold && guard < 10) {
                                                    val cur = chapters.indexOfFirst { it.uid == ch.uid }
                                                    if (cur in 0 until chapters.lastIndex) {
                                                        val tmp = chapters[cur]
                                                        chapters[cur] = chapters[cur + 1]
                                                        chapters[cur + 1] = tmp
                                                        chapterDragOffsetPx -= threshold
                                                    } else break
                                                    guard++
                                                }
                                                while (chapterDragOffsetPx < -threshold && guard < 20) {
                                                    val cur = chapters.indexOfFirst { it.uid == ch.uid }
                                                    if (cur > 0) {
                                                        val tmp = chapters[cur]
                                                        chapters[cur] = chapters[cur - 1]
                                                        chapters[cur - 1] = tmp
                                                        chapterDragOffsetPx += threshold
                                                    } else break
                                                    guard++
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Drag to reorder chapter",
                                    tint = if (draggingChapterUid == ch.uid) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            AppTooltip("Move chapter up") {
                                IconButton(
                                    onClick = {
                                        val cur = chapters.indexOfFirst { it.uid == ch.uid }
                                        if (cur > 0) {
                                            val targetIdx = cur - 1
                                            val a = chapters[cur]
                                            val b = chapters[targetIdx]
                                            chapters[targetIdx] = a
                                            chapters[cur] = b
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStatusChange("Moved chapter to #${targetIdx + 1}")
                                        }
                                    },
                                    enabled = idx > 0 && !isBusy
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Chapter Up")
                                }
                            }
                            AppTooltip("Move chapter down") {
                                IconButton(
                                    onClick = {
                                        val cur = chapters.indexOfFirst { it.uid == ch.uid }
                                        if (cur in 0 until chapters.lastIndex) {
                                            val targetIdx = cur + 1
                                            val a = chapters[cur]
                                            val b = chapters[targetIdx]
                                            chapters[targetIdx] = a
                                            chapters[cur] = b
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStatusChange("Moved chapter to #${targetIdx + 1}")
                                        }
                                    },
                                    enabled = idx < chapters.lastIndex && !isBusy
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Chapter Down")
                                }
                            }
                            AppTooltip("Delete chapter (asks to confirm)") {
                                IconButton(onClick = { pendingDeleteChapterUid = ch.uid }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove chapter")
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ch.startTime, { chapters[idx] = ch.copy(startTime = it) }, label = { Text("Start") }, modifier = Modifier.weight(1f), trailingIcon = { if (ch.startTime.isNotEmpty()) IconButton(onClick = { chapters[idx] = ch.copy(startTime = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                        OutlinedTextField(ch.endTime, { chapters[idx] = ch.copy(endTime = it) }, label = { Text("End") }, modifier = Modifier.weight(1f), trailingIcon = { if (ch.endTime.isNotEmpty()) IconButton(onClick = { chapters[idx] = ch.copy(endTime = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                    }
                    OutlinedTextField(ch.title, { chapters[idx] = ch.copy(title = it) }, label = { Text("Chapter Title") }, modifier = Modifier.fillMaxWidth(), trailingIcon = { if (ch.title.isNotEmpty()) IconButton(onClick = { chapters[idx] = ch.copy(title = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                }
            }
        }

        if (isBusy) {
            item(key = "chapter_progress") {
                ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Injecting chapters...", style = MaterialTheme.typography.bodySmall)
                            Text(injectPercentText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(progress = { injectProgress }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item(key = "chapter_inject_button") {
            Button(
                onClick = {
                    val src = inputFiles.firstOrNull()?.cacheFile ?: return@Button
                    val out = File(context.cacheDir, "chap_${System.currentTimeMillis()}.mkv")
                    val sb = StringBuilder(";FFMETADATA1\n")
                    chapters.forEach {
                        sb.append("[CHAPTER]\nTIMEBASE=1/1000\nSTART=${timestampToMillis(it.startTime)}\nEND=${timestampToMillis(it.endTime)}\ntitle=${it.title}\n")
                    }
                    val metaFile = File(context.cacheDir, "meta_${System.currentTimeMillis()}.txt").apply { writeText(sb.toString()) }
                    val args = listOf(
                        "-i", src.absolutePath, "-i", metaFile.absolutePath,
                        "-map", "0", "-map_metadata", "0", "-map_chapters", "1",
                        "-c", "copy", "-y", out.absolutePath
                    )
                    injectProgress = 0f
                    injectPercentText = formatPercentTwoDecimals(0.0)
                    onBusyChange(true)
                    onStatusChange("Injecting chapters ($injectPercentText)...")
                    scope.launch(Dispatchers.IO) {
                        val durMs = probeDurationMs(src)
                        withContext(Dispatchers.Main) {
                            executeFfmpegArgsWithProgress(
                                args = args,
                                totalDurationMs = durMs,
                                onProgress = { frac, pctText ->
                                    injectProgress = frac
                                    injectPercentText = pctText
                                    onStatusChange("Injecting chapters ($pctText)...")
                                }
                            ) { ok, _ ->
                                metaFile.delete()
                                onBusyChange(false)
                                if (ok && out.exists()) {
                                    onRequestSave(out, "with_chapters.mkv")
                                } else {
                                    onStatusChange("Failed.")
                                }
                            }
                        }
                    }
                },
                enabled = inputFiles.isNotEmpty() && chapters.isNotEmpty() && !isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Inject Chapters Into File #0")
            }
        }
    }
}