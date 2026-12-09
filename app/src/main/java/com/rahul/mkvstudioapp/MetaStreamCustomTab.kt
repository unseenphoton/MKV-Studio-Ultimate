package com.rahul.mkvstudioapp

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun StreamTagsSubTab(
    tracks: MutableList<MediaTrack>,
    onStatusChange: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(tracks, key = { _, t -> t.uid }) { idx, track ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "F${track.fileIndex} • ID:${track.trackId} (S:${track.streamIndex}) • ${track.type.uppercase()} (${track.codec})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = track.title,
                            onValueChange = { tracks[idx] = track.copy(title = it) },
                            label = { Text("Track Title") },
                            modifier = Modifier.weight(1.4f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = track.trackId,
                            onValueChange = { newId ->
                                tracks[idx] = track.copy(
                                    trackId = newId,
                                    streamIndex = newId.trim().toIntOrNull() ?: track.streamIndex
                                )
                            },
                            label = { Text("Track ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    LanguageDropdown(
                        selectedLang = track.language,
                        trackType = track.type
                    ) { newLang ->
                        tracks[idx] = track.copy(language = newLang)
                    }
                    OutlinedTextField(
                        value = track.handlerName,
                        onValueChange = { tracks[idx] = track.copy(handlerName = it) },
                        label = { Text("Handler Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = track.isDefault,
                            onClick = { tracks[idx] = track.copy(isDefault = !track.isDefault) },
                            label = { Text("Default") }
                        )
                        FilterChip(
                            selected = track.isForced,
                            onClick = { tracks[idx] = track.copy(isForced = !track.isForced) },
                            label = { Text("Forced") }
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = { onStatusChange("Stream tags updated for Multiplexing.") },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Apply Stream Tags")
            }
        }
    }
}

@Composable
fun CustomTagsSubTab(
    moreInfo: MutableList<MoreInfoItem>,
    onStatusChange: (String) -> Unit
) {
    var target by remember { mutableStateOf("global") }
    var key by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var editingIndex by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Other / Custom Tag", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Target (global, v:0, a:0, s:0)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = { Text("Tag Key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = { Text("Tag Value") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (key.isNotBlank()) {
                                moreInfo.add(MoreInfoItem(target.ifBlank { "global" }, key.trim(), value))
                                key = ""
                                value = ""
                                onStatusChange("Added custom tag.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Tag")
                    }
                }
            }
        }

        itemsIndexed(moreInfo, key = { idx, item -> "custom_${item.target}_${item.key}_$idx" }) { idx, item ->
            val isEditing = editingIndex == idx
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "[${item.target}] ${item.key}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                item.value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { editingIndex = if (isEditing) null else idx }) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    contentDescription = if (isEditing) "Done Editing Tag" else "Edit Tag"
                                )
                            }
                            IconButton(
                                onClick = {
                                    moreInfo.removeAt(idx)
                                    if (editingIndex == idx) {
                                        editingIndex = null
                                    } else if (editingIndex != null && editingIndex!! > idx) {
                                        editingIndex = editingIndex!! - 1
                                    }
                                    onStatusChange("Removed tag.")
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Tag")
                            }
                        }
                    }

                    if (isEditing) {
                        OutlinedTextField(
                            value = item.target,
                            onValueChange = { updated ->
                                moreInfo[idx] = item.copy(target = updated)
                            },
                            label = { Text("Target (global, v:0, a:0, s:0)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = item.key,
                            onValueChange = { updated ->
                                moreInfo[idx] = item.copy(key = updated)
                            },
                            label = { Text("Tag Key") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = item.value,
                            onValueChange = { updated ->
                                moreInfo[idx] = item.copy(value = updated)
                            },
                            label = { Text("Tag Value") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }
        }
    }
}
