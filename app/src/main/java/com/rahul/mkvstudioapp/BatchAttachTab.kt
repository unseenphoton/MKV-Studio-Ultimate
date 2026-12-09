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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchQueueTab(
    vm: MkvStudioViewModel,
    onStatusChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { persistReadUriPermission(context.contentResolver, it) }
            vm.batchUris.clear()
            vm.batchUris.addAll(uris)
            vm.batchLogs = "Queued ${uris.size} files."
            vm.persistRetainedState()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri: Uri? ->
        if (treeUri != null && vm.batchUris.isNotEmpty()) {
            persistTreeUriPermission(context.contentResolver, treeUri)
            val outDir = DocumentFile.fromTreeUri(context, treeUri)
            if (outDir == null) {
                vm.batchLogs = "Could not access output folder."
                onStatusChange(vm.batchLogs)
                return@rememberLauncherForActivityResult
            }
            vm.isBusy = true
            vm.batchProgress = 0f
            vm.batchPercentText = formatPercentTwoDecimals(0.0)
            vm.persistRetainedState()
            scope.launch(Dispatchers.IO) {
                var okCount = 0
                val totalFiles = vm.batchUris.size
                val notes = mutableListOf<String>()
                vm.batchUris.forEachIndexed { idx, itemUri ->
                    val baseBatchPct = (idx.toDouble() / totalFiles.toDouble()) * 100.0
                    withContext(Dispatchers.Main) {
                        vm.batchProgress = (baseBatchPct / 100.0).toFloat()
                        vm.batchPercentText = formatPercentTwoDecimals(baseBatchPct)
                        onStatusChange("Batch ${idx + 1}/$totalFiles (${vm.batchPercentText})...")
                    }
                    val cached = copyUriToCache(context, itemUri, "batch")
                    if (cached == null) {
                        notes.add("#${idx + 1}: cache copy failed")
                        return@forEachIndexed
                    }
                    val durMs = probeDurationMs(cached)
                    val orig = cached.name.substringAfter("_").substringAfter("_")
                    val outName = ensureMkvExtension(orig.substringBeforeLast(".") + "_muxed.mkv")
                    val tempOut = File(context.cacheDir, "bout_${System.currentTimeMillis()}_$outName")
                    val cmd = mutableListOf("-i", cached.absolutePath, "-map", "0:v")
                    cmd.addAll(if (vm.keepAudioLang.isNotBlank()) listOf("-map", "0:a:m:language:${vm.keepAudioLang.trim()}?") else listOf("-map", "0:a?"))
                    cmd.addAll(if (vm.keepSubLang.isNotBlank()) listOf("-map", "0:s:m:language:${vm.keepSubLang.trim()}?") else listOf("-map", "0:s?"))
                    if (!vm.stripOldAttachments) cmd.addAll(listOf("-map", "0:t?"))
                    vm.attachments.forEachIndexed { aIdx, att ->
                        cmd.addAll(listOf("-attach", att.file.absolutePath, "-metadata:s:t:$aIdx", "mimetype=${att.mimeType}"))
                    }
                    cmd.addAll(listOf("-map_chapters", if (vm.keepChapters) "0" else "-1", "-c", "copy", "-y", tempOut.absolutePath))

                    var itemDone = false
                    var itemOk = false
                    withContext(Dispatchers.Main) {
                        executeFfmpegArgsWithProgress(
                            args = cmd,
                            totalDurationMs = durMs,
                            onProgress = { itemFrac, _ ->
                                val overallPct = ((idx.toDouble() + itemFrac.toDouble()) / totalFiles.toDouble()) * 100.0
                                scope.launch(Dispatchers.Main) {
                                    vm.batchProgress = (overallPct / 100.0).toFloat()
                                    vm.batchPercentText = formatPercentTwoDecimals(overallPct)
                                    onStatusChange("Batch ${idx + 1}/$totalFiles (${vm.batchPercentText})...")
                                }
                            }
                        ) { ok, _ ->
                            itemOk = ok
                            itemDone = true
                        }
                    }
                    while (!itemDone) {
                        kotlinx.coroutines.delay(50L)
                    }

                    if (itemOk && tempOut.exists()) {
                        val doc = outDir.createFile("video/x-matroska", outName)
                        if (doc != null && copyFileToUri(context, tempOut, doc.uri)) {
                            okCount++
                        } else {
                            notes.add("$outName: save failed")
                        }
                        tempOut.delete()
                    } else {
                        notes.add("$outName: mux failed")
                    }
                    cached.delete()
                }
                withContext(Dispatchers.Main) {
                    vm.batchProgress = 1f
                    vm.batchPercentText = formatPercentTwoDecimals(100.0)
                    vm.isBusy = false
                    val summary = "Batch complete: $okCount/$totalFiles saved (100.00 %)."
                    vm.batchLogs = if (notes.isEmpty()) summary else "$summary\n" + notes.joinToString("\n")
                    vm.persistRetainedState()
                    onStatusChange(summary)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Batch Episode Processor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(onClick = { multiPicker.launch(arrayOf("*/*")) }, enabled = !vm.isBusy) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Select Episodes (${vm.batchUris.size})")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(vm.keepAudioLang, { vm.keepAudioLang = it }, label = { Text("Audio Lang (jpn)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(vm.keepSubLang, { vm.keepSubLang = it }, label = { Text("Sub Lang (eng)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    if (vm.isBusy) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Processing queue...", style = MaterialTheme.typography.bodySmall)
                                Text(vm.batchPercentText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(progress = { vm.batchProgress }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Button(
                        onClick = { folderPicker.launch(null) },
                        enabled = vm.batchUris.isNotEmpty() && !vm.isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Output Folder & Run Batch")
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Text(vm.batchLogs, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsTab(
    attachments: MutableList<AttachmentItem>,
    stripOldAttachments: Boolean,
    onStripOldAttachmentsChange: (Boolean) -> Unit,
    onAddAttachment: () -> Unit,
    onAddCoverArt: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val hasCoverArt = attachments.any { it.isCoverArt || isImageAttachment(it) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Thumbnails, Cover Art & Fonts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Add or remove cover art / album art for audio or video files, or attach fonts and files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(onClick = onAddCoverArt) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Cover / Art")
                        }
                        OutlinedButton(onClick = onAddAttachment) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add File")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = stripOldAttachments,
                            onClick = { onStripOldAttachmentsChange(!stripOldAttachments) },
                            label = { Text("Remove Existing") }
                        )
                        if (hasCoverArt) {
                            OutlinedButton(
                                onClick = {
                                    val removed = attachments.filter { it.isCoverArt || isImageAttachment(it) }
                                    removed.forEach { it.file.delete() }
                                    attachments.removeAll { it.isCoverArt || isImageAttachment(it) }
                                    onStatusChange("Removed ${removed.size} cover/album art item(s).")
                                }
                            ) {
                                Icon(Icons.Rounded.HideImage, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remove Cover Art")
                            }
                        }
                    }
                }
            }
        }
        itemsIndexed(
            items = attachments,
            key = { idx, att -> "att_${att.name}_${att.file.absolutePath}_$idx" }
        ) { idx, att ->
            val isPic = att.isCoverArt || isImageAttachment(att)
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                        placementSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    ),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPic) Icons.Rounded.Album else Icons.Rounded.Description,
                        contentDescription = null,
                        tint = if (isPic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (att.isCoverArt) "${att.name} (Cover / Album Art)" else att.name,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(att.mimeType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isImageAttachment(att)) {
                        IconButton(
                            onClick = {
                                val nextCover = !att.isCoverArt
                                attachments[idx] = att.copy(isCoverArt = nextCover)
                                onStatusChange(if (nextCover) "Marked as cover/album art." else "Unmarked cover/album art.")
                            }
                        ) {
                            Icon(
                                imageVector = if (att.isCoverArt) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Toggle Cover Art"
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val removed = attachments.removeAt(idx)
                            removed.file.delete()
                            onStatusChange("Removed ${removed.name}.")
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove attachment")
                    }
                }
            }
        }
    }
}