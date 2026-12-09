package com.rahul.mkvstudioapp

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
    val listState = rememberLazyListState()
    var intervalMins by remember { mutableStateOf("5") }
    var totalChapters by remember { mutableStateOf("12") }
    var injectProgress by remember { mutableStateOf(0f) }
    var injectPercentText by remember { mutableStateOf("0.00 %") }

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

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "chapter_header") {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Chapter Editor & Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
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
                            Text("Auto-Generate")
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
                            Text("Import")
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
                            Text("Export")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(intervalMins, { intervalMins = it }, label = { Text("Interval (Mins)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(totalChapters, { totalChapters = it }, label = { Text("Count") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }
            }
        }

        itemsIndexed(
            items = chapters,
            key = { idx, _ -> "chap_slot_$idx" }
        ) { idx, ch ->
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                        placementSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chapter #${idx + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val targetIdx = idx - 1
                                        val a = chapters[idx]
                                        val b = chapters[targetIdx]
                                        chapters[targetIdx] = a
                                        chapters[idx] = b
                                        onStatusChange("Moved chapter to #${targetIdx + 1}")
                                        scope.launch {
                                            listState.animateScrollToItem((chapterItemOffset + targetIdx).coerceAtLeast(0))
                                        }
                                    }
                                },
                                enabled = idx > 0 && !isBusy
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Chapter Up")
                            }
                            IconButton(
                                onClick = {
                                    if (idx < chapters.lastIndex) {
                                        val targetIdx = idx + 1
                                        val a = chapters[idx]
                                        val b = chapters[targetIdx]
                                        chapters[targetIdx] = a
                                        chapters[idx] = b
                                        onStatusChange("Moved chapter to #${targetIdx + 1}")
                                        scope.launch {
                                            listState.animateScrollToItem(chapterItemOffset + targetIdx)
                                        }
                                    }
                                },
                                enabled = idx < chapters.lastIndex && !isBusy
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Chapter Down")
                            }
                            IconButton(onClick = { chapters.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove chapter")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ch.startTime, { chapters[idx] = ch.copy(startTime = it) }, label = { Text("Start") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(ch.endTime, { chapters[idx] = ch.copy(endTime = it) }, label = { Text("End") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(ch.title, { chapters[idx] = ch.copy(title = it) }, label = { Text("Chapter Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
        }

        if (isBusy) {
            item(key = "chapter_progress") {
                ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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