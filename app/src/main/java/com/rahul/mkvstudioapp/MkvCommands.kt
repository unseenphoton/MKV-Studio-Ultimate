package com.rahul.mkvstudioapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Base64
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

private val mainHandler = Handler(Looper.getMainLooper())

private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        block()
    } else {
        mainHandler.post(block)
    }
}

fun formatPercentTwoDecimals(value: Double): String {
    val clamped = value.coerceIn(0.0, 100.0)
    return String.format(Locale.US, "%.2f %%", clamped)
}

fun timestampToMillis(ts: String): Long {
    val p = ts.trim().split(":")
    return try {
        when (p.size) {
            3 -> (p[0].toLong() * 3600 + p[1].toLong() * 60) * 1000 + (p[2].toDouble() * 1000).toLong()
            2 -> p[0].toLong() * 60 * 1000 + (p[1].toDouble() * 1000).toLong()
            else -> (ts.toDouble() * 1000).toLong()
        }
    } catch (_: Exception) {
        0L
    }
}

private fun streamTypeSpecifier(type: String): String = when (type.lowercase(Locale.US)) {
    "video" -> "v"
    "audio" -> "a"
    "subtitle" -> "s"
    else -> "s"
}

private fun containerMuxerFlag(outFile: File): List<String> {
    val ext = outFile.extension.lowercase(Locale.US)
    return when (ext) {
        "mkv", "mka", "mks" -> listOf("-f", "matroska")
        "mp4", "m4a" -> listOf("-f", "mp4")
        "webm" -> listOf("-f", "webm")
        "mov" -> listOf("-f", "mov")
        "ts" -> listOf("-f", "mpegts")
        "ogg", "opus" -> listOf("-f", "ogg")
        "flac" -> listOf("-f", "flac")
        else -> emptyList()
    }
}

fun normalizeCoverImageForAnyTarget(
    context: Context,
    att: AttachmentItem,
    markAsCover: Boolean = true
): AttachmentItem {
    val bmp = BitmapFactory.decodeFile(att.file.absolutePath)
        ?: return att.copy(isCoverArt = markAsCover || att.isCoverArt)
    val usePng = att.mimeType.contains("png", true) || att.name.endsWith(".png", true)
    val outFile = File(
        context.cacheDir,
        if (usePng) "cover_${System.currentTimeMillis()}.png" else "cover_${System.currentTimeMillis()}.jpg"
    )
    return try {
        FileOutputStream(outFile).use { fos ->
            if (usePng) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            } else {
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
        }
        val baseName = att.name.substringBeforeLast(".").ifBlank { "cover" }
        val finalName = if (usePng) "$baseName.png" else "$baseName.jpg"
        AttachmentItem(
            name = finalName,
            file = outFile,
            mimeType = if (usePng) "image/png" else "image/jpeg",
            isCoverArt = markAsCover || att.isCoverArt
        )
    } catch (_: Exception) {
        att.copy(isCoverArt = markAsCover || att.isCoverArt)
    }
}

