package com.rahul.mkvstudioapp

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.SaveAlt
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.FileInputStream
import java.util.Locale

private data class ExtractAttempt(
    val extension: String,
    val outputFile: File,
    val args: List<String>
)

private data class PendingExportItem(
    val file: File,
    val suggestedName: String
)

private fun copyFileToDownloads(context: Context, sourceFile: File, displayName: String): Boolean {
    if (!sourceFile.exists() || sourceFile.length() <= 0L) return false
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MKVStudio")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: return false
            val doneValues = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            true
        } else {
            val downloadsDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "MKVStudio"
            )
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val target = File(downloadsDir, displayName)
            FileInputStream(sourceFile).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target.exists() && target.length() > 0L
        }
    } catch (_: Throwable) {
        false
    }
}

private fun runFfmpegSafe(
    args: List<String>,
    onResult: (ok: Boolean, log: String) -> Unit
) {
    try {
        executeFfmpegArgs(args) { ok, log ->
            val safeLog = if (log.isBlank()) {
                if (ok) {
                    "Completed with empty log output."
                } else {
                    "FFmpeg failed with empty log output. Args: ${args.joinToString(" ")}"
                }
            } else {
                log
            }
            onResult(ok, safeLog)
        }
    } catch (t: Throwable) {
        onResult(
            false,
            "Exception running FFmpeg: ${t.javaClass.simpleName}: ${t.message ?: "unknown"}\nArgs: ${args.joinToString(" ")}"
        )
    }
}

