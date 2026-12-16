package com.rahul.mkvstudioapp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.focus.onFocusChanged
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
    onRemoveSource: (Int) -> Unit = {},
    onStartMux: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    var showVideoOptions by remember { mutableStateOf(false) }
    var showCmdPreview by remember { mutableStateOf(false) }
    val expandedTrackIds = remember { mutableStateMapOf<String, Boolean>() }
    var focusedField by remember { mutableStateOf<String?>(null) }
    var draggingTrackUid by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var swipeOffsetPx by remember { mutableFloatStateOf(0f) }
    var pendingDeleteTrackUid by remember { mutableStateOf<String?>(null) }
    val busyState by rememberUpdatedState(isBusy)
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

    // Delete confirmation (swipe handle sideways OR trash button).
    val pendingTrack = pendingDeleteTrackUid?.let { uid ->
        tracks.firstOrNull { it.uid == uid }
    }
    if (pendingTrack != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteTrackUid = null },
            title = { Text("Delete this track?") },
            text = {
                Text(
                    "${pendingTrack.type.uppercase()} (${pendingTrack.codec})" +
                        (if (pendingTrack.title.isNotBlank()) " — ${pendingTrack.title}" else "") +
                        "\nIt will be removed from the mux. Your source file stays untouched."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cur = tracks.indexOfFirst { it.uid == pendingTrack.uid }
                        if (cur >= 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            tracks.removeAt(cur)
                        }
                        pendingDeleteTrackUid = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrackUid = null }) {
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
        verticalArrangement = Arrangement.spacedBy(if (isCompactPhone()) 8.dp else 12.dp)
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
                    modifier = Modifier.weight(1f).height(if (isCompactPhone()) 40.dp else 46.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add File(s)")
                }
                OutlinedButton(
                    onClick = onClearAll,
                    enabled = !isBusy && inputFiles.isNotEmpty(),
                    modifier = Modifier.height(if (isCompactPhone()) 40.dp else 46.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear")
                }
            }
        }

        if (tracks.isNotEmpty()) {
            item(key = "mux_select_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tracks (${tracks.count { it.isSelected }}/${tracks.size} selected)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            tracks.indices.forEach { i ->
                                tracks[i] = tracks[i].copy(isSelected = true)
                            }
                        },
                        enabled = !isBusy
                    ) { Text("All") }
                    TextButton(
                        onClick = {
                            tracks.indices.forEach { i ->
                                tracks[i] = tracks[i].copy(isSelected = false)
                            }
                        },
                        enabled = !isBusy
                    ) { Text("None") }
                    TextButton(
                        onClick = {
                            tracks.indices.forEach { i ->
                                tracks[i] = tracks[i].copy(isSelected = !tracks[i].isSelected)
                            }
                        },
                        enabled = !isBusy
                    ) { Text("Invert") }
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "[${f.index}] ${f.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveSource(f.index) },
                                    enabled = !isBusy,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Remove ${f.name} and its tracks",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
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
            // Phone-first default: only the FIRST track starts expanded
            // on compact phones (pattern discoverable, cards compact);
            // tablets start all expanded. User toggles persist per uid
            // for this composition session.
            val phoneCompact = isCompactPhone()
            val isExpanded = expandedTrackIds[trackKey] ?: (!phoneCompact || index == 0)
            val trackIcon = when (track.type.lowercase()) {
                "video" -> Icons.Rounded.Movie
                "audio" -> Icons.Rounded.Audiotrack
                "subtitle" -> Icons.Rounded.Subtitles
                else -> Icons.Rounded.Tune
            }
            val codecChoices = when (track.type.lowercase()) {
                "video" -> listOf("copy", "libvpx-vp9", "libaom-av1", "mpeg4")
                "audio" -> listOf("copy", "aac", "libopus", "ac3", "eac3", "flac", "libmp3lame")
                "subtitle" -> listOf("copy", "srt", "ass", "webvtt", "mov_text")
                else -> listOf("copy")
            }

            val isEditingThisTrack = focusedField?.startsWith("$trackKey|") == true
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isEditingThisTrack) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = MaterialTheme.shapes.large
                            )
                        } else {
                            Modifier
                        }
                    )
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
                        if (draggingTrackUid == trackKey) {
                            Modifier.graphicsLayer {
                                translationY = dragOffsetPx
                                translationX = swipeOffsetPx
                                shadowElevation = 12.dp.toPx()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(
                    modifier = Modifier.padding(if (isCompactPhone()) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPhone()) 8.dp else 10.dp)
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    expandedTrackIds[trackKey] = !isExpanded
                                }
                        ) {
                            Text(
                                "F${track.fileIndex} • ID:${track.trackId} (S:${track.streamIndex}) • ${track.type.uppercase()} (${track.codec})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                track.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) 2 else 1
                            )
                            if (!isExpanded) {
                                val summary = buildList {
                                    if (track.title.isNotBlank()) add(track.title)
                                    if (track.language.isNotBlank() && track.language != "und") {
                                        add(track.language)
                                    }
                                    val flags = buildList {
                                        if (track.isDefault) add("Default")
                                        if (track.isForced) add("Forced")
                                        if (track.isCommentary) add("Commentary")
                                    }
                                    if (flags.isNotEmpty()) add(flags.joinToString("/"))
                                    add(if (trackWillReencode(track)) "Re-encode" else "Copy")
                                }.joinToString("  •  ")
                                if (summary.isNotBlank()) {
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        // Long-press drag handle: drag to reorder live.
                        Box(
                            modifier = Modifier
                                .size(width = 28.dp, height = 46.dp)
                                .pointerInput(trackKey) {
                                    if (busyState) return@pointerInput
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingTrackUid = trackKey
                                            dragOffsetPx = 0f
                                            swipeOffsetPx = 0f
                                        },
                                        onDragEnd = {
                                            // Sideways swipe past threshold
                                            // asks for delete confirmation.
                                            if (kotlin.math.abs(swipeOffsetPx) > 120.dp.toPx()) {
                                                pendingDeleteTrackUid = trackKey
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            draggingTrackUid = null
                                            dragOffsetPx = 0f
                                            swipeOffsetPx = 0f
                                        },
                                        onDragCancel = {
                                            draggingTrackUid = null
                                            dragOffsetPx = 0f
                                            swipeOffsetPx = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            // Horizontal dominates -> swipe-to-delete mode
                                            // (card follows finger sideways);
                                            // vertical -> reorder mode.
                                            if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) {
                                                swipeOffsetPx += dragAmount.x
                                            } else {
                                                dragOffsetPx += dragAmount.y
                                                swipeOffsetPx = 0f
                                            }
                                            // Swap whenever the drag crosses
                                            // roughly half a card (~90dp);
                                            // animateItem slides the layout.
                                            val threshold = 90.dp.toPx()
                                            var guard = 0
                                            while (dragOffsetPx > threshold && guard < 10) {
                                                val cur = tracks.indexOfFirst { it.uid == trackKey }
                                                if (cur in 0 until tracks.lastIndex) {
                                                    tracks.add(cur + 1, tracks.removeAt(cur))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    dragOffsetPx -= threshold
                                                } else break
                                                guard++
                                            }
                                            while (dragOffsetPx < -threshold && guard < 20) {
                                                val cur = tracks.indexOfFirst { it.uid == trackKey }
                                                if (cur > 0) {
                                                    tracks.add(cur - 1, tracks.removeAt(cur))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    dragOffsetPx += threshold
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
                                contentDescription = "Drag to reorder track",
                                tint = if (draggingTrackUid == trackKey) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        AppTooltip(if (isExpanded) "Collapse track details" else "Expand track flags & properties") {
                            IconButton(onClick = { expandedTrackIds[trackKey] = !isExpanded }) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Tune,
                                    contentDescription = "Track Flags & Properties"
                                )
                            }
                        }
                        AppTooltip("Delete track (asks to confirm) — or drag handle sideways") {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    pendingDeleteTrackUid = trackKey
                                },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete track"
                                )
                            }
                        }
                        AppTooltip("Move track up") {
                            IconButton(
                                onClick = {
                                    val cur = tracks.indexOfFirst { it.uid == trackKey }
                                    if (cur > 0) {
                                        tracks.add(cur - 1, tracks.removeAt(cur))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                enabled = index > 0 && !isBusy
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                            }
                        }
                        AppTooltip("Move track down") {
                            IconButton(
                                onClick = {
                                    val cur = tracks.indexOfFirst { it.uid == trackKey }
                                    if (cur in 0 until tracks.lastIndex) {
                                        tracks.add(cur + 1, tracks.removeAt(cur))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                enabled = index < tracks.size - 1 && !isBusy
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = track.title,
                            onValueChange = { tracks[index] = track.copy(title = it) },
                            label = { Text("Track Title") },
                            modifier = Modifier.weight(1.5f).onFocusChanged { st ->
                                focusedField = if (st.isFocused) "$trackKey|title" else null
                            },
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
                            singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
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
                            trailingIcon = {
                                if (track.trackId.isNotEmpty()) {
                                    IconButton(onClick = { tracks[index] = track.copy(trackId = "") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Clear field"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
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
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.onFocusChanged { st ->
                                    focusedField = if (st.isFocused) "$trackKey|language" else if (focusedField == "$trackKey|language") null else focusedField
                                }
                            ) {
                                LanguageDropdown(
                                    selectedLang = track.language,
                                    trackType = track.type
                                ) { newLang ->
                                    tracks[index] = track.copy(language = newLang)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = track.delayMs,
                                    onValueChange = { tracks[index] = track.copy(delayMs = it) },
                                    label = { Text("Delay (ms)") },
                                    trailingIcon = {
                                        if (track.delayMs.isNotEmpty()) {
                                            IconButton(onClick = { tracks[index] = track.copy(delayMs = "") }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Clear,
                                                    contentDescription = "Clear field"
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).onFocusChanged { st ->
                                        focusedField = if (st.isFocused) "$trackKey|delay" else null
                                    },
                                    singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                                )
                                if (track.type.equals("audio", true)) {
                                    OutlinedTextField(
                                        value = track.pitchSemitones,
                                        onValueChange = { tracks[index] = track.copy(pitchSemitones = it) },
                                        label = { Text("Pitch (semitones)") },
                                        trailingIcon = {
                                            if (track.pitchSemitones.isNotEmpty()) {
                                                IconButton(onClick = { tracks[index] = track.copy(pitchSemitones = "") }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Clear,
                                                        contentDescription = "Clear field"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).onFocusChanged { st ->
                                            focusedField = if (st.isFocused) "$trackKey|pitch" else null
                                        },
                                        singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = track.stretchFactor,
                                        onValueChange = { tracks[index] = track.copy(stretchFactor = it) },
                                        label = { Text("Stretch (1.0)") },
                                        trailingIcon = {
                                            if (track.stretchFactor.isNotEmpty()) {
                                                IconButton(onClick = { tracks[index] = track.copy(stretchFactor = "") }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Clear,
                                                        contentDescription = "Clear field"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).onFocusChanged { st ->
                                            focusedField = if (st.isFocused) "$trackKey|stretch" else null
                                        },
                                        singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                                    )
                                }
                            }
                            if (track.type.equals("video", true)) {
                                // Frame rate: original source fps is kept on every
                                // re-encode (crop/mirror/codec) instead of
                                // ffmpeg's 30 fps default. "Auto" opts out.
                                val fpsLabel = when (track.frameRateMode) {
                                    "Auto" -> "Auto (ffmpeg default)"
                                    else -> formatFpsForDisplay(track.sourceFrameRate).ifBlank { "Original (detected)" }
                                }
                                Text(
                                    "Frame Rate — $fpsLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Original", "Auto").forEach { m ->
                                        FilterChip(
                                            selected = track.frameRateMode == m,
                                            onClick = { tracks[index] = track.copy(frameRateMode = m) },
                                            label = { Text(if (m == "Original") "Keep Original FPS" else "Auto") }
                                        )
                                    }
                                }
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
                                        OutlinedTextField(track.cropW, { tracks[index] = track.copy(cropW = it) }, label = { Text("W") }, modifier = Modifier.weight(1f), trailingIcon = { if (track.cropW.isNotEmpty()) IconButton(onClick = { tracks[index] = track.copy(cropW = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                                        OutlinedTextField(track.cropH, { tracks[index] = track.copy(cropH = it) }, label = { Text("H") }, modifier = Modifier.weight(1f), trailingIcon = { if (track.cropH.isNotEmpty()) IconButton(onClick = { tracks[index] = track.copy(cropH = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                                        OutlinedTextField(track.cropX, { tracks[index] = track.copy(cropX = it) }, label = { Text("X") }, modifier = Modifier.weight(1f), trailingIcon = { if (track.cropX.isNotEmpty()) IconButton(onClick = { tracks[index] = track.copy(cropX = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                                        OutlinedTextField(track.cropY, { tracks[index] = track.copy(cropY = it) }, label = { Text("Y") }, modifier = Modifier.weight(1f), trailingIcon = { if (track.cropY.isNotEmpty()) IconButton(onClick = { tracks[index] = track.copy(cropY = "") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = track.handlerName,
                                onValueChange = { tracks[index] = track.copy(handlerName = it) },
                                label = { Text("Handler Name") },
                                trailingIcon = {
                                    if (track.handlerName.isNotEmpty()) {
                                        IconButton(onClick = { tracks[index] = track.copy(handlerName = "") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Clear field"
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Target Codec / Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val willReencode = trackWillReencode(track)
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (willReencode) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = if (willReencode) "Re-encode" else "Copy (no re-encode)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (willReencode) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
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
                                OutlinedTextField(value = displayWidth, onValueChange = onDisplayWidthChange, label = { Text("Width", maxLines = 1) }, modifier = Modifier.weight(1f), trailingIcon = { if (displayWidth.isNotEmpty()) IconButton(onClick = { onDisplayWidthChange("") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                                OutlinedTextField(value = displayHeight, onValueChange = onDisplayHeightChange, label = { Text("Height", maxLines = 1) }, modifier = Modifier.weight(1f), trailingIcon = { if (displayHeight.isNotEmpty()) IconButton(onClick = { onDisplayHeightChange("") }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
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
                trailingIcon = {
                    if (outputName.isNotEmpty()) {
                        IconButton(onClick = { onOutputNameChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear field"
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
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
