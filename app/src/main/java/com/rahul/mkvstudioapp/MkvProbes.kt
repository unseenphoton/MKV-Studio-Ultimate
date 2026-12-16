package com.rahul.mkvstudioapp

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.arthenica.ffmpegkit.FFprobeKit
import org.json.JSONObject
import java.io.File
import java.util.Locale

fun cleanOldCache(context: Context) {
    val prefixes = listOf("in_", "out_", "meta_", "att_", "bout_", "chap_", "split_", "appended_", "ext_")
    try {
        context.cacheDir.listFiles()?.forEach {
            if (it.isFile && prefixes.any { p -> it.name.startsWith(p) }) it.delete()
        }
    } catch (_: Exception) {}
}

fun ensureMkvExtension(name: String): String {
    val trimmed = name.trim().ifEmpty { "output_muxed.mkv" }
    val validExts = listOf(".mkv", ".mp4", ".webm", ".mov", ".ts", ".mka", ".m4a", ".ogg", ".opus")
    return if (validExts.any { trimmed.endsWith(it, true) }) trimmed else "$trimmed.mkv"
}

fun copyUriToCache(context: Context, uri: Uri, prefix: String = "in"): File? {
    // Unique suffix so rapid multi-select never collides in the same ms.
    // Separator is '-' (never '_') so display-name parsing stays exact:
    // name = "<prefix>_<uniq>-<original>" -> original after first '-'.
    val uniq = "${System.currentTimeMillis()}-${kotlin.random.Random.nextInt(100000)}"
    var displayName = "${prefix}_$uniq.mkv"
    context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (c.moveToFirst() && idx >= 0) {
            c.getString(idx)?.takeIf { it.isNotBlank() }?.let { raw ->
                val clean = raw.replace('/', '_').replace('\\', '_')
                displayName = "${prefix}_$uniq-$clean"
            }
        }
    }
    val dest = File(context.cacheDir, displayName)
    return try {
        context.contentResolver.openInputStream(uri)?.use { i ->
            dest.outputStream().use { o -> i.copyTo(o) }
        } ?: return null
        dest
    } catch (_: Exception) {
        dest.delete()
        null
    }
}

/** Extracts the original file name from a copyUriToCache cache name. */
fun cachedDisplayName(cacheFile: File): String {
    val n = cacheFile.name
    val dash = n.indexOf('-')
    return if (dash >= 0 && dash + 1 < n.length) n.substring(dash + 1) else n
}

fun copyFileToUri(context: Context, source: File, destUri: Uri): Boolean =
    try {
        context.contentResolver.openOutputStream(destUri)?.use { o -> source.inputStream().copyTo(o) }
        true
    } catch (_: Exception) {
        false
    }

fun detectMimeType(fileName: String): String = when {
    fileName.endsWith(".ttf", true) -> "application/x-truetype-font"
    fileName.endsWith(".otf", true) -> "application/vnd.ms-opentype"
    fileName.endsWith(".woff", true) -> "font/woff"
    fileName.endsWith(".woff2", true) -> "font/woff2"
    fileName.endsWith(".jpg", true) || fileName.endsWith(".jpeg", true) -> "image/jpeg"
    fileName.endsWith(".png", true) -> "image/png"
    fileName.endsWith(".webp", true) -> "image/webp"
    fileName.endsWith(".srt", true) -> "application/x-subrip"
    fileName.endsWith(".ass", true) || fileName.endsWith(".ssa", true) -> "text/x-ass"
    fileName.endsWith(".vtt", true) -> "text/vtt"
    fileName.endsWith(".ttml", true) || fileName.endsWith(".dfxp", true) -> "application/ttml+xml"
    fileName.endsWith(".mp3", true) -> "audio/mpeg"
    fileName.endsWith(".aac", true) -> "audio/aac"
    fileName.endsWith(".flac", true) -> "audio/flac"
    fileName.endsWith(".ogg", true) -> "audio/ogg"
    fileName.endsWith(".opus", true) -> "audio/opus"
    fileName.endsWith(".wav", true) -> "audio/wav"
    fileName.endsWith(".m4a", true) -> "audio/mp4"
    else -> "application/octet-stream"
}

val SubtitleExtensions = listOf(".srt", ".ass", ".ssa", ".vtt", ".ttml", ".dfxp", ".sup", ".smi", ".sbv")

fun isSubtitleFileName(name: String): Boolean =
    SubtitleExtensions.any { name.endsWith(it, ignoreCase = true) }

