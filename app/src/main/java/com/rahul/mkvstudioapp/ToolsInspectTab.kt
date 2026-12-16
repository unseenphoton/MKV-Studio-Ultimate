package com.rahul.mkvstudioapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arthenica.ffmpegkit.FFprobeKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectConsoleTab(
    inputFiles: List<InputMediaFile>,
    moreInfo: MutableList<MoreInfoItem>,
    isBusy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    onStatusChange: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current
    var selectedFileIdx by remember { mutableStateOf(0) }
    var showRawJson by remember { mutableStateOf(false) }
    var probeOutput by remember { mutableStateOf("Select a loaded source file and tap Inspect MediaInfo.") }
    var newInfoTarget by remember { mutableStateOf("global") }
    var newInfoKey by remember { mutableStateOf("") }
    var newInfoValue by remember { mutableStateOf("") }

    val safeIdx = if (inputFiles.isEmpty()) 0 else selectedFileIdx.coerceIn(0, inputFiles.lastIndex)
    val activeFile = inputFiles.getOrNull(safeIdx)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "MEDIAINFO & MORE INFO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (inputFiles.isEmpty()) {
                        Text(
                            "Load one or more files first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Source [${activeFile?.index}]: ${activeFile?.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { selectedFileIdx = (safeIdx - 1).coerceAtLeast(0) },
                                enabled = safeIdx > 0 && !isBusy
                            ) {
                                Text("Prev File")
                            }
                            OutlinedButton(
                                onClick = { selectedFileIdx = (safeIdx + 1).coerceAtMost(inputFiles.lastIndex) },
                                enabled = safeIdx < inputFiles.lastIndex && !isBusy
                            ) {
                                Text("Next File")
                            }
                            FilterChip(
                                selected = showRawJson,
                                onClick = { showRawJson = !showRawJson },
                                label = { Text("Raw JSON") }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val target = activeFile ?: return@Button
                                    onBusyChange(true)
                                    onStatusChange("Inspecting ${target.name}...")
                                    scope.launch(Dispatchers.IO) {
                                        val resultText = if (showRawJson) {
                                            FFprobeKit.execute(
                                                "-v quiet -print_format json -show_format -show_streams -show_chapters -show_private_data \"${target.cacheFile.absolutePath}\""
                                            ).output ?: "No output from FFprobe."
                                        } else {
                                            probeFormattedMediaInfo(target.cacheFile)
                                        }
                                        withContext(Dispatchers.Main) {
                                            probeOutput = resultText
                                            onBusyChange(false)
                                            onStatusChange("MediaInfo loaded.")
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Inspect MediaInfo")
                            }
                            OutlinedIconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(probeOutput))
                                    onStatusChange("Copied MediaInfo output.")
                                },
                                enabled = probeOutput.isNotBlank()
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Output")
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = probeOutput,
                    style = MonospaceCodeStyle,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "MORE INFO (${moreInfo.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(newInfoTarget, { newInfoTarget = it }, label = { Text("Target", maxLines = 1) }, modifier = Modifier.weight(1f), trailingIcon = { if (newInfoTarget.isNotEmpty()) IconButton(onClick = { newInfoTarget = "" }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                        OutlinedTextField(newInfoKey, { newInfoKey = it }, label = { Text("Info Key") }, modifier = Modifier.weight(1f), trailingIcon = { if (newInfoKey.isNotEmpty()) IconButton(onClick = { newInfoKey = "" }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                    }
                    OutlinedTextField(newInfoValue, { newInfoValue = it }, label = { Text("Info Value") }, modifier = Modifier.fillMaxWidth(), trailingIcon = { if (newInfoValue.isNotEmpty()) IconButton(onClick = { newInfoValue = "" }) { Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear field") } }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }))
                    FilledTonalButton(
                        onClick = {
                            if (newInfoKey.isNotBlank()) {
                                moreInfo.add(MoreInfoItem(newInfoTarget.ifBlank { "global" }, newInfoKey.trim(), newInfoValue))
                                newInfoKey = ""
                                newInfoValue = ""
                                onStatusChange("Added More Info entry.")
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add More Info")
                    }
                }
            }
        }

        itemsIndexed(moreInfo, key = { idx, item -> "info_${item.target}_${item.key}_$idx" }) { idx, item ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("[${item.target}] ${item.key}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = item.value,
                            onValueChange = { moreInfo[idx] = item.copy(value = it) },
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
                            singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus(); keyboardController?.hide() }),
                        )
                    }
                    IconButton(onClick = { if (idx in moreInfo.indices) moreInfo.removeAt(idx) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete More Info")
                    }
                }
            }
        }
    }
}