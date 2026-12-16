package com.rahul.mkvstudioapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.input.ImeAction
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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var newTarget by remember { mutableStateOf("global") }
    var newKey by remember { mutableStateOf("") }
    var newValue by remember { mutableStateOf("") }
    var editingInfoIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim scrollable chip sub-navigation: SecondaryTabRow reserved
        // a tall two-line height and clipped/wrapped labels on phones.
        // Chips stay one line, scroll horizontally when needed, and
        // take ~half the vertical space.
        val subTitles = listOf("General", "Cast & Crew", "Series & IDs", "More Info")
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 8.dp)
        ) {
            itemsIndexed(subTitles) { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = { Text(label, maxLines = 1) }
                )
            }
        }

        when (subTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Wipe existing tags before writing", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 2)
                            Switch(checked = wipeOldMetadata, onCheckedChange = onWipeOldMetadataChange)
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = metaFields.title,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(title = it)) },
                        label = { Text("Title") },
                        trailingIcon = {
                            if (metaFields.title.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(title = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.artist,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(artist = it)) },
                        label = { Text("Artist") },
                        trailingIcon = {
                            if (metaFields.artist.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(artist = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.album,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(album = it)) },
                        label = { Text("Album") },
                        trailingIcon = {
                            if (metaFields.album.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(album = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.albumArtist,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(albumArtist = it)) },
                        label = { Text("Album Artist") },
                        trailingIcon = {
                            if (metaFields.albumArtist.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(albumArtist = "")) }) {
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
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.genre,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(genre = it)) },
                            label = { Text("Genre", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.genre.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(genre = "")) }) {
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
                        OutlinedTextField(
                            value = metaFields.date,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(date = it)) },
                            label = { Text("Year", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.date.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(date = "")) }) {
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
                }
                item {
                    OutlinedTextField(
                        value = metaFields.description,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(description = it)) },
                        label = { Text("Description / Synopsis") },
                        trailingIcon = {
                            if (metaFields.description.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(description = "")) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear field"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = metaFields.comment,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(comment = it)) },
                        label = { Text("Comment") },
                        trailingIcon = {
                            if (metaFields.comment.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(comment = "")) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear field"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = metaFields.director,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(director = it)) },
                        label = { Text("Director") },
                        trailingIcon = {
                            if (metaFields.director.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(director = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.producer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(producer = it)) },
                        label = { Text("Producer") },
                        trailingIcon = {
                            if (metaFields.producer.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(producer = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.composer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(composer = it)) },
                        label = { Text("Composer") },
                        trailingIcon = {
                            if (metaFields.composer.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(composer = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.writer,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(writer = it)) },
                        label = { Text("Writer / Lyricist") },
                        trailingIcon = {
                            if (metaFields.writer.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(writer = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.actor,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(actor = it)) },
                        label = { Text("Actor / Lead Cast") },
                        trailingIcon = {
                            if (metaFields.actor.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(actor = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.copyright,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(copyright = it)) },
                        label = { Text("Copyright") },
                        trailingIcon = {
                            if (metaFields.copyright.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(copyright = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.license,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(license = it)) },
                        label = { Text("License") },
                        trailingIcon = {
                            if (metaFields.license.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(license = "")) }) {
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

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = metaFields.show,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(show = it)) },
                        label = { Text("TV Show / Series") },
                        trailingIcon = {
                            if (metaFields.show.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(show = "")) }) {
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
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.seasonNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(seasonNumber = it)) },
                            label = { Text("Season #", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.seasonNumber.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(seasonNumber = "")) }) {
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
                        OutlinedTextField(
                            value = metaFields.episodeId,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(episodeId = it)) },
                            label = { Text("Episode", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.episodeId.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(episodeId = "")) }) {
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
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metaFields.trackNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(trackNumber = it)) },
                            label = { Text("Track #", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.trackNumber.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(trackNumber = "")) }) {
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
                        OutlinedTextField(
                            value = metaFields.discNumber,
                            onValueChange = { onMetaFieldsChange(metaFields.copy(discNumber = it)) },
                            label = { Text("Disc #", maxLines = 1) },
                            trailingIcon = {
                                if (metaFields.discNumber.isNotEmpty()) {
                                    IconButton(onClick = { onMetaFieldsChange(metaFields.copy(discNumber = "")) }) {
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
                }
                item {
                    OutlinedTextField(
                        value = metaFields.publisher,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(publisher = it)) },
                        label = { Text("Publisher") },
                        trailingIcon = {
                            if (metaFields.publisher.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(publisher = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.isrc,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(isrc = it)) },
                        label = { Text("ISRC / Catalog ID") },
                        trailingIcon = {
                            if (metaFields.isrc.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(isrc = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.encoder,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(encoder = it)) },
                        label = { Text("Encoder") },
                        trailingIcon = {
                            if (metaFields.encoder.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(encoder = "")) }) {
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
                item {
                    OutlinedTextField(
                        value = metaFields.muxingApp,
                        onValueChange = { onMetaFieldsChange(metaFields.copy(muxingApp = it)) },
                        label = { Text("Muxing App") },
                        trailingIcon = {
                            if (metaFields.muxingApp.isNotEmpty()) {
                                IconButton(onClick = { onMetaFieldsChange(metaFields.copy(muxingApp = "")) }) {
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

            3 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Custom Metadata Tag", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = newTarget,
                                onValueChange = { newTarget = it },
                                label = { Text("Target (e.g. global, g, s:0, v:0, a:0)") },
                                trailingIcon = {
                                    if (newTarget.isNotEmpty()) {
                                        IconButton(onClick = { newTarget = "" }) {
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
                            OutlinedTextField(
                                value = newKey,
                                onValueChange = { newKey = it },
                                label = { Text("Tag Key") },
                                trailingIcon = {
                                    if (newKey.isNotEmpty()) {
                                        IconButton(onClick = { newKey = "" }) {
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
                            OutlinedTextField(
                                value = newValue,
                                onValueChange = { newValue = it },
                                label = { Text("Tag Value") },
                                trailingIcon = {
                                    if (newValue.isNotEmpty()) {
                                        IconButton(onClick = { newValue = "" }) {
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
                itemsIndexed(
                    items = moreInfo,
                    key = { idx, item -> "moreinfo_${item.target}_${item.key}_$idx" }
                ) { idx, item ->
                    val isEditing = editingInfoIndex == idx
                    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.target} • ${item.key}", fontWeight = FontWeight.SemiBold)
                                    Text(item.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        editingInfoIndex = if (isEditing) null else idx
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                                        contentDescription = if (isEditing) "Done editing" else "Edit tag"
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx in moreInfo.indices) moreInfo.removeAt(idx)
                                        if (editingInfoIndex == idx) {
                                            editingInfoIndex = null
                                        } else if (editingInfoIndex != null && editingInfoIndex!! > idx) {
                                            editingInfoIndex = editingInfoIndex!! - 1
                                        }
                                        onStatusChange("Removed More Info tag.")
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tag")
                                }
                            }
                            if (isEditing) {
                                OutlinedTextField(
                                    value = item.target,
                                    onValueChange = { updated -> moreInfo[idx] = item.copy(target = updated) },
                                    label = { Text("Target (global, g, s:0, v:0, a:0)") },
                                    trailingIcon = {
                                        if (item.target.isNotEmpty()) {
                                            IconButton(onClick = { moreInfo[idx] = item.copy(target = "") }) {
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
                                OutlinedTextField(
                                    value = item.key,
                                    onValueChange = { updated -> moreInfo[idx] = item.copy(key = updated) },
                                    label = { Text("Tag Key") },
                                    trailingIcon = {
                                        if (item.key.isNotEmpty()) {
                                            IconButton(onClick = { moreInfo[idx] = item.copy(key = "") }) {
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
                                OutlinedTextField(
                                    value = item.value,
                                    onValueChange = { updated -> moreInfo[idx] = item.copy(value = updated) },
                                    label = { Text("Tag Value") },
                                    trailingIcon = {
                                        if (item.value.isNotEmpty()) {
                                            IconButton(onClick = { moreInfo[idx] = item.copy(value = "") }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Clear,
                                                    contentDescription = "Clear field"
                                                )
                                            }
                                        }
                                    },
                        modifier = Modifier.fillMaxWidth(),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = {
                                            editingInfoIndex = null
                                            onStatusChange("Updated More Info tag.")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = { editingInfoIndex = null },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