fun isStandaloneAudioFileName(name: String): Boolean = listOf(
    ".mp3", ".aac", ".flac", ".ogg", ".opus", ".wav", ".m4a", ".mka", ".aiff", ".aif"
).any { name.endsWith(it, ignoreCase = true) }

/** ffmpeg subtitle codec name for a standalone subtitle file. */
enum class ImportKind { MEDIA, SUBTITLE_ONLY, AUDIO_ONLY, DATA_ONLY }

fun classifyImport(probed: List<MediaTrack>, fileName: String): ImportKind {
    val hasVideo = probed.any { it.type.equals("video", true) }
    val hasAudio = probed.any { it.type.equals("audio", true) }
    val hasSub = probed.any { it.type.equals("subtitle", true) }
    return when {
        hasVideo || (hasAudio && hasSub) || (hasAudio && !isSubtitleFileName(fileName)) -> {
            if (hasVideo || hasAudio) ImportKind.MEDIA else ImportKind.DATA_ONLY
        }
        hasSub -> ImportKind.SUBTITLE_ONLY
        hasAudio -> ImportKind.AUDIO_ONLY
        isSubtitleFileName(fileName) -> ImportKind.SUBTITLE_ONLY
        isStandaloneAudioFileName(fileName) -> ImportKind.AUDIO_ONLY
        else -> ImportKind.DATA_ONLY
    }
}

fun subtitleCodecForFile(name: String): String = when {
    name.endsWith(".srt", true) -> "subrip"
    name.endsWith(".ass", true) -> "ass"
    name.endsWith(".ssa", true) -> "ssa"
    name.endsWith(".vtt", true) -> "webvtt"
    name.endsWith(".sup", true) -> "hdmv_pgs_subtitle"
    else -> "subrip"
}

/**
 * Normalises a standalone text subtitle (.srt/.ass/.vtt) so ffmpeg's
 * strict demuxers accept it: strips BOM, transcodes UTF-16/win-1252
 * to UTF-8, CRLF->LF, and for SRT renumbers cues + drops junk blocks.
 * Returns a cleaned copy (original left in place), or null on failure.
 * This fixes "Invalid data found when processing input" on
 * auto-generated/BOM'd SRTs that kill the whole mux.
 */
fun normalizeSubtitleFile(src: File): File? {
    if (!src.exists()) return null
    val ext = src.name.substringAfterLast(".", "").lowercase(Locale.US)
    if (ext !in listOf("srt", "ass", "ssa", "vtt")) return src
    return try {
        val bytes = src.readBytes()
        val text = decodeSubtitleBytes(bytes) ?: return src
        val cleaned = cleanSubtitleText(text, ext)
        // Keep SRT as SRT (user preference): strict repair only --
        // BOM/encoding/timestamp/cue cleanup, same .srt container so
        // the exported MKV carries a native subrip track.
        val out = File(src.parentFile, src.nameWithoutExtension + ".clean." + ext)
        out.writeText(cleaned, Charsets.UTF_8)
        if (out.length() > 0L) out else src
    } catch (_: Exception) {
        src
    }
}

private fun decodeSubtitleBytes(bytes: ByteArray): String? {
    if (bytes.isEmpty()) return ""
    // UTF-16 LE BOM FF FE / BE FE FF
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
        return String(bytes, Charsets.UTF_16LE).trimStart('\uFEFF')
    }
    if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
        return String(bytes, Charsets.UTF_16BE).trimStart('\uFEFF')
    }
    // UTF-8 BOM EF BB BF
    val start = if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() &&
        bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()
    ) 3 else 0
    val utf8 = String(bytes, start, bytes.size - start, Charsets.UTF_8)
    val replacements = utf8.count { it == '\uFFFD' }
    if (replacements == 0) return utf8.trimStart('\uFEFF')
    // Fall back to windows-1252 (common for legacy SRTs).
    return try {
        String(bytes, start, bytes.size - start, java.nio.charset.Charset.forName("windows-1252"))
            .trimStart('\uFEFF')
    } catch (_: Exception) {
        utf8
    }
}