fun isImageAttachment(att: AttachmentItem): Boolean {
    if (att.mimeType.startsWith("image/", ignoreCase = true)) return true
    val lower = att.name.lowercase(Locale.US)
    return listOf(".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".heic", ".heif").any { lower.endsWith(it) }
}

private fun buildOggPictureBlockBase64(att: AttachmentItem): String? {
    if (!att.file.exists()) return null
    val bytes = try {
        att.file.readBytes()
    } catch (_: Exception) {
        return null
    }
    if (bytes.isEmpty()) return null

    val mime = if (att.mimeType.startsWith("image/", ignoreCase = true)) {
        att.mimeType.lowercase(Locale.US)
    } else if (att.name.endsWith(".png", true)) {
        "image/png"
    } else {
        "image/jpeg"
    }
    val mimeBytes = mime.toByteArray(Charsets.UTF_8)
    val descBytes = att.name.toByteArray(Charsets.UTF_8)

    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(att.file.absolutePath, opts)
    val width = if (opts.outWidth > 0) opts.outWidth else 0
    val height = if (opts.outHeight > 0) opts.outHeight else 0

    val out = ByteArrayOutputStream(32 + mimeBytes.size + descBytes.size + bytes.size)
    out.write(ByteBuffer.allocate(4).putInt(3).array())
    out.write(ByteBuffer.allocate(4).putInt(mimeBytes.size).array())
    out.write(mimeBytes)
    out.write(ByteBuffer.allocate(4).putInt(descBytes.size).array())
    out.write(descBytes)
    out.write(ByteBuffer.allocate(4).putInt(width).array())
    out.write(ByteBuffer.allocate(4).putInt(height).array())
    out.write(ByteBuffer.allocate(4).putInt(24).array())
    out.write(ByteBuffer.allocate(4).putInt(0).array())
    out.write(ByteBuffer.allocate(4).putInt(bytes.size).array())
    out.write(bytes)

    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

private fun buildVideoFilterChain(track: MediaTrack): String? {
    val filters = mutableListOf<String>()
    when (track.mirrorMode) {
        "Horizontal" -> filters.add("hflip")
        "Vertical" -> filters.add("vflip")
        "Both" -> {
            filters.add("hflip")
            filters.add("vflip")
        }
    }
    if (track.cropEnabled) {
        val w = track.cropW.trim()
        val h = track.cropH.trim()
        val x = track.cropX.trim().ifBlank { "0" }
        val y = track.cropY.trim().ifBlank { "0" }
        if (w.isNotBlank() && h.isNotBlank()) {
            filters.add("crop=$w:$h:$x:$y")
        }
    }
    return if (filters.isEmpty()) null else filters.joinToString(",")
}

private fun buildPitchFilterChain(semitonesStr: String, sampleRate: Int = 44100): String? {
    val semi = semitonesStr.trim().toDoubleOrNull() ?: 0.0
    if (abs(semi) < 0.0001) return null
    val ratio = 2.0.pow(semi / 12.0)
    val newRate = (sampleRate * ratio).toInt().coerceAtLeast(8000)
    val tempoNeeded = 1.0 / ratio
    val tempoParts = mutableListOf<String>()
    var rem = tempoNeeded
    while (rem < 0.5) {
        tempoParts.add("atempo=0.5")
        rem /= 0.5
    }
    while (rem > 2.0) {
        tempoParts.add("atempo=2.0")
        rem /= 2.0
    }
    tempoParts.add(String.format(Locale.US, "atempo=%.5f", rem))
    return "asetrate=$newRate,aresample=$sampleRate,${tempoParts.joinToString(",")}"
}

fun buildMuxCommandList(
    files: List<InputMediaFile>,
    tracks: List<MediaTrack>,
    attachments: List<AttachmentItem>,
    meta: MetadataFields,
    moreInfo: List<MoreInfoItem>,
    wipeOld: Boolean,
    keepChapters: Boolean,
    stripAttach: Boolean,
    aspect: String,
    width: String,
    height: String,
    rotation: String,
    stereo: String,
    outFile: File
): List<String> {
    val cmd = mutableListOf<String>()
    val outExt = outFile.extension.lowercase(Locale.US)
    val isMatroskaOut = outExt in listOf("mkv", "mka", "mks")
    val selectedTracks = tracks.filter { t ->
        if (!t.isSelected) return@filter false
        if (isMatroskaOut && t.type.equals("data", ignoreCase = true)) return@filter false
        if (isMatroskaOut && t.codec.equals("bin_data", ignoreCase = true)) return@filter false
        if (isMatroskaOut && t.details.contains("attached pic", ignoreCase = true)) return@filter false
        true
    }
    val supportsAttachedPic = outExt in listOf("mp4", "m4a", "mov")
    val supportsMatroskaAttachments = outExt in listOf("mkv", "mka")
    val supportsOggCoverTag = outExt in listOf("ogg", "opus")
    val coverImageAttachments = if (supportsAttachedPic) {
        attachments.filter { isImageAttachment(it) }
    } else {
        emptyList()
    }

    val fileDelaySec = mutableMapOf<Int, Double>()
    selectedTracks.forEach { t ->
        val dMs = t.delayMs.trim().toDoubleOrNull() ?: 0.0
        if (dMs != 0.0) {
            val sec = dMs / 1000.0
            val existing = fileDelaySec[t.fileIndex]
            if (existing == null || abs(sec) > abs(existing)) {
                fileDelaySec[t.fileIndex] = sec
            }
        }
    }

    val primaryInputIdx = files.firstOrNull()?.index ?: 0

    files.forEach { f ->
        fileDelaySec[f.index]?.let { offsetSec ->
            cmd.addAll(listOf("-itsoffset", String.format(Locale.US, "%.3f", offsetSec)))
        }
        cmd.addAll(listOf("-i", f.cacheFile.absolutePath))
    }

    val nextInputStartIdx = (files.maxOfOrNull { it.index } ?: -1) + 1
    val coverInputMap = mutableMapOf<Int, Int>()
    coverImageAttachments.forEachIndexed { cIdx, att ->
        val inputIdx = nextInputStartIdx + cIdx
        coverInputMap[cIdx] = inputIdx
        cmd.addAll(listOf("-i", att.file.absolutePath))
    }

    cmd.addAll(
        if (wipeOld) {
            listOf("-map_metadata", "-1", "-map_metadata:s", "-1")
        } else {
            listOf("-map_metadata", "$primaryInputIdx")
        }
    )
    cmd.addAll(listOf("-map_chapters", if (keepChapters) "$primaryInputIdx" else "-1"))

    val typeCounters = mutableMapOf("v" to 0, "a" to 0, "s" to 0)
    val codecOverrides = mutableListOf<String>()
    val dispositionArgs = mutableListOf<String>()
    val metadataArgs = mutableListOf<String>()
    val filterArgs = mutableListOf<String>()

    selectedTracks.forEach { t ->
        cmd.addAll(listOf("-map", "${t.fileIndex}:${t.streamIndex}"))

        val spec = streamTypeSpecifier(t.type)
        val outTypeIdx = typeCounters[spec] ?: 0
        typeCounters[spec] = outTypeIdx + 1
        val streamSelector = "$spec:$outTypeIdx"

        var chosenCodec = t.targetCodec.trim().ifBlank { "copy" }

        if (isMatroskaOut && spec == "s" && t.codec.equals("mov_text", ignoreCase = true) && chosenCodec.equals("copy", true)) {
            chosenCodec = "ass"
        }

        if (spec == "v") {
            val vf = buildVideoFilterChain(t)
            if (vf != null) {
                filterArgs.addAll(listOf("-vf:$streamSelector", vf))
                if (chosenCodec.equals("copy", true)) chosenCodec = "libx264"
            }
        } else if (spec == "a") {
            val af = buildPitchFilterChain(t.pitchSemitones)
            if (af != null) {
                filterArgs.addAll(listOf("-af:$streamSelector", af))
                if (chosenCodec.equals("copy", true)) {
                    chosenCodec = if (outExt in listOf("ogg", "opus", "webm")) "libopus" else "aac"
                }
            }
        }

        codecOverrides.addAll(listOf("-c:$streamSelector", chosenCodec))

        if (t.trackId.isNotBlank()) {
            metadataArgs.addAll(listOf("-metadata:s:$streamSelector", "track_id=${t.trackId.trim()}"))
        }
        if (t.language.isNotBlank()) {
            metadataArgs.addAll(listOf("-metadata:s:$streamSelector", "language=${t.language.trim()}"))
        }
        if (t.title.isNotBlank()) {
            metadataArgs.addAll(listOf("-metadata:s:$streamSelector", "title=${t.title.trim()}"))
        }
        if (t.handlerName.isNotBlank()) {
            metadataArgs.addAll(listOf("-metadata:s:$streamSelector", "handler_name=${t.handlerName.trim()}"))
        }

        val flags = buildList {
            if (t.isDefault) add("default")
            if (t.isForced) add("forced")
            if (t.isHearingImpaired) add("hearing_impaired")
            if (t.isVisualImpaired) add("visual_impaired")
            if (t.isCommentary) add("comment")
            if (t.isOriginal) add("original")
            if (t.isDescriptions) add("descriptions")
        }
        dispositionArgs.addAll(
            listOf("-disposition:$streamSelector", if (flags.isEmpty()) "0" else flags.joinToString("+"))
        )
    }

    coverImageAttachments.forEachIndexed { cIdx, att ->
        val inputIdx = coverInputMap[cIdx] ?: return@forEachIndexed
        val outTypeIdx = typeCounters["v"] ?: 0
        typeCounters["v"] = outTypeIdx + 1
        val streamSelector = "v:$outTypeIdx"
        val picCodec = if (att.mimeType.contains("png", true) || att.name.endsWith(".png", true)) "png" else "mjpeg"
        cmd.addAll(listOf("-map", "$inputIdx:v:0"))
        codecOverrides.addAll(listOf("-c:$streamSelector", picCodec))
        dispositionArgs.addAll(listOf("-disposition:$streamSelector", "attached_pic"))
    }

    if (supportsOggCoverTag) {
        attachments.firstOrNull { isImageAttachment(it) }?.let { coverAtt ->
            buildOggPictureBlockBase64(coverAtt)?.let { b64 ->
                metadataArgs.addAll(listOf("-metadata", "METADATA_BLOCK_PICTURE=$b64"))
            }
        }
    }

    if (!stripAttach && files.isNotEmpty() && supportsMatroskaAttachments) {
        cmd.addAll(listOf("-map", "$primaryInputIdx:t?"))
    }
    if (supportsMatroskaAttachments) {
        attachments.forEachIndexed { idx, att ->
            cmd.addAll(
                listOf(
                    "-attach", att.file.absolutePath,
                    "-metadata:s:t:$idx", "mimetype=${att.mimeType}",
                    "-metadata:s:t:$idx", "filename=${att.name}"
                )
            )
        }
    }

    if (rotation != "Keep") cmd.addAll(listOf("-display_rotation:v:0", rotation))
    if (stereo != "Keep") cmd.addAll(listOf("-metadata:s:v:0", "stereo_mode=$stereo"))
    if (aspect != "Keep") cmd.addAll(listOf("-metadata:s:v:0", "display_aspect_ratio=$aspect"))
    if (width.isNotBlank() && height.isNotBlank()) {
        cmd.addAll(listOf("-metadata:s:v:0", "display_size=${width.trim()}x${height.trim()}"))
    }

    listOf(
        "title" to meta.title, "artist" to meta.artist, "album" to meta.album, "album_artist" to meta.albumArtist,
        "director" to meta.director, "producer" to meta.producer, "composer" to meta.composer, "writer" to meta.writer,
        "actor" to meta.actor, "copyright" to meta.copyright, "license" to meta.license, "encoder" to meta.encoder,
        "muxing_app" to meta.muxingApp, "publisher" to meta.publisher, "isrc" to meta.isrc, "show" to meta.show,
        "season_number" to meta.seasonNumber, "episode_id" to meta.episodeId, "track" to meta.trackNumber,
        "disc" to meta.discNumber, "genre" to meta.genre, "date" to meta.date, "description" to meta.description, "comment" to meta.comment
    ).forEach { (k, v) -> if (v.isNotBlank()) metadataArgs.addAll(listOf("-metadata", "$k=${v.trim()}")) }

    moreInfo.forEach { item ->
        if (item.key.isNotBlank() && item.value.isNotBlank()) {
            val target = item.target.trim()
            val option = if (target.isEmpty() || target.equals("global", ignoreCase = true)) {
                "-metadata"
            } else {
                "-metadata:$target"
            }
            metadataArgs.addAll(listOf(option, "${item.key.trim()}=${item.value.trim()}"))
        }
    }

    cmd.addAll(filterArgs)
    cmd.addAll(codecOverrides)
    cmd.addAll(metadataArgs)
    cmd.addAll(dispositionArgs)
    cmd.addAll(containerMuxerFlag(outFile))
    cmd.addAll(listOf("-y", outFile.absolutePath))
    return cmd
}

fun executeFfmpegArgs(args: List<String>, onDone: (Boolean, String) -> Unit) {
    FFmpegKit.executeWithArgumentsAsync(args.toTypedArray()) { s ->
        val ok = ReturnCode.isSuccess(s.returnCode)
        val combined = buildString {
            s.output?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
            s.failStackTrace?.takeIf { it.isNotBlank() }?.let { appendLine("STACK: $it") }
            if (isEmpty()) append("ReturnCode=${s.returnCode?.value ?: -1}")
        }.trim()
        runOnMain { onDone(ok, combined) }
    }
}

fun executeFfmpegArgsWithProgress(
    args: List<String>,
    totalDurationMs: Long,
    onProgress: (Float, String) -> Unit,
    onDone: (Boolean, String) -> Unit
) {
    runOnMain { onProgress(0f, formatPercentTwoDecimals(0.0)) }
    FFmpegKit.executeWithArgumentsAsync(
        args.toTypedArray(),
        { s ->
            val ok = ReturnCode.isSuccess(s.returnCode)
            val combined = buildString {
                s.output?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
                s.failStackTrace?.takeIf { it.isNotBlank() }?.let { appendLine("STACK: $it") }
                if (isEmpty()) append("ReturnCode=${s.returnCode?.value ?: -1}")
            }.trim()
            runOnMain {
                if (ok) {
                    onProgress(1f, formatPercentTwoDecimals(100.0))
                }
                onDone(ok, combined)
            }
        },
        {},
        { stats ->
            if (totalDurationMs > 0L && stats.time > 0.0) {
                val pct = ((stats.time / totalDurationMs.toDouble()) * 100.0).coerceIn(0.0, 100.0)
                val frac = (pct / 100.0).toFloat()
                val pctText = formatPercentTwoDecimals(pct)
                runOnMain { onProgress(frac, pctText) }
            }
        }
    )
}

fun injectChaptersCommand(
    context: Context,
    src: File,
    chapters: List<ChapterItem>,
    out: File,
    onDone: (Boolean, String) -> Unit
) {
    val sb = StringBuilder(";FFMETADATA1\n")
    chapters.forEach {
        sb.append("[CHAPTER]\nTIMEBASE=1/1000\nSTART=${timestampToMillis(it.startTime)}\nEND=${timestampToMillis(it.endTime)}\ntitle=${it.title}\n")
    }
    val metaFile = File(context.cacheDir, "meta_${System.currentTimeMillis()}.txt").apply { writeText(sb.toString()) }
    executeFfmpegArgs(
        listOf(
            "-i", src.absolutePath,
            "-i", metaFile.absolutePath,
            "-map", "0",
            "-map_metadata", "0",
            "-map_chapters", "1",
            "-c", "copy",
            "-y", out.absolutePath
        )
    ) { ok, log ->
        metaFile.delete()
        onDone(ok, log)
    }
}

fun appendMediaFiles(
    context: Context,
    files: List<InputMediaFile>,
    out: File,
    onDone: (Boolean, String) -> Unit
) {
    val sb = StringBuilder()
    files.forEach { sb.append("file '${it.cacheFile.absolutePath.replace("'", "'\\''")}'\n") }
    val listFile = File(context.cacheDir, "concat_${System.currentTimeMillis()}.txt").apply { writeText(sb.toString()) }
    executeFfmpegArgs(
        listOf(
            "-f", "concat",
            "-safe", "0",
            "-i", listFile.absolutePath,
            "-map", "0",
            "-c", "copy",
            "-y", out.absolutePath
        )
    ) { ok, log ->
        listFile.delete()
        onDone(ok, log)
    }
}