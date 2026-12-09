package com.rahul.mkvstudioapp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MuxTab(
    inputFiles: List<InputMediaFile>,
    tracks: MutableList<MediaTrack>,
    attachments: List<AttachmentItem>,
    metaFields: MetadataFields,
    moreInfo: List<MoreInfoItem>,
    outputName: String,
    onOutputNameChange: (String) -> Unit,
    wipeOldMetadata: Boolean,
    onWipeOldMetadataChange: (Boolean) -> Unit,
    keepChapters: Boolean,
    onKeepChaptersChange: (Boolean) -> Unit,
    stripOldAttachments: Boolean,
    onStripOldAttachmentsChange: (Boolean) -> Unit,
    videoAspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    displayWidth: String,
    onDisplayWidthChange: (String) -> Unit,
    displayHeight: String,
    onDisplayHeightChange: (String) -> Unit,
    videoRotation: String,
    onVideoRotationChange: (String) -> Unit,
    stereoMode: String,
    onStereoModeChange: (String) -> Unit,
    isBusy: Boolean,
    onAddSource: () -> Unit,
    onClearAll: () -> Unit,
    onStartMux: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showVideoOptions by remember { mutableStateOf(false) }
    var showCmdPreview by remember { mutableStateOf(false) }
    val expandedTrackIds = remember { mutableStateMapOf<String, Boolean>() }
    val extensions = listOf(".mkv", ".mp4", ".webm", ".mov", ".ts", ".mka", ".m4a", ".ogg", ".opus", ".flac")

    val trackItemOffset = if (inputFiles.isNotEmpty()) 2 else 1

    fun setExclusiveDefaultForType(targetIdx: Int, trackType: String) {
        val currentDefault = tracks[targetIdx].isDefault
        val nextDefault = !currentDefault
        if (nextDefault) {
            tracks.indices.forEach { i ->
                if (tracks[i].type.equals(trackType, ignoreCase = true)) {
                    tracks[i] = tracks[i].copy(isDefault = i == targetIdx)
                }
            }
        } else {
            tracks[targetIdx] = tracks[targetIdx].copy(isDefault = false)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mux_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onAddSource,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add File(s)")
                }
                OutlinedButton(
                    onClick = onClearAll,
                    enabled = !isBusy && inputFiles.isNotEmpty(),
                    modifier = Modifier.height(46.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear")
                }
            }
        }

        if (inputFiles.isNotEmpty()) {
            item(key = "mux_sources") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "SOURCE FILES (${inputFiles.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        inputFiles.forEach { f ->
                            Text(
                                "[${f.index}] ${f.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = tracks,
            key = { _, t -> t.uid }
        ) { index, track ->
            val trackKey = track.uid
            val isExpanded = expandedTrackIds[trackKey] ?: true
            val trackIcon = when (track.type.lowercase()) {
                "video" -> Icons.Rounded.Movie
                "audio" -> Icons.Rounded.Audiotrack
                "subtitle" -> Icons.Rounded.Subtitles
                else -> Icons.Rounded.Tune
            }
            val codecChoices = when (track.type.lowercase()) {
                "video" -> listOf("copy", "libx264", "libx265", "libvpx-vp9")
                "audio" -> listOf("copy", "aac", "libopus", "ac3", "eac3", "flac", "libmp3lame")
                "subtitle" -> listOf("copy", "srt", "ass", "webvtt", "mov_text")
                else -> listOf("copy")
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                        placementSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = track.isSelected,
                            onCheckedChange = { tracks[index] = track.copy(isSelected = it) }
                        )
                        Icon(
                            imageVector = trackIcon,
                            contentDescription = track.type,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "F${track.fileIndex} • ID:${track.trackId} (S:${track.streamIndex}) • ${track.type.uppercase()} (${track.codec})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                track.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { expandedTrackIds[trackKey] = !isExpanded }) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Tune,
                                contentDescription = "Track Flags & Properties"
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val targetIdx = index - 1
                                    tracks.add(targetIdx, tracks.removeAt(index))
                                    scope.launch {
                                        listState.animateScrollToItem((trackItemOffset + targetIdx).coerceAtLeast(0))
                                    }
                                }
                            },
                            enabled = index > 0 && !isBusy
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                        }
                        IconButton(
                            onClick = {
                                if (index < tracks.size - 1) {
                                    val targetIdx = index + 1
                                    tracks.add(targetIdx, tracks.removeAt(index))
                                    scope.launch {
                                        listState.animateScrollToItem(trackItemOffset + targetIdx)
                                    }
                                }
                            },
                            enabled = index < tracks.size - 1 && !isBusy
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = track.title,
                            onValueChange = { tracks[index] = track.copy(title = it) },
                            label = { Text("Track Title") },
                            trailingIcon = {
                                if (track.title.isNotEmpty()) {
                                    IconButton(onClick = { tracks[index] = track.copy(title = "") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Clear Track Title"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1.5f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = track.trackId,
                            onValueChange = { newId ->
                                val parsedStream = newId.trim().toIntOrNull()
                                tracks[index] = track.copy(
                                    trackId = newId,
                                    streamIndex = parsedStream ?: track.streamIndex
                                )
                            },
                            label = { Text("Track ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(selected = track.isDefault, onClick = { setExclusiveDefaultForType(index, track.type) }, label = { Text("Default") })
                        FilterChip(selected = track.isForced, onClick = { tracks[index] = track.copy(isForced = !track.isForced) }, label = { Text("Forced") })
                        FilterChip(selected = track.isOriginal, onClick = { tracks[index] = track.copy(isOriginal = !track.isOriginal) }, label = { Text("Original") })
                        FilterChip(selected = track.isCommentary, onClick = { tracks[index] = track.copy(isCommentary = !track.isCommentary) }, label = { Text("Commentary") })
                        FilterChip(selected = track.isHearingImpaired, onClick = { tracks[index] = track.copy(isHearingImpaired = !track.isHearingImpaired) }, label = { Text("HI / SDH") })
                        FilterChip(selected = track.isVisualImpaired, onClick = { tracks[index] = track.copy(isVisualImpaired = !track.isVisualImpaired) }, label = { Text("Visual Imp.") })
                        FilterChip(selected = track.isDescriptions, onClick = { tracks[index] = track.copy(isDescriptions = !track.isDescriptions) }, label = { Text("Descriptions") })
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LanguageDropdown(
                                selectedLang = track.language,
                                trackType = track.type
                            ) { newLang ->
                                tracks[index] = track.copy(language = newLang)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = track.delayMs,
                                    onValueChange = { tracks[index] = track.copy(delayMs = it) },
                                    label = { Text("Delay (ms)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                if (track.type.equals("audio", true)) {
                                    OutlinedTextField(
                                        value = track.pitchSemitones,
                                        onValueChange = { tracks[index] = track.copy(pitchSemitones = it) },
                                        label = { Text("Pitch (semitones)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = track.stretchFactor,
                                        onValueChange = { tracks[index] = track.copy(stretchFactor = it) },
                                        label = { Text("Stretch (1.0)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                            }
                            if (track.type.equals("video", true)) {
                                Text("Mirror Video", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("None", "Horizontal", "Vertical", "Both").forEach { m ->
                                        FilterChip(
                                            selected = track.mirrorMode == m,
                                            onClick = { tracks[index] = track.copy(mirrorMode = m) },
                                            label = { Text(m) }
                                        )
                                    }
                                }
                                FilterChip(
                                    selected = track.cropEnabled,
                                    onClick = { tracks[index] = track.copy(cropEnabled = !track.cropEnabled) },
                                    label = { Text("Crop Dimensions (W:H:X:Y)") }
                                )
                                if (track.cropEnabled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(track.cropW, { tracks[index] = track.copy(cropW = it) }, label = { Text("W") }, modifier = Modifier.weight(1f), singleLine = true)
                                        OutlinedTextField(track.cropH, { tracks[index] = track.copy(cropH = it) }, label = { Text("H") }, modifier = Modifier.weight(1f), singleLine = true)
                                        OutlinedTextField(track.cropX, { tracks[index] = track.copy(cropX = it) }, label = { Text("X") }, modifier = Modifier.weight(1f), singleLine = true)
                                        OutlinedTextField(track.cropY, { tracks[index] = track.copy(cropY = it) }, label = { Text("Y") }, modifier = Modifier.weight(1f), singleLine = true)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = track.handlerName,
                                onValueChange = { tracks[index] = track.copy(handlerName = it) },
                                label = { Text("Handler Name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }

                    Text("Target Codec / Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        codecChoices.forEach { cChoice ->
                            FilterChip(
                                selected = track.targetCodec.equals(cChoice, ignoreCase = true),
                                onClick = { tracks[index] = track.copy(targetCodec = cChoice) },
                                label = { Text(if (cChoice == "copy") "Copy (Lossless)" else cChoice) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "mux_container_options") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Container, Extension & Video Geometry", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showVideoOptions = !showVideoOptions }) {
                            Text(if (showVideoOptions) "Hide" else "Options")
                        }
                    }

                    Text("Output Extension / Container", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        extensions.forEach { ext ->
                            val isCurrent = outputName.endsWith(ext, ignoreCase = true)
                            FilterChip(
                                selected = isCurrent,
                                onClick = {
                                    val base = outputName.substringBeforeLast(".").ifBlank { "output_muxed" }
                                    onOutputNameChange("$base$ext")
                                },
                                label = { Text(ext) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = keepChapters, onClick = { onKeepChaptersChange(!keepChapters) }, label = { Text("Chapters") })
                        FilterChip(selected = wipeOldMetadata, onClick = { onWipeOldMetadataChange(!wipeOldMetadata) }, label = { Text("Wipe Tags") })
                        FilterChip(selected = stripOldAttachments, onClick = { onStripOldAttachmentsChange(!stripOldAttachments) }, label = { Text("Strip Att") })
                    }

                    AnimatedVisibility(
                        visible = showVideoOptions,
                        enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Keep", "16:9", "4:3", "2.39:1").forEach { ar ->
                                    FilterChip(selected = videoAspectRatio == ar, onClick = { onAspectRatioChange(ar) }, label = { Text(ar) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = displayWidth, onValueChange = onDisplayWidthChange, label = { Text("Width") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(value = displayHeight, onValueChange = onDisplayHeightChange, label = { Text("Height") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Keep", "0", "90", "180", "270").forEach { rot ->
                                    FilterChip(selected = videoRotation == rot, onClick = { onVideoRotationChange(rot) }, label = { Text(if (rot == "Keep") "Rot" else "${rot}°") })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Keep", "mono", "side_by_side_left", "top_bottom_left").forEach { m ->
                                    FilterChip(selected = stereoMode == m, onClick = { onStereoModeChange(m) }, label = { Text(m) })
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "mux_output_name") {
            OutlinedTextField(
                value = outputName,
                onValueChange = onOutputNameChange,
                label = { Text("Output File Name & Extension") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        item(key = "mux_start_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartMux,
                    enabled = tracks.any { it.isSelected } && !isBusy,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBusy) "Muxing..." else "Start Multiplexing")
                }
                OutlinedIconButton(
                    onClick = { showCmdPreview = !showCmdPreview },
                    enabled = inputFiles.isNotEmpty()
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = "Toggle CLI Preview")
                }
            }
        }

        if (showCmdPreview && inputFiles.isNotEmpty()) {
            item(key = "mux_cmd_preview") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "ffmpeg " + buildMuxCommandList(
                            inputFiles, tracks, attachments, metaFields, moreInfo,
                            wipeOldMetadata, keepChapters, stripOldAttachments,
                            videoAspectRatio, displayWidth, displayHeight,
                            videoRotation, stereoMode, File("/out.mkv")
                        ).joinToString(" "),
                        style = MonospaceCodeStyle,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