private fun cleanSubtitleText(raw: String, ext: String): String {
    val lf = raw.replace("\r\n", "\n").replace("\r", "\n").trimStart('\uFEFF')
    return when (ext) {
        "srt" -> {
            // Strict SRT repair (stays .srt): sequential cue numbers,
            // HH:MM:SS,mmm timings (comma), junk blocks dropped.
            // This is the exact shape ffmpeg's srt demuxer accepts.
            val blocks = lf.split(Regex("""\n\s*\n""")).map { it.trim() }
                .filter { it.isNotEmpty() }
            val cues = mutableListOf<String>()
            val tsRegex = Regex("""(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})|(\d{1,2}):(\d{2})[,.](\d{1,3})""")
            fun normTsComma(m: MatchResult): String {
                val g = m.groupValues
                return if (g[1].isNotEmpty()) {
                    g[1].padStart(2, '0') + ":" + g[2] + ":" + g[3] + "," + g[4].padEnd(3, '0')
                } else {
                    "00:" + g[5].padStart(2, '0') + ":" + g[6] + "," + g[7].padEnd(3, '0')
                }
            }
            for (block in blocks) {
                val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val arrowIdx = lines.indexOfFirst { it.contains("-->") }
                if (arrowIdx < 0) continue
                val timing = lines[arrowIdx]
                val matches = tsRegex.findAll(timing).toList()
                if (matches.size < 2) continue
                val normTiming = normTsComma(matches[0]) + " --> " + normTsComma(matches[1])
                val body = lines.drop(arrowIdx + 1)
                if (body.isEmpty()) continue
                cues.add((cues.size + 1).toString() + "\n" + normTiming + "\n" + body.joinToString("\n"))
            }
            if (cues.isEmpty()) "" else cues.joinToString("\n\n") + "\n"
        }
        "vtt" -> {
            val trimmed = lf.trim()
            if (trimmed.startsWith("WEBVTT", ignoreCase = true)) {
                trimmed + if (trimmed.endsWith("\n")) "" else "\n"
            } else {
                "WEBVTT\n\n$trimmed\n"
            }
        }
        else -> lf // ass/ssa: BOM/encoding clean is enough
    }
}

fun audioCodecForFile(name: String): String = when {
    name.endsWith(".mp3", true) -> "mp3"
    name.endsWith(".aac", true) -> "aac"
    name.endsWith(".flac", true) -> "flac"
    name.endsWith(".opus", true) -> "opus"
    name.endsWith(".ogg", true) -> "vorbis"
    name.endsWith(".wav", true) -> "pcm_s16le"
    name.endsWith(".m4a", true) -> "aac"
    name.endsWith(".mka", true) -> "unknown"
    else -> "unknown"
}

fun describeCodecSummary(codec: String, type: String): String = when (codec.lowercase(Locale.US)) {
    "h264" -> "H.264 / AVC (High compatibility video)"
    "hevc", "h265" -> "H.265 / HEVC (High efficiency video)"
    "av1" -> "AV1 (Modern royalty-free video)"
    "vp9" -> "VP9 (WebM / modern video)"
    "aac" -> "AAC (Advanced Audio Coding)"
    "opus" -> "Opus (Low-latency modern audio)"
    "ac3" -> "AC-3 / Dolby Digital surround audio"
    "eac3" -> "E-AC-3 / Dolby Digital Plus audio"
    "dts" -> "DTS surround audio"
    "flac" -> "FLAC (Lossless audio)"
    "mp3" -> "MP3 (MPEG audio layer III)"
    "vorbis" -> "Vorbis audio"
    "subrip" -> "SubRip (.srt) text subtitles"
    "ass", "ssa" -> "SubStation Alpha (.ass/.ssa) styled subtitles"
    "webvtt" -> "WebVTT (.vtt) text subtitles"
    "hdmv_pgs_subtitle" -> "PGS bitmap subtitles"
    else -> "${type.replaceFirstChar { it.uppercase() }} ($codec)"
}

fun formatSecondsToTimestamp(sec: Double): String =
    String.format(Locale.US, "%02d:%02d:%06.3f", (sec / 3600).toInt(), ((sec % 3600) / 60).toInt(), sec % 60.0)


private fun gcdLong(a: Long, b: Long): Long {
    var x = kotlin.math.abs(a)
    var y = kotlin.math.abs(b)
    while (y != 0L) {
        val tmp = x % y
        x = y
        y = tmp
    }
    return x
}

/**
 * Parses an ffprobe frame-rate string ("30000/1001", "25/1", "25", "0/0")
 * into a reduced rational (num to den). Returns null for junk / 0/0.
 */
fun parseFpsRationalOrNull(rateStr: String?): Pair<Long, Long>? {
    val raw = rateStr?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
    if (raw == "0/0" || raw == "0:1" || raw == "0") return null
    val parts = raw.split("/")
    val num: Long
    val den: Long
    if (parts.size == 2) {
        num = parts[0].trim().toLongOrNull() ?: return null
        den = parts[1].trim().toLongOrNull() ?: return null
    } else {
        val d = raw.toDoubleOrNull() ?: return null
        if (!d.isFinite()) return null
        num = kotlin.math.round(d * 1000.0).toLong()
        den = 1000L
    }
    if (num <= 0L || den <= 0L) return null
    val value = num.toDouble() / den.toDouble()
    if (value < 0.1 || value > 4000.0) return null
    val g = gcdLong(num, den)
    return (num / g) to (den / g)
}