private fun buildExtractAttempts(
    srcFile: File,
    track: MediaTrack,
    extractCodecMode: String,
    baseOutFile: File
): List<ExtractAttempt> {
    val codec = track.codec.lowercase(Locale.US).trim()
    val type = track.type.lowercase(Locale.US).trim()
    val details = track.details.lowercase(Locale.US)
    val mode = extractCodecMode.lowercase(Locale.US).trim()
    val mapSpec = "0:${track.streamIndex}"
    val parentDir = baseOutFile.parentFile ?: srcFile.parentFile

    fun outWithExt(ext: String): File =
        File(parentDir, "${baseOutFile.nameWithoutExtension}.$ext")

    val isImageTrack = details.contains("attached pic") ||
        (type == "video" && codec in listOf("mjpeg", "png", "webp", "bmp", "gif", "tiff"))

    if (isImageTrack) {
        val candidates = buildList {
            if (codec.contains("png")) add("png" to "png")
            if (codec.contains("webp")) add("webp" to "copy")
            if (codec.contains("bmp")) add("bmp" to "bmp")
            if (codec.contains("gif")) add("gif" to "gif")
            if (codec.contains("tiff")) add("tiff" to "tiff")
            add("jpg" to "mjpeg")
            add("png" to "png")
            add("webp" to "webp")
            add("bmp" to "bmp")
        }.distinctBy { it.first }

        return candidates.map { (ext, vCodec) ->
            val target = outWithExt(ext)
            ExtractAttempt(
                extension = ext,
                outputFile = target,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-c:v", vCodec,
                    "-frames:v", "1",
                    "-update", "1",
                    "-y", target.absolutePath
                )
            )
        }
    }

    if (type == "subtitle") {
        val isBitmapSub = codec.contains("pgs") || codec.contains("dvd_subtitle") ||
            codec.contains("vobsub") || codec.contains("dvb_subtitle")
        if (isBitmapSub) {
            val subExt = when {
                codec.contains("pgs") || codec.contains("hdmv_pgs") -> "sup"
                codec.contains("dvd_subtitle") || codec.contains("vobsub") -> "sub"
                else -> "mks"
            }
            val muxer = when (subExt) {
                "sup" -> "sup"
                "sub" -> "dvd"
                else -> "matroska"
            }
            val primaryTarget = outWithExt(subExt)
            val fallbackTarget = outWithExt("mks")
            return listOf(
                ExtractAttempt(
                    extension = subExt,
                    outputFile = primaryTarget,
                    args = listOf(
                        "-i", srcFile.absolutePath,
                        "-map", mapSpec,
                        "-vn", "-an",
                        "-c:s", "copy",
                        "-f", muxer,
                        "-y", primaryTarget.absolutePath
                    )
                ),
                ExtractAttempt(
                    extension = "mks",
                    outputFile = fallbackTarget,
                    args = listOf(
                        "-i", srcFile.absolutePath,
                        "-map", mapSpec,
                        "-vn", "-an",
                        "-c:s", "copy",
                        "-f", "matroska",
                        "-y", fallbackTarget.absolutePath
                    )
                )
            ).distinctBy { it.extension }
        }

        val preferredExt = when {
            mode == "ass" || mode == "ssa" -> "ass"
            mode == "vtt" || mode == "webvtt" -> "vtt"
            mode == "srt" -> "srt"
            codec.contains("ass") || codec.contains("ssa") -> "ass"
            codec.contains("webvtt") || codec.contains("vtt") -> "vtt"
            else -> "srt"
        }
        val preferredCodec = when (preferredExt) {
            "ass" -> "ass"
            "vtt" -> "webvtt"
            else -> "srt"
        }

        val attempts = mutableListOf<ExtractAttempt>()
        val firstTarget = outWithExt(preferredExt)
        attempts.add(
            ExtractAttempt(
                extension = preferredExt,
                outputFile = firstTarget,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-vn", "-an",
                    "-c:s", preferredCodec,
                    "-y", firstTarget.absolutePath
                )
            )
        )
        listOf("srt" to "srt", "ass" to "ass", "vtt" to "webvtt").forEach { (ext, enc) ->
            if (ext != preferredExt) {
                val t = outWithExt(ext)
                attempts.add(
                    ExtractAttempt(
                        extension = ext,
                        outputFile = t,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-an",
                            "-c:s", enc,
                            "-y", t.absolutePath
                        )
                    )
                )
            }
        }
        if (!codec.contains("mov_text")) {
            val mksCopyTarget = outWithExt("mks")
            attempts.add(
                ExtractAttempt(
                    extension = "mks",
                    outputFile = mksCopyTarget,
                    args = listOf(
                        "-i", srcFile.absolutePath,
                        "-map", mapSpec,
                        "-vn", "-an",
                        "-c:s", "copy",
                        "-f", "matroska",
                        "-y", mksCopyTarget.absolutePath
                    )
                )
            )
        }
        val mksSrtTarget = outWithExt("mks")
        attempts.add(
            ExtractAttempt(
                extension = "mks",
                outputFile = mksSrtTarget,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-vn", "-an",
                    "-c:s", "srt",
                    "-f", "matroska",
                    "-y", mksSrtTarget.absolutePath
                )
            )
        )
        return attempts.distinctBy { it.extension }
    }

    if (type == "audio") {
        val attempts = mutableListOf<ExtractAttempt>()
        when (mode) {
            "aac" -> {
                val aacTarget = outWithExt("aac")
                val m4aTarget = outWithExt("m4a")
                attempts.add(
                    ExtractAttempt(
                        extension = "aac",
                        outputFile = aacTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec.contains("aac")) "copy" else "aac",
                            "-f", "adts",
                            "-y", aacTarget.absolutePath
                        )
                    )
                )
                attempts.add(
                    ExtractAttempt(
                        extension = "m4a",
                        outputFile = m4aTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec.contains("aac")) "copy" else "aac",
                            "-f", "mp4",
                            "-y", m4aTarget.absolutePath
                        )
                    )
                )
            }
            "m4a" -> {
                val m4aTarget = outWithExt("m4a")
                val canCopyToM4a = codec.contains("aac") || codec.contains("alac") || codec.contains("mp3")
                attempts.add(
                    ExtractAttempt(
                        extension = "m4a",
                        outputFile = m4aTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (canCopyToM4a) "copy" else "aac",
                            "-f", "mp4",
                            "-y", m4aTarget.absolutePath
                        )
                    )
                )
            }
            "eac3" -> {
                val eac3Target = outWithExt("eac3")
                attempts.add(
                    ExtractAttempt(
                        extension = "eac3",
                        outputFile = eac3Target,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec == "eac3") "copy" else "eac3",
                            "-f", "eac3",
                            "-y", eac3Target.absolutePath
                        )
                    )
                )
            }
            "flac" -> {
                val flacTarget = outWithExt("flac")
                attempts.add(
                    ExtractAttempt(
                        extension = "flac",
                        outputFile = flacTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec.contains("flac")) "copy" else "flac",
                            "-f", "flac",
                            "-y", flacTarget.absolutePath
                        )
                    )
                )
            }
            "opus" -> {
                val opusTarget = outWithExt("opus")
                attempts.add(
                    ExtractAttempt(
                        extension = "opus",
                        outputFile = opusTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec.contains("opus")) "copy" else "libopus",
                            "-f", "ogg",
                            "-y", opusTarget.absolutePath
                        )
                    )
                )
            }
            "mp3" -> {
                val mp3Target = outWithExt("mp3")
                attempts.add(
                    ExtractAttempt(
                        extension = "mp3",
                        outputFile = mp3Target,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-vn", "-sn",
                            "-c:a", if (codec.contains("mp3")) "copy" else "libmp3lame",
                            "-f", "mp3",
                            "-y", mp3Target.absolutePath
                        )
                    )
                )
            }
            else -> {
                when {
                    codec.contains("aac") -> {
                        val aacTarget = outWithExt("aac")
                        val m4aTarget = outWithExt("m4a")
                        attempts.add(
                            ExtractAttempt(
                                extension = "aac",
                                outputFile = aacTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "adts",
                                    "-y", aacTarget.absolutePath
                                )
                            )
                        )
                        attempts.add(
                            ExtractAttempt(
                                extension = "m4a",
                                outputFile = m4aTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "mp4",
                                    "-y", m4aTarget.absolutePath
                                )
                            )
                        )
                    }
                    codec.contains("opus") -> {
                        val opusTarget = outWithExt("opus")
                        attempts.add(
                            ExtractAttempt(
                                extension = "opus",
                                outputFile = opusTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "ogg",
                                    "-y", opusTarget.absolutePath
                                )
                            )
                        )
                    }
                    codec.contains("vorbis") -> {
                        val oggTarget = outWithExt("ogg")
                        attempts.add(
                            ExtractAttempt(
                                extension = "ogg",
                                outputFile = oggTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "ogg",
                                    "-y", oggTarget.absolutePath
                                )
                            )
                        )
                    }
                    codec.contains("flac") -> {
                        val flacTarget = outWithExt("flac")
                        attempts.add(
                            ExtractAttempt(
                                extension = "flac",
                                outputFile = flacTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "flac",
                                    "-y", flacTarget.absolutePath
                                )
                            )
                        )
                    }
                    codec == "mp3" -> {
                        val mp3Target = outWithExt("mp3")
                        attempts.add(
                            ExtractAttempt(
                                extension = "mp3",
                                outputFile = mp3Target,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "mp3",
                                    "-y", mp3Target.absolutePath
                                )
                            )
                        )
                    }
                    codec == "ac3" -> {
                        val ac3Target = outWithExt("ac3")
                        attempts.add(
                            ExtractAttempt(
                                extension = "ac3",
                                outputFile = ac3Target,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "ac3",
                                    "-y", ac3Target.absolutePath
                                )
                            )
                        )
                    }
                    codec == "eac3" -> {
                        val eac3Target = outWithExt("eac3")
                        attempts.add(
                            ExtractAttempt(
                                extension = "eac3",
                                outputFile = eac3Target,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "eac3",
                                    "-y", eac3Target.absolutePath
                                )
                            )
                        )
                    }
                    codec.contains("dts") -> {
                        val dtsTarget = outWithExt("dts")
                        attempts.add(
                            ExtractAttempt(
                                extension = "dts",
                                outputFile = dtsTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "dts",
                                    "-y", dtsTarget.absolutePath
                                )
                            )
                        )
                    }
                    codec.startsWith("pcm_") -> {
                        val wavTarget = outWithExt("wav")
                        attempts.add(
                            ExtractAttempt(
                                extension = "wav",
                                outputFile = wavTarget,
                                args = listOf(
                                    "-i", srcFile.absolutePath,
                                    "-map", mapSpec,
                                    "-vn", "-sn",
                                    "-c:a", "copy",
                                    "-f", "wav",
                                    "-y", wavTarget.absolutePath
                                )
                            )
                        )
                    }
                }
            }
        }

        val mkaTarget = outWithExt("mka")
        attempts.add(
            ExtractAttempt(
                extension = "mka",
                outputFile = mkaTarget,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-vn", "-sn",
                    "-c:a", "copy",
                    "-f", "matroska",
                    "-y", mkaTarget.absolutePath
                )
            )
        )
        val fallbackM4aTarget = outWithExt("m4a")
        attempts.add(
            ExtractAttempt(
                extension = "m4a",
                outputFile = fallbackM4aTarget,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-vn", "-sn",
                    "-c:a", "aac",
                    "-f", "mp4",
                    "-y", fallbackM4aTarget.absolutePath
                )
            )
        )
        return attempts.distinctBy { it.extension }
    }

    if (type == "data") {
        val binTarget = outWithExt("bin")
        return listOf(
            ExtractAttempt(
                extension = "bin",
                outputFile = binTarget,
                args = listOf(
                    "-i", srcFile.absolutePath,
                    "-map", mapSpec,
                    "-vn", "-an", "-sn",
                    "-c", "copy",
                    "-f", "data",
                    "-y", binTarget.absolutePath
                )
            )
        )
    }

    val videoAttempts = mutableListOf<ExtractAttempt>()
    if (mode == "copy") {
        when {
            codec.contains("h264") || codec.contains("avc") -> {
                val h264Target = outWithExt("h264")
                val mp4Target = outWithExt("mp4")
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "h264",
                        outputFile = h264Target,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-bsf:v", "h264_mp4toannexb",
                            "-f", "h264",
                            "-y", h264Target.absolutePath
                        )
                    )
                )
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "mp4",
                        outputFile = mp4Target,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-f", "mp4",
                            "-y", mp4Target.absolutePath
                        )
                    )
                )
            }
            codec.contains("hevc") || codec.contains("h265") -> {
                val hevcTarget = outWithExt("hevc")
                val mp4Target = outWithExt("mp4")
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "hevc",
                        outputFile = hevcTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-bsf:v", "hevc_mp4toannexb",
                            "-f", "hevc",
                            "-y", hevcTarget.absolutePath
                        )
                    )
                )
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "mp4",
                        outputFile = mp4Target,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-f", "mp4",
                            "-y", mp4Target.absolutePath
                        )
                    )
                )
            }
            codec.contains("vp9") || codec.contains("av1") || codec.contains("vp8") -> {
                val ivfTarget = outWithExt("ivf")
                val webmTarget = outWithExt("webm")
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "ivf",
                        outputFile = ivfTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-f", "ivf",
                            "-y", ivfTarget.absolutePath
                        )
                    )
                )
                videoAttempts.add(
                    ExtractAttempt(
                        extension = "webm",
                        outputFile = webmTarget,
                        args = listOf(
                            "-i", srcFile.absolutePath,
                            "-map", mapSpec,
                            "-an", "-sn",
                            "-c:v", "copy",
                            "-f", "webm",
                            "-y", webmTarget.absolutePath
                        )
                    )
                )
            }
        }
    }

    val mkvTarget = outWithExt("mkv")
    val mp4Target = outWithExt("mp4")
    // Re-encoded extracts must keep the ORIGINAL fps, not ffmpeg's 30 fps default.
    val extractFpsFilter = if (mode == "copy") null else fpsFilterForTrack(track)
    val extractRate = if (mode == "copy") null else fpsOutputRateForTrack(track)
    fun videoExtractArgs(target: File, format: String): List<String> = buildList {
        addAll(listOf("-i", srcFile.absolutePath, "-map", mapSpec, "-an", "-sn"))
        if (extractFpsFilter != null) {
            addAll(listOf("-vf", extractFpsFilter))
        } else if (extractRate != null) {
            addAll(listOf("-r", extractRate))
        }
        val enc = if (mode == "copy") "copy" else bestVideoEncoder(target.extension)
        addAll(listOf("-c:v", enc))
        if (enc != "copy") addAll(videoEncodeOptions(enc))
        addAll(listOf("-f", format, "-y", target.absolutePath))
    }
    videoAttempts.add(
        ExtractAttempt(
            extension = "mkv",
            outputFile = mkvTarget,
            args = videoExtractArgs(mkvTarget, "matroska")
        )
    )
    videoAttempts.add(
        ExtractAttempt(
            extension = "mp4",
            outputFile = mp4Target,
            args = videoExtractArgs(mp4Target, "mp4")
        )
    )
    return videoAttempts.distinctBy { it.extension }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsSplitExtractTab(
    inputFiles: List<InputMediaFile>,
    tracks: List<MediaTrack>,
    isBusy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    onStatusChange: (String) -> Unit,
    onRecordLog: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onRequestSave: (File, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val quickDownloadsQueue = remember { mutableStateListOf<PendingExportItem>() }

    fun pruneStaleExports() {
        quickDownloadsQueue.removeAll { item -> !item.file.exists() || item.file.length() <= 0L }
    }

    fun enqueueExport(file: File, suggestedName: String) {
        if (!file.exists() || file.length() <= 0L) return
        pruneStaleExports()
        quickDownloadsQueue.add(PendingExportItem(file = file, suggestedName = suggestedName))
        onRequestSave(file, suggestedName)
    }

    var startTime by remember { mutableStateOf("00:00:00") }
    var endTime by remember { mutableStateOf("00:01:00") }
    var accurateCut by remember { mutableStateOf(false) }
    var splitKeepChapters by remember { mutableStateOf(true) }
    var splitOutputExt by remember { mutableStateOf("mkv") }

    val selectedExtractUids = remember(tracks) {
        mutableStateListOf<String>().apply {
            tracks.firstOrNull()?.let { add(it.uid) }
        }
    }
    var extractCodecMode by remember { mutableStateOf("copy") }
    var multiExtractBundleMode by remember { mutableStateOf("Individual") }

    var mergeOutputExt by remember { mutableStateOf("mkv") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isCompactPhone()) 8.dp else 14.dp, vertical = if (isCompactPhone()) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val validExports = quickDownloadsQueue.filter { it.file.exists() && it.file.length() > 0L }
        if (validExports.isNotEmpty()) {
            item(key = "tools_export_location_card") {
                val latestItem = validExports.last()
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Quick Downloads (${validExports.size} recent)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Last file: ${latestItem.suggestedName} (${latestItem.file.length() / 1024} KB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    quickDownloadsQueue.remove(latestItem)
                                    if (latestItem.file.exists()) {
                                        onRequestSave(latestItem.file, latestItem.suggestedName)
                                    }
                                    pruneStaleExports()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Choose Folder")
                            }
                            OutlinedButton(
                                onClick = {
                                    quickDownloadsQueue.remove(latestItem)
                                    val saved = copyFileToDownloads(context, latestItem.file, latestItem.suggestedName)
                                    if (saved) {
                                        latestItem.file.delete()
                                        onStatusChange("Saved to Downloads/MKVStudio/${latestItem.suggestedName}")
                                    } else {
                                        onStatusChange("Downloads save failed; choose folder instead.")
                                    }
                                    pruneStaleExports()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SaveAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Save Downloads")
                            }
                        }
                    }
                }
            }
        }

        item(key = "tools_split_cut") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Split / Cut Media",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start", maxLines = 1) },
                            trailingIcon = {
                                if (startTime.isNotEmpty()) {
                                    IconButton(onClick = { startTime = "" }) {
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
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End", maxLines = 1) },
                            trailingIcon = {
                                if (endTime.isNotEmpty()) {
                                    IconButton(onClick = { endTime = "" }) {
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = accurateCut,
                            onClick = { accurateCut = !accurateCut },
                            label = { Text("Re-encode Cut (Frame Accurate)") }
                        )
                        FilterChip(
                            selected = splitKeepChapters,
                            onClick = { splitKeepChapters = !splitKeepChapters },
                            label = { Text("Keep Chapters") }
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("mkv", "mp4", "webm").forEach { ext ->
                            FilterChip(
                                selected = splitOutputExt.equals(ext, ignoreCase = true),
                                onClick = { splitOutputExt = ext },
                                label = { Text(".$ext") }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val src = inputFiles.firstOrNull()?.cacheFile ?: return@Button
                            val cleanExt = splitOutputExt.lowercase().ifBlank { "mkv" }
                            val out = File(context.cacheDir, "cut_${System.currentTimeMillis()}.$cleanExt")
                            onBusyChange(true)
                            onStatusChange("Cutting segment...")

                            val args = buildList {
                                if (!accurateCut) {
                                    addAll(listOf("-ss", startTime.trim(), "-to", endTime.trim()))
                                }
                                addAll(listOf("-i", src.absolutePath))
                                if (accurateCut) {
                                    addAll(listOf("-ss", startTime.trim(), "-to", endTime.trim()))
                                }
                                addAll(listOf("-map", "0"))
                                addAll(listOf("-map_chapters", if (splitKeepChapters) "0" else "-1"))
                                if (accurateCut) {
                                    // Frame-accurate re-encode: pin ORIGINAL fps
                                    // (was silently exported at 30 fps).
                                    tracks.firstOrNull { it.type.equals("video", true) }
                                        ?.let { fpsFilterForTrack(it) }
                                        ?.let { addAll(listOf("-vf", it)) }
                                    val cutEnc = bestVideoEncoder(cleanExt)
                                    addAll(listOf("-c:v", cutEnc))
                                    addAll(videoEncodeOptions(cutEnc))
                                    addAll(listOf("-c:a", "aac", "-c:s", "copy"))
                                } else {
                                    addAll(listOf("-c", "copy"))
                                }
                                addAll(listOf("-y", out.absolutePath))
                            }

                            runFfmpegSafe(args) { _, log ->
                                onBusyChange(false)
                                val fileValid = out.exists() && out.length() > 0L
                                onRecordLog("Cut Segment (.$cleanExt)", fileValid, "CMD: ffmpeg ${args.joinToString(" ")}\n\n$log")
                                if (fileValid) {
                                    onStatusChange("Segment ready to save.")
                                    enqueueExport(out, "cut_segment.$cleanExt")
                                } else {
                                    out.delete()
                                    onStatusChange("Cut failed: ${log.takeLast(100)}")
                                }
                            }
                        },
                        enabled = inputFiles.isNotEmpty() && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cut & Export Segment")
                    }
                }
            }
        }

        item(key = "tools_extract_tracks") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Extract Track(s) (${selectedExtractUids.size} selected)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    selectedExtractUids.clear()
                                    selectedExtractUids.addAll(tracks.map { it.uid })
                                },
                                enabled = tracks.isNotEmpty() && !isBusy
                            ) {
                                Text("All")
                            }
                            TextButton(
                                onClick = { selectedExtractUids.clear() },
                                enabled = selectedExtractUids.isNotEmpty() && !isBusy
                            ) {
                                Text("None")
                            }
                        }
                    }

                    if (selectedExtractUids.size > 1) {
                        Text(
                            "Multi-Track Output Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Individual", "Combined MKV").forEach { modeOption ->
                                FilterChip(
                                    selected = multiExtractBundleMode == modeOption,
                                    onClick = { multiExtractBundleMode = modeOption },
                                    label = { Text(modeOption) }
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("copy", "aac", "m4a", "eac3", "flac", "opus", "mp3", "srt", "ass", "vtt").forEach { mode ->
                            FilterChip(
                                selected = extractCodecMode == mode,
                                onClick = { extractCodecMode = mode },
                                label = {
                                    Text(if (mode == "copy") "Auto / Raw Copy" else mode.uppercase())
                                }
                            )
                        }
                    }

                    if (tracks.isEmpty()) {
                        Text(
                            "No tracks loaded yet. Add media in Mux first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tracks.forEach { t ->
                            val checked = selectedExtractUids.contains(t.uid)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedExtractUids.contains(t.uid)) {
                                                selectedExtractUids.add(t.uid)
                                            }
                                        } else {
                                            selectedExtractUids.remove(t.uid)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "F${t.fileIndex} • ID:${t.trackId} (S:${t.streamIndex}) • ${t.type.uppercase()} (${t.codec})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (t.title.isNotBlank() || t.details.isNotBlank()) {
                                        Text(
                                            listOfNotNull(
                                                t.title.takeIf { it.isNotBlank() }?.let { "Title: $it" },
                                                t.details.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val chosenTracks = tracks.filter { selectedExtractUids.contains(it.uid) }
                            if (chosenTracks.isEmpty()) return@Button
                            onBusyChange(true)

                            if (chosenTracks.size > 1 && multiExtractBundleMode == "Combined MKV") {
                                val src = inputFiles.firstOrNull()?.cacheFile ?: run {
                                    onBusyChange(false)
                                    onStatusChange("Combined MKV failed: no input file loaded.")
                                    onRecordLog("Combined MKV Extract", false, "No input file loaded.")
                                    return@Button
                                }
                                val outName = "extracted_${chosenTracks.size}_tracks.mkv"
                                val outFile = File(context.cacheDir, "comb_${System.currentTimeMillis()}_$outName")
                                onStatusChange("Combining ${chosenTracks.size} tracks into MKV...")

                                val hasSelectedVideo = chosenTracks.any {
                                    it.type.equals("video", true) && !it.details.contains("attached pic", true)
                                }
                                val hasSelectedAudio = chosenTracks.any { it.type.equals("audio", true) }
                                val hasSelectedSub = chosenTracks.any { it.type.equals("subtitle", true) }

                                val args = buildList {
                                    addAll(listOf("-i", src.absolutePath))
                                    chosenTracks.forEach { trk ->
                                        addAll(listOf("-map", "0:${trk.streamIndex}"))
                                    }
                                    if (!hasSelectedVideo) add("-vn")
                                    if (!hasSelectedAudio) add("-an")
                                    if (!hasSelectedSub) add("-sn")

                                    var vIdx = 0
                                    var aIdx = 0
                                    var sIdx = 0
                                    chosenTracks.forEach { trk ->
                                        when (trk.type.lowercase(Locale.US)) {
                                            "video" -> {
                                                if (!trk.details.contains("attached pic", true)) {
                                                    val c = if (extractCodecMode == "copy") "copy" else bestVideoEncoder("mkv")
                                                    if (!c.equals("copy", true)) {
                                                        fpsFilterForTrack(trk)?.let { vf ->
                                                            addAll(listOf("-vf:v:$vIdx", vf))
                                                        } ?: fpsOutputRateForTrack(trk)?.let { rate ->
                                                            addAll(listOf("-r:v:$vIdx", rate))
                                                        }
                                                    }
                                                    addAll(listOf("-c:v:$vIdx", c))
                                                    if (!c.equals("copy", true)) {
                                                        addAll(videoEncodeOptionsFor(c, "v:$vIdx"))
                                                    }
                                                    vIdx++
                                                }
                                            }
                                            "audio" -> {
                                                val c = when (extractCodecMode) {
                                                    "aac", "m4a" -> "aac"
                                                    "eac3" -> "eac3"
                                                    "flac" -> "flac"
                                                    "opus" -> "libopus"
                                                    "mp3" -> "libmp3lame"
                                                    else -> "copy"
                                                }
                                                addAll(listOf("-c:a:$aIdx", c))
                                                aIdx++
                                            }
                                            "subtitle" -> {
                                                val c = when {
                                                    extractCodecMode == "ass" || trk.codec.contains("ass", true) || trk.codec.contains("ssa", true) -> "ass"
                                                    extractCodecMode == "srt" || trk.codec.contains("mov_text", true) -> "srt"
                                                    extractCodecMode == "vtt" -> "webvtt"
                                                    else -> "ass"
                                                }
                                                addAll(listOf("-c:s:$sIdx", c))
                                                sIdx++
                                            }
                                        }
                                    }
                                    addAll(listOf("-f", "matroska", "-y", outFile.absolutePath))
                                }

                                runFfmpegSafe(args) { _, log ->
                                    onBusyChange(false)
                                    val fileValid = outFile.exists() && outFile.length() > 0L
                                    onRecordLog("Combined MKV Extract ($outName)", fileValid, "CMD: ffmpeg ${args.joinToString(" ")}\n\n$log")
                                    if (fileValid) {
                                        onStatusChange("Combined MKV ready to save.")
                                        enqueueExport(outFile, outName)
                                    } else {
                                        outFile.delete()
                                        onStatusChange("Combined MKV failed: ${log.takeLast(120)}")
                                    }
                                }
                                return@Button
                            }

                            onStatusChange("Extracting ${chosenTracks.size} individual track(s)...")

                            fun runAttemptsForTrack(
                                trk: MediaTrack,
                                srcPath: String,
                                attempts: List<ExtractAttempt>,
                                attemptIdx: Int,
                                cleanBase: String,
                                failedLogs: MutableList<String>,
                                onTrackResult: (Boolean, String, File?, String) -> Unit
                            ) {
                                if (attemptIdx >= attempts.size) {
                                    val summary = if (failedLogs.isEmpty()) {
                                        "All extraction attempts failed"
                                    } else {
                                        failedLogs.joinToString("\n---\n")
                                    }
                                    onRecordLog(
                                        "Extract Track S:${trk.streamIndex} (${trk.type}/${trk.codec})",
                                        false,
                                        "Track: id=${trk.trackId}, streamIndex=${trk.streamIndex}, type=${trk.type}, codec=${trk.codec}, src=$srcPath\n$summary"
                                    )
                                    onTrackResult(false, summary, null, "")
                                    return
                                }
                                val current = attempts[attemptIdx]
                                val candidateFile = current.outputFile
                                runFfmpegSafe(current.args) { _, log ->
                                    val fileValid = candidateFile.exists() && candidateFile.length() > 0L
                                    if (fileValid) {
                                        onRecordLog(
                                            "Extract Track S:${trk.streamIndex} (${trk.type}/${trk.codec} -> .${current.extension})",
                                            true,
                                            "Track: id=${trk.trackId}, streamIndex=${trk.streamIndex}, type=${trk.type}, codec=${trk.codec}, src=$srcPath\nCMD: ffmpeg ${current.args.joinToString(" ")}\n\n$log"
                                        )
                                        onTrackResult(true, log, candidateFile, "${cleanBase}_s${trk.streamIndex}.${current.extension}")
                                    } else {
                                        candidateFile.delete()
                                        failedLogs.add("Attempt .${current.extension} CMD: ffmpeg ${current.args.joinToString(" ")}\n$log")
                                        runAttemptsForTrack(trk, srcPath, attempts, attemptIdx + 1, cleanBase, failedLogs, onTrackResult)
                                    }
                                }
                            }

                            fun extractNext(idx: Int, successCount: Int, lastError: String) {
                                if (idx >= chosenTracks.size) {
                                    onBusyChange(false)
                                    if (successCount > 0) {
                                        onStatusChange("Extracted $successCount/${chosenTracks.size} track(s).")
                                    } else {
                                        onStatusChange("Extract failed: ${lastError.takeLast(120)}")
                                    }
                                    return
                                }

                                val trk = chosenTracks[idx]
                                val src = inputFiles.firstOrNull { it.index == trk.fileIndex }?.cacheFile
                                    ?: inputFiles.firstOrNull()?.cacheFile
                                if (src == null) {
                                    onRecordLog("Extract Track S:${trk.streamIndex}", false, "Missing source file for fileIndex=${trk.fileIndex}")
                                    extractNext(idx + 1, successCount, "Missing source file")
                                    return
                                }

                                val cleanBase = trk.title.ifBlank { "track_${trk.trackId}" }
                                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                val baseTemp = File(context.cacheDir, "ext_tmp_${System.currentTimeMillis()}_$cleanBase")
                                val attempts = buildExtractAttempts(src, trk, extractCodecMode, baseTemp)

                                runAttemptsForTrack(trk, src.absolutePath, attempts, 0, cleanBase, mutableListOf()) { ok, log, savedFile, outName ->
                                    if (ok && savedFile != null) {
                                        enqueueExport(savedFile, outName)
                                        extractNext(idx + 1, successCount + 1, lastError)
                                    } else {
                                        extractNext(idx + 1, successCount, log)
                                    }
                                }
                            }

                            extractNext(0, 0, "")
                        },
                        enabled = selectedExtractUids.isNotEmpty() && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallSplit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                selectedExtractUids.size <= 1 -> "Extract Track"
                                multiExtractBundleMode == "Combined MKV" -> "Extract ${selectedExtractUids.size} Tracks as MKV"
                                else -> "Extract ${selectedExtractUids.size} Individual Files"
                            }
                        )
                    }
                }
            }
        }

        item(key = "tools_merge_append") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(if (isCompactPhone()) 8.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MergeType,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Merge / Append Files",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        "Appends all loaded source files (${inputFiles.size}) in order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("mkv", "mp4").forEach { ext ->
                            FilterChip(
                                selected = mergeOutputExt.equals(ext, ignoreCase = true),
                                onClick = { mergeOutputExt = ext },
                                label = { Text(".$ext") }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (inputFiles.size < 2) return@Button
                            val cleanExt = mergeOutputExt.lowercase().ifBlank { "mkv" }
                            val out = File(context.cacheDir, "merged_${System.currentTimeMillis()}.$cleanExt")
                            onBusyChange(true)
                            onStatusChange("Appending ${inputFiles.size} files...")
                            appendMediaFiles(context, inputFiles, out) { _, log ->
                                onBusyChange(false)
                                val fileValid = out.exists() && out.length() > 0L
                                onRecordLog("Append Media (.$cleanExt)", fileValid, log)
                                if (fileValid) {
                                    onStatusChange("Merged file ready to save.")
                                    enqueueExport(out, "merged_output.$cleanExt")
                                } else {
                                    out.delete()
                                    onStatusChange("Merge failed: ${log.takeLast(100)}")
                                }
                            }
                        },
                        enabled = inputFiles.size >= 2 && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Append All Loaded Files")
                    }
                }
            }
        }
    }
}
