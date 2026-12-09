package com.rahul.mkvstudioapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MetadataTabs(
    metaFields: MetadataFields,
    onMetaFieldsChange: (MetadataFields) -> Unit,
    tracks: MutableList<MediaTrack>,
    moreInfo: MutableList<MoreInfoItem>,
    wipeOldMetadata: Boolean,
    onWipeOldMetadataChange: (Boolean) -> Unit,
    onStatusChange: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var newTarget by remember { mutableStateOf("global") }
    var newKey by remember { mutableStateOf("") }
    var newValue by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("General") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Cast & Crew") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Series & IDs") })
            Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("More Info") })
        }

        when (subTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Wipe existing tags before writing", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = wipeOldMetadata, onCheckedChange = onWipeOldMetadataChange)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = metaFields.title,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(title = it)) },
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.artist,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(artist = it)) },
                        label = { Text("Artist") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.album,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(album = it)) },
                        label = { Text("Album") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.albumArtist,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(albumArtist = it)) },
                        label = { Text("Album Artist") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.genre,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(genre = it)) },
                            label = { Text("Genre") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = metaFields.date,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(date = it)) },
                            label = { Text("Year / Date") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = metaFields.description,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(description = it)) },
                        label = { Text("Description / Synopsis") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.comment,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(comment = it)) },
                        label = { Text("Comment") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = metaFields.director,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(director = it)) },
                        label = { Text("Director") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.producer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(producer = it)) },
                        label = { Text("Producer") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.composer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(composer = it)) },
                        label = { Text("Composer") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.writer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(writer = it)) },
                        label = { Text("Writer / Lyricist") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.actor,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(actor = it)) },
                        label = { Text("Actor / Lead Cast") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.copyright,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(copyright = it)) },
                        label = { Text("Copyright") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.license,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(license = it)) },
                        label = { Text("License") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = metaFields.show,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(show = it)) },
                        label = { Text("TV Show / Series") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.seasonNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(seasonNumber = it)) },
                            label = { Text("Season #") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = metaFields.episodeId,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(episodeId = it)) },
                            label = { Text("Episode ID") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.trackNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(trackNumber = it)) },
                            label = { Text("Track #") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = metaFields.discNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(discNumber = it)) },
                            label = { Text("Disc #") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = metaFields.publisher,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(publisher = it)) },
                        label = { Text("Publisher") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.isrc,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(isrc = it)) },
                        label = { Text("ISRC / Catalog ID") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.encoder,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(encoder = it)) },
                        label = { Text("Encoder") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.muxingApp,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(muxingApp = it)) },
                        label = { Text("Muxing App") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            3 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Custom Metadata Tag", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = newTarget,
                                onValueChange = { newTarget = it },
                                label = { Text("Target (e.g. global, g, s:0, v:0, a:0)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newKey,
                                onValueChange = { newKey = it },
                                label = { Text("Tag Key") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newValue,
                                onValueChange = { newValue = it },
                                label = { Text("Tag Value") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (newKey.isNotBlank()) {
                                        moreInfo.add(MoreInfoItem(newTarget.ifBlank { "global" }, newKey.trim(), newValue))
                                        newKey = ""
                                        newValue = ""
                                        onStatusChange("Added custom tag.")
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Tag")
                            }
                        }
                    }
                }
                itemsIndexed(moreInfo) { idx, item ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.target} • ${item.key}", fontWeight = FontWeight.SemiBold)
                                Text(item.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { moreInfo.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tag")
                            }
                        }
                    }
                }
            }
        }
    }
}