fun fpsRationalToString(r: Pair<Long, Long>): String =
    if (r.second == 1L) r.first.toString() else "${r.first}/${r.second}"

/** Source fps: prefer avg_frame_rate (true rate), fall back to r_frame_rate. */
fun pickSourceFpsRational(avgFrameRate: String?, rFrameRate: String?): Pair<Long, Long>? =
    parseFpsRationalOrNull(avgFrameRate) ?: parseFpsRationalOrNull(rFrameRate)

fun formatFpsForDisplay(rateStr: String?): String {
    val r = parseFpsRationalOrNull(rateStr) ?: return ""
    val dec = String.format(Locale.US, "%.3f", r.first.toDouble() / r.second.toDouble())
    return if (r.second == 1L) "$dec fps" else "$dec fps (${r.first}/${r.second})"
}

/**
 * fps filter that pins the output to the ORIGINAL source rate.
 * This is the fix for "everything exports at 30 fps": without it, any
 * re-encode (crop / mirror / libx264 ...) goes through ffmpeg's default
 * filtergraph timebase and comes out as a flat 30 fps CFR stream.
 */
fun fpsFilterForTrack(track: MediaTrack): String? {
    val r = parseFpsRationalOrNull(track.sourceFrameRate) ?: return null
    return "fps=fps=${fpsRationalToString(r)}:round=near:eof_action=pass"
}

fun fpsOutputRateForTrack(track: MediaTrack): String? =
    parseFpsRationalOrNull(track.sourceFrameRate)?.let { fpsRationalToString(it) }

fun preserveOriginalFps(track: MediaTrack): Boolean =
    !track.details.contains("attached pic", ignoreCase = true) &&
        !track.frameRateMode.equals("Auto", ignoreCase = true)

fun probeDurationMs(file: File): Long {
    val out = FFprobeKit.execute("-v quiet -print_format json -show_format \"${file.absolutePath}\"").output ?: return 0L
    return try {
        val sec = JSONObject(out).optJSONObject("format")?.optString("duration", "0")?.toDoubleOrNull() ?: 0.0
        if (sec > 0.0) (sec * 1000.0).toLong() else 0L
    } catch (_: Exception) { 0L }
}

fun probeAllStreams(file: File, fileIndex: Int): List<MediaTrack> {
    val list = mutableListOf<MediaTrack>()
    val out = FFprobeKit.execute("-v quiet -print_format json -show_streams \"${file.absolutePath}\"").output ?: return list
    try {
        val streams = JSONObject(out).optJSONArray("streams") ?: return list
        for (i in 0 until streams.length()) {
            val s = streams.getJSONObject(i)
            val type = s.optString("codec_type", "unknown")
            if (type == "attachment") continue
            val tags = s.optJSONObject("tags")
            val disp = s.optJSONObject("disposition")
            val codecName = s.optString("codec_name", "unknown")
            // Remember the ORIGINAL frame rate so re-encodes can pin it
            // instead of silently falling back to ffmpeg's 30 fps default.
            val fpsRational = if (type.equals("video", ignoreCase = true)) {
                pickSourceFpsRational(
                    s.optString("avg_frame_rate", null),
                    s.optString("r_frame_rate", null)
                )
            } else {
                null
            }
            val details = listOfNotNull(
                if (s.optInt("width", 0) > 0) "${s.optInt("width")}x${s.optInt("height")}" else null,
                s.optString("pix_fmt", "").ifEmpty { null },
                if (s.optInt("sample_rate", 0) > 0) "${s.optInt("sample_rate")} Hz" else null,
                s.optString("channel_layout", "").ifEmpty { null },
                fpsRational?.let { formatFpsForDisplay(fpsRationalToString(it)) },
                describeCodecSummary(codecName, type)
            ).joinToString(" • ")
            list.add(
                MediaTrack(
                    fileIndex = fileIndex,
                    streamIndex = s.optInt("index", i),
                    type = type,
                    codec = codecName,
                    details = details,
                    title = tags?.optString("title", "") ?: "",
                    language = tags?.optString("language", "und") ?: "und",
                    handlerName = tags?.optString("handler_name", "") ?: "",
                    sourceFrameRate = fpsRational?.let { fpsRationalToString(it) } ?: "",
                    sourceWidth = s.optInt("width", 0),
                    sourceHeight = s.optInt("height", 0),
                    isDefault = (disp?.optInt("default", 0) ?: 0) == 1,
                    isForced = (disp?.optInt("forced", 0) ?: 0) == 1,
                    isHearingImpaired = (disp?.optInt("hearing_impaired", 0) ?: 0) == 1,
                    isVisualImpaired = (disp?.optInt("visual_impaired", 0) ?: 0) == 1,
                    isCommentary = (disp?.optInt("comment", 0) ?: 0) == 1,
                    isOriginal = (disp?.optInt("original", 0) ?: 0) == 1
                )
            )
        }
    } catch (_: Exception) {}
    return list
}

fun probeMetadataFields(file: File): Pair<MetadataFields, List<MoreInfoItem>> {
    val f = MetadataFields()
    val moreInfo = mutableListOf<MoreInfoItem>()
    val out = FFprobeKit.execute("-v quiet -print_format json -show_format -show_streams \"${file.absolutePath}\"").output ?: return Pair(f, moreInfo)
    try {
        val root = JSONObject(out)
        root.optJSONObject("format")?.optJSONObject("tags")?.let { fmt ->
            val iter = fmt.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                val v = fmt.optString(k, "")
                when (k.lowercase(Locale.US)) {
                    "title" -> f.title = v; "artist" -> f.artist = v; "album" -> f.album = v; "album_artist" -> f.albumArtist = v
                    "director" -> f.director = v; "producer" -> f.producer = v; "composer" -> f.composer = v; "writer" -> f.writer = v
                    "actor" -> f.actor = v; "copyright" -> f.copyright = v; "license" -> f.license = v; "encoder" -> f.encoder = v
                    "muxing_app" -> f.muxingApp = v; "publisher" -> f.publisher = v; "isrc" -> f.isrc = v; "show" -> f.show = v
                    "season_number" -> f.seasonNumber = v; "episode_id" -> f.episodeId = v; "track" -> f.trackNumber = v
                    "disc" -> f.discNumber = v; "genre" -> f.genre = v; "date" -> f.date = v; "description" -> f.description = v
                    "comment" -> f.comment = v; else -> moreInfo.add(MoreInfoItem("global", k, v))
                }
            }
        }
        val streams = root.optJSONArray("streams") ?: return Pair(f, moreInfo)
        for (i in 0 until streams.length()) {
            streams.getJSONObject(i).optJSONObject("tags")?.let { st ->
                val iter = st.keys()
                while (iter.hasNext()) {
                    val sk = iter.next()
                    if (sk.lowercase(Locale.US) !in listOf("title", "language", "handler_name", "encoder")) {
                        moreInfo.add(MoreInfoItem("s:$i", sk, st.optString(sk, "")))
                    }
                }
            }
        }
    } catch (_: Exception) {}
    return Pair(f, moreInfo)
}

fun probeChapters(file: File): List<ChapterItem> {
    val list = mutableListOf<ChapterItem>()
    val out = FFprobeKit.execute("-v quiet -print_format json -show_chapters \"${file.absolutePath}\"").output ?: return list
    try {
        val arr = JSONObject(out).optJSONArray("chapters") ?: return list
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            list.add(
                ChapterItem(
                    formatSecondsToTimestamp(c.optString("start_time", "0").toDoubleOrNull() ?: 0.0),
                    formatSecondsToTimestamp(c.optString("end_time", "0").toDoubleOrNull() ?: 0.0),
                    c.optJSONObject("tags")?.optString("title", "Chapter ${i + 1}") ?: "Chapter ${i + 1}"
                )
            )
        }
    } catch (_: Exception) {}
    return list
}

private fun sortedKeys(obj: JSONObject): List<String> {
    val list = mutableListOf<String>()
    val iter = obj.keys()
    while (iter.hasNext()) list.add(iter.next())
    return list.sorted()
}

fun probeFormattedMediaInfo(file: File): String {
    val raw = FFprobeKit.execute(
        "-v quiet -print_format json -show_format -show_streams -show_chapters -show_private_data \"${file.absolutePath}\""
    ).output ?: return "Unable to inspect file."

    return try {
        val root = JSONObject(raw)
        val fmt = root.optJSONObject("format")
        val sb = StringBuilder()
        val shownFormatKeys = mutableSetOf<String>()
        val shownStreamKeys = mutableSetOf<String>()

        fun formatDurationHuman(sec: Double): String {
            if (sec <= 0.0) return "0 s"
            val totalSec = sec.toLong()
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return buildString {
                if (h > 0) append("$h h ")
                if (m > 0 || h > 0) append("$m min ")
                append("$s s (${formatSecondsToTimestamp(sec)})")
            }.trim()
        }

        fun formatBitrate(bpsStr: String?): String? {
            val bps = bpsStr?.toLongOrNull() ?: return null
            if (bps <= 0L) return null
            return if (bps >= 1_000_000L) {
                String.format(Locale.US, "%.2f Mb/s", bps / 1_000_000.0)
            } else {
                String.format(Locale.US, "%.0f kb/s", bps / 1_000.0)
            }
        }

        fun formatSizeMiB(bytesStr: String?): String? {
            val bytes = bytesStr?.toDoubleOrNull() ?: return null
            if (bytes <= 0.0) return null
            val mib = bytes / (1024.0 * 1024.0)
            val mb = bytes / 1_000_000.0
            return String.format(Locale.US, "%.2f MiB (%.2f MB)", mib, mb)
        }

        fun parseRatioOrFps(rateStr: String?, suffix: String): String? {
            if (rateStr.isNullOrBlank() || rateStr == "0/0" || rateStr == "0:1") return null
            val parts = rateStr.split("/")
            return if (parts.size == 2) {
                val num = parts[0].toDoubleOrNull() ?: return null
                val den = parts[1].toDoubleOrNull() ?: return null
                if (den > 0.0 && num > 0.0) {
                    String.format(Locale.US, "%.3f $suffix", num / den)
                } else null
            } else {
                rateStr.toDoubleOrNull()?.let { String.format(Locale.US, "%.3f $suffix", it) } ?: rateStr
            }
        }

        fun line(label: String, value: String?) {
            if (!value.isNullOrBlank()) {
                sb.appendLine("${label.padEnd(34)}: $value")
            }
        }

        fun appendJsonObjectFields(obj: JSONObject?, prefix: String, skipKeys: Set<String> = emptySet()) {
            if (obj == null) return
            for (k in sortedKeys(obj)) {
                if (k in skipKeys) continue
                val v = obj.opt(k)
                if (v == null || v == JSONObject.NULL) continue
                when (v) {
                    is JSONObject -> appendJsonObjectFields(v, "$prefix.$k")
                    else -> {
                        val str = v.toString().trim()
                        if (str.isNotBlank()) line("$prefix.$k", str)
                    }
                }
            }
        }

        sb.appendLine("General")
        line("Complete name", file.absolutePath)
        if (file.exists()) {
            line("Local file size", formatSizeMiB(file.length().toString()))
        }
        if (fmt != null) {
            shownFormatKeys.addAll(
                listOf("filename", "nb_streams", "nb_programs", "format_name", "format_long_name", "start_time", "duration", "size", "bit_rate", "probe_score", "tags")
            )
            line("Format", fmt.optString("format_name", null))
            line("Format/Info", fmt.optString("format_long_name", null))
            line("File size", formatSizeMiB(fmt.optString("size", null)))
            val durSec = fmt.optString("duration", "0").toDoubleOrNull() ?: 0.0
            if (durSec > 0.0) line("Duration", formatDurationHuman(durSec))
            line("Start time", fmt.optString("start_time", null))
            line("Overall bit rate", formatBitrate(fmt.optString("bit_rate", null)))
            line("Stream count", fmt.optInt("nb_streams", root.optJSONArray("streams")?.length() ?: 0).toString())
            line("Program count", fmt.optInt("nb_programs", 0).takeIf { it > 0 }?.toString())
            line("Probe score", fmt.optInt("probe_score", 0).takeIf { it > 0 }?.toString())

            fmt.optJSONObject("tags")?.let { fTags ->
                for (k in sortedKeys(fTags)) {
                    val v = fTags.optString(k, "").trim()
                    if (v.isNotBlank()) line("Tag [$k]", v)
                }
            }

            appendJsonObjectFields(fmt, "Format", shownFormatKeys)
        }

        val streams = root.optJSONArray("streams")
        val totalFileSizeBytes = fmt?.optString("size", null)?.toDoubleOrNull()
            ?: if (file.exists()) file.length().toDouble() else 0.0

        if (streams != null) {
            for (i in 0 until streams.length()) {
                val st = streams.getJSONObject(i)
                shownStreamKeys.clear()
                shownStreamKeys.addAll(
                    listOf(
                        "index", "codec_name", "codec_long_name", "profile", "level", "codec_type",
                        "codec_tag_string", "codec_tag", "width", "height", "coded_width", "coded_height",
                        "closed_captions", "film_grain", "has_b_frames", "sample_aspect_ratio",
                        "display_aspect_ratio", "pix_fmt", "color_range", "color_space",
                        "color_transfer", "color_primaries", "chroma_location", "field_order",
                        "refs", "r_frame_rate", "avg_frame_rate", "time_base", "start_pts",
                        "start_time", "duration_ts", "duration", "bit_rate", "max_bit_rate",
                        "bits_per_raw_sample", "nb_frames", "sample_fmt", "sample_rate",
                        "channels", "channel_layout", "bits_per_sample", "disposition", "tags",
                        "side_data_list"
                    )
                )

                val codecType = st.optString("codec_type", "unknown")
                val sectionTitle = when (codecType.lowercase(Locale.US)) {
                    "video" -> "Video #${i + 1}"
                    "audio" -> "Audio #${i + 1}"
                    "subtitle" -> "Text / Subtitle #${i + 1}"
                    "attachment" -> "Attachment #${i + 1}"
                    "data" -> "Data #${i + 1}"
                    else -> "Stream #${i + 1} ($codecType)"
                }

                sb.appendLine()
                sb.appendLine(sectionTitle)
                line("Stream index", st.optInt("index", i).toString())
                val codecName = st.optString("codec_name", "unknown")
                line("Codec", codecName)
                line("Codec description", describeCodecSummary(codecName, codecType))
                line("Codec info", st.optString("codec_long_name", null))
                val profile = st.optString("profile", "")
                if (profile.isNotBlank() && !profile.equals("unknown", true)) line("Format profile", profile)
                st.optInt("level", -99).takeIf { it > 0 }?.let { line("Format level", it.toString()) }
                line("Codec tag string", st.optString("codec_tag_string", null))
                line("Codec tag", st.optString("codec_tag", null))
                line("Time base", st.optString("time_base", null))
                line("Start time", st.optString("start_time", null))
                line("Start PTS", st.optLong("start_pts", Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }?.toString())
                line("Duration TS", st.optLong("duration_ts", Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }?.toString())

                val stDurSec = st.optString("duration", "0").toDoubleOrNull()
                    ?: fmt?.optString("duration", "0")?.toDoubleOrNull()
                    ?: 0.0
                if (stDurSec > 0.0) line("Duration", formatDurationHuman(stDurSec))

                val stBr = formatBitrate(st.optString("bit_rate", null))
                    ?: st.optJSONObject("tags")?.optString("BPS", null)?.let { bpsStr ->
                        bpsStr.toLongOrNull()?.let { formatBitrate(it.toString()) }
                    }
                line("Bit rate", stBr)
                line("Max bit rate", formatBitrate(st.optString("max_bit_rate", null)))
                st.optString("nb_frames", "").takeIf { it.isNotBlank() }?.let { line("Frame count", it) }

                if (codecType.equals("video", true)) {
                    val w = st.optInt("width", 0)
                    val h = st.optInt("height", 0)
                    if (w > 0 && h > 0) line("Width x Height", "$w x $h pixels")
                    val cw = st.optInt("coded_width", 0)
                    val ch = st.optInt("coded_height", 0)
                    if (cw > 0 && ch > 0 && (cw != w || ch != h)) line("Coded dimensions", "$cw x $ch pixels")
                    line("Display aspect ratio", parseRatioOrFps(st.optString("display_aspect_ratio", null), "ratio"))
                    line("Pixel aspect ratio", parseRatioOrFps(st.optString("sample_aspect_ratio", null), "ratio"))
                    line("Pixel format", st.optString("pix_fmt", null))
                    st.optInt("bits_per_raw_sample", 0).takeIf { it > 0 }?.let { line("Bit depth", "$it bits") }
                    line("Frame rate (real)", parseRatioOrFps(st.optString("r_frame_rate", null), "FPS"))
                    line("Frame rate (avg)", parseRatioOrFps(st.optString("avg_frame_rate", null), "FPS"))
                    line("Has B-frames", st.optInt("has_b_frames", 0).takeIf { it > 0 }?.let { "Yes ($it)" })
                    line("Reference frames", st.optInt("refs", 0).takeIf { it > 0 }?.toString())
                    line("Field order", st.optString("field_order", null)?.takeIf { it != "unknown" })
                    line("Color range", st.optString("color_range", null)?.takeIf { it != "unknown" })
                    line("Color space", st.optString("color_space", null)?.takeIf { it != "unknown" })
                    line("Transfer characteristics", st.optString("color_transfer", null)?.takeIf { it != "unknown" })
                    line("Color primaries", st.optString("color_primaries", null)?.takeIf { it != "unknown" })
                    line("Chroma location", st.optString("chroma_location", null)?.takeIf { it != "unspecified" })
                    line("Closed captions", st.optInt("closed_captions", 0).takeIf { it > 0 }?.let { "Yes ($it)" })
                    line("Film grain", st.optInt("film_grain", 0).takeIf { it > 0 }?.let { "Yes" })
                }

                if (codecType.equals("audio", true)) {
                    val channels = st.optInt("channels", 0)
                    if (channels > 0) line("Channel(s)", "$channels channels")
                    line("Channel layout", st.optString("channel_layout", null))
                    st.optString("sample_rate", "").takeIf { it.isNotBlank() }?.let { sr ->
                        sr.toDoubleOrNull()?.let { khz ->
                            line("Sampling rate", "${String.format(Locale.US, "%.1f kHz", khz / 1000.0)} (${sr.toInt()} Hz)")
                        } ?: line("Sampling rate", sr)
                    }
                    line("Sample format", st.optString("sample_fmt", null))
                    st.optInt("bits_per_sample", 0).takeIf { it > 0 }?.let { line("Bit depth", "$it bits") }
                    val streamBytes = st.optJSONObject("tags")?.optString("NUMBER_OF_BYTES", "")?.toDoubleOrNull()
                        ?: run {
                            val br = st.optString("bit_rate", "").toDoubleOrNull() ?: 0.0
                            if (br > 0.0 && stDurSec > 0.0) (br * stDurSec) / 8.0 else 0.0
                        }
                    if (streamBytes > 0.0) {
                        val mib = streamBytes / (1024.0 * 1024.0)
                        val share = if (totalFileSizeBytes > 0.0) {
                            String.format(Locale.US, " (%.0f%%)", (streamBytes / totalFileSizeBytes) * 100.0)
                        } else ""
                        line("Stream size", "${String.format(Locale.US, "%.2f MiB%s", mib, share)}")
                    }
                }

                st.optJSONObject("disposition")?.let { disp ->
                    val activeFlags = sortedKeys(disp).filter { disp.optInt(it, 0) == 1 }
                    if (activeFlags.isNotEmpty()) {
                        line("Disposition", activeFlags.joinToString(", "))
                    }
                }

                st.optJSONArray("side_data_list")?.let { sideList ->
                    for (sdIdx in 0 until sideList.length()) {
                        val sd = sideList.optJSONObject(sdIdx) ?: continue
                        val sdType = sd.optString("side_data_type", "SideData #$sdIdx")
                        appendJsonObjectFields(sd, "SideData[$sdIdx] $sdType", setOf("side_data_type"))
                    }
                }

                st.optJSONObject("tags")?.let { sTags ->
                    for (sk in sortedKeys(sTags)) {
                        val sv = sTags.optString(sk, "").trim()
                        if (sv.isNotBlank()) line("Tag [$sk]", sv)
                    }
                }

                appendJsonObjectFields(st, "Stream", shownStreamKeys)
            }
        }

        val chapters = root.optJSONArray("chapters")
        sb.appendLine()
        sb.appendLine("Chapters (${chapters?.length() ?: 0})")
        if (chapters != null && chapters.length() > 0) {
            for (cIdx in 0 until chapters.length()) {
                val ch = chapters.getJSONObject(cIdx)
                val startSec = ch.optString("start_time", "0").toDoubleOrNull() ?: 0.0
                val endSec = ch.optString("end_time", "0").toDoubleOrNull() ?: 0.0
                val chTitle = ch.optJSONObject("tags")?.optString("title", "").orEmpty()
                    .ifBlank { "Chapter ${cIdx + 1}" }
                sb.appendLine("• #${cIdx + 1}: ${formatSecondsToTimestamp(startSec)} -> ${formatSecondsToTimestamp(endSec)} : $chTitle")
                ch.optJSONObject("tags")?.let { cTags ->
                    for (ck in sortedKeys(cTags)) {
                        if (ck == "title") continue
                        val cv = cTags.optString(ck, "").trim()
                        if (cv.isNotBlank()) line("  Chapter Tag [$ck]", cv)
                    }
                }
            }
        } else {
            sb.appendLine("No chapters found.")
        }

        sb.toString().trim()
    } catch (_: Exception) {
        raw
    }
}
