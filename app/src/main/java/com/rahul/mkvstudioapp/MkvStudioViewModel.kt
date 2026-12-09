package com.rahul.mkvstudioapp

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MkvStudioViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("mkv_studio_task_retention", Context.MODE_PRIVATE)

    var selectedTab by mutableIntStateOf(0)
    val inputFiles = mutableStateListOf<InputMediaFile>()
    val tracks = mutableStateListOf<MediaTrack>()
    val attachments = mutableStateListOf<AttachmentItem>()
    val chapters = mutableStateListOf<ChapterItem>()
    val moreInfo = mutableStateListOf<MoreInfoItem>()
    val batchUris = mutableStateListOf<Uri>()
    val taskLogs = mutableStateListOf<TaskLogEntry>()

    var autoExportLogs by mutableStateOf(true)
    var lastAutoLogFilePath by mutableStateOf("")

    var metaFields by mutableStateOf(MetadataFields())
    var outputName by mutableStateOf("output_muxed.mkv")
    var wipeOldMetadata by mutableStateOf(false)
    var keepChapters by mutableStateOf(true)
    var stripOldAttachments by mutableStateOf(false)

    var videoAspectRatio by mutableStateOf("Keep")
    var displayWidth by mutableStateOf("")
    var displayHeight by mutableStateOf("")
    var videoRotation by mutableStateOf("Keep")
    var stereoMode by mutableStateOf("Keep")

    var keepAudioLang by mutableStateOf("")
    var keepSubLang by mutableStateOf("")
    var batchLogs by mutableStateOf("Select multiple episodes to batch process.")
    var batchProgress by mutableFloatStateOf(0f)
    var batchPercentText by mutableStateOf("0.00 %")

    var isBusy by mutableStateOf(false)
    var targetProgressFraction by mutableFloatStateOf(0f)
    var displayProgress by mutableFloatStateOf(0f)
    var isPercentMode by mutableStateOf(false)
    var statusMessage by mutableStateOf("Ready. Tap '+ Add File(s)' to load files.")
    var pendingSaveFile by mutableStateOf<File?>(null)

    init {
        restoreRetainedState()
    }

    fun recordTaskLog(taskName: String, success: Boolean, details: String) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = TaskLogEntry(
            timestamp = stamp,
            taskName = taskName,
            success = success,
            details = details
        )
        taskLogs.add(0, entry)
        if (taskLogs.size > 200) {
            taskLogs.removeRange(200, taskLogs.size)
        }
        if (autoExportLogs) {
            writeAutoLogFile()
        }
        persistRetainedState()
    }

    fun buildFullLogsText(): String {
        if (taskLogs.isEmpty()) return "No task logs recorded yet."
        return taskLogs.joinToString("\n\n----------------------------------------\n\n") { e ->
            val status = if (e.success) "SUCCESS" else "FAILED"
            "[${e.timestamp}] [$status] ${e.taskName}\n${e.details}"
        }
    }

    fun writeAutoLogFile(): File? {
        return try {
            val dir = File(getApplication<Application>().getExternalFilesDir(null) ?: getApplication<Application>().cacheDir, "logs")
            if (!dir.exists()) dir.mkdirs()
            val out = File(dir, "mkv_studio_auto_logs.txt")
            out.writeText(buildFullLogsText())
            lastAutoLogFilePath = out.absolutePath
            out
        } catch (_: Exception) {
            null
        }
    }

    fun createExportableLogFile(context: Context): File {
        val out = File(context.cacheDir, "mkv_studio_logs_${System.currentTimeMillis()}.txt")
        out.writeText(buildFullLogsText())
        return out
    }

    fun restoreRetainedState() {
        val raw = prefs.getString("session_snapshot_v1", null) ?: return
        try {
            val root = JSONObject(raw)
            selectedTab = root.optInt("selectedTab", 0).coerceIn(0, 6)
            autoExportLogs = root.optBoolean("autoExportLogs", true)
            lastAutoLogFilePath = root.optString("lastAutoLogFilePath", "")
            outputName = root.optString("outputName", "output_muxed.mkv")
            wipeOldMetadata = root.optBoolean("wipeOldMetadata", false)
            keepChapters = root.optBoolean("keepChapters", true)
            stripOldAttachments = root.optBoolean("stripOldAttachments", false)
            videoAspectRatio = root.optString("videoAspectRatio", "Keep")
            displayWidth = root.optString("displayWidth", "")
            displayHeight = root.optString("displayHeight", "")
            videoRotation = root.optString("videoRotation", "Keep")
            stereoMode = root.optString("stereoMode", "Keep")
            keepAudioLang = root.optString("keepAudioLang", "")
            keepSubLang = root.optString("keepSubLang", "")
            batchLogs = root.optString("batchLogs", batchLogs)

            root.optJSONArray("taskLogs")?.let { arr ->
                taskLogs.clear()
                for (i in 0 until arr.length()) {
                    val l = arr.optJSONObject(i) ?: continue
                    taskLogs.add(
                        TaskLogEntry(
                            timestamp = l.optString("timestamp", ""),
                            taskName = l.optString("taskName", "Task"),
                            success = l.optBoolean("success", false),
                            details = l.optString("details", "")
                        )
                    )
                }
            }

            root.optJSONObject("meta")?.let { m ->
                metaFields = MetadataFields(
                    title = m.optString("title", ""),
                    artist = m.optString("artist", ""),
                    album = m.optString("album", ""),
                    albumArtist = m.optString("albumArtist", ""),
                    director = m.optString("director", ""),
                    producer = m.optString("producer", ""),
                    composer = m.optString("composer", ""),
                    writer = m.optString("writer", ""),
                    actor = m.optString("actor", ""),
                    copyright = m.optString("copyright", ""),
                    license = m.optString("license", ""),
                    encoder = m.optString("encoder", ""),
                    muxingApp = m.optString("muxingApp", ""),
                    publisher = m.optString("publisher", ""),
                    isrc = m.optString("isrc", ""),
                    show = m.optString("show", ""),
                    seasonNumber = m.optString("seasonNumber", ""),
                    episodeId = m.optString("episodeId", ""),
                    trackNumber = m.optString("trackNumber", ""),
                    discNumber = m.optString("discNumber", ""),
                    genre = m.optString("genre", ""),
                    date = m.optString("date", ""),
                    description = m.optString("description", ""),
                    comment = m.optString("comment", "")
                )
            }

            root.optJSONArray("chapters")?.let { arr ->
                chapters.clear()
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    chapters.add(
                        ChapterItem(
                            startTime = c.optString("start", "00:00:00.000"),
                            endTime = c.optString("end", "00:00:00.000"),
                            title = c.optString("title", "Chapter ${i + 1}")
                        )
                    )
                }
            }

            root.optJSONArray("moreInfo")?.let { arr ->
                moreInfo.clear()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    moreInfo.add(
                        MoreInfoItem(
                            target = item.optString("target", "global"),
                            key = item.optString("key", ""),
                            value = item.optString("value", "")
                        )
                    )
                }
            }

            root.optJSONArray("batchUris")?.let { arr ->
                batchUris.clear()
                for (i in 0 until arr.length()) {
                    val uStr = arr.optString(i, "")
                    if (uStr.isNotBlank()) batchUris.add(Uri.parse(uStr))
                }
            }

            root.optJSONArray("inputFiles")?.let { arr ->
                inputFiles.clear()
                for (i in 0 until arr.length()) {
                    val fObj = arr.optJSONObject(i) ?: continue
                    val path = fObj.optString("path", "")
                    val file = File(path)
                    if (path.isNotBlank() && file.exists()) {
                        inputFiles.add(
                            InputMediaFile(
                                index = fObj.optInt("index", i),
                                name = fObj.optString("name", file.name),
                                cacheFile = file
                            )
                        )
                    }
                }
            }

            root.optJSONArray("tracks")?.let { arr ->
                tracks.clear()
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val fIdx = t.optInt("fileIndex", 0)
                    val sIdx = t.optInt("streamIndex", i)
                    if (inputFiles.any { it.index == fIdx }) {
                        tracks.add(
                            MediaTrack(
                                uid = t.optString("uid", "trk_$i"),
                                fileIndex = fIdx,
                                streamIndex = sIdx,
                                trackId = t.optString("trackId", sIdx.toString()),
                                type = t.optString("type", "unknown"),
                                codec = t.optString("codec", "unknown"),
                                details = t.optString("details", ""),
                                title = t.optString("title", ""),
                                language = t.optString("language", "und"),
                                handlerName = t.optString("handlerName", ""),
                                delayMs = t.optString("delayMs", "0"),
                                stretchFactor = t.optString("stretchFactor", "1.0"),
                                pitchSemitones = t.optString("pitchSemitones", "0"),
                                mirrorMode = t.optString("mirrorMode", "None"),
                                cropEnabled = t.optBoolean("cropEnabled", false),
                                cropW = t.optString("cropW", ""),
                                cropH = t.optString("cropH", ""),
                                cropX = t.optString("cropX", "0"),
                                cropY = t.optString("cropY", "0"),
                                targetCodec = t.optString("targetCodec", "copy"),
                                isSelected = t.optBoolean("isSelected", true),
                                isEnabled = t.optBoolean("isEnabled", true),
                                isDefault = t.optBoolean("isDefault", false),
                                isForced = t.optBoolean("isForced", false),
                                isOriginal = t.optBoolean("isOriginal", false),
                                isCommentary = t.optBoolean("isCommentary", false),
                                isHearingImpaired = t.optBoolean("isHearingImpaired", false),
                                isVisualImpaired = t.optBoolean("isVisualImpaired", false),
                                isDescriptions = t.optBoolean("isDescriptions", false)
                            )
                        )
                    }
                }
            }

            root.optJSONArray("attachments")?.let { arr ->
                attachments.clear()
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val path = a.optString("path", "")
                    val file = File(path)
                    if (path.isNotBlank() && file.exists()) {
                        attachments.add(
                            AttachmentItem(
                                name = a.optString("name", file.name),
                                file = file,
                                mimeType = a.optString("mimeType", "application/octet-stream"),
                                isCoverArt = a.optBoolean("isCoverArt", false)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun persistRetainedState() {
        try {
            val root = JSONObject().apply {
                put("selectedTab", selectedTab)
                put("autoExportLogs", autoExportLogs)
                put("lastAutoLogFilePath", lastAutoLogFilePath)
                put("outputName", outputName)
                put("wipeOldMetadata", wipeOldMetadata)
                put("keepChapters", keepChapters)
                put("stripOldAttachments", stripOldAttachments)
                put("videoAspectRatio", videoAspectRatio)
                put("displayWidth", displayWidth)
                put("displayHeight", displayHeight)
                put("videoRotation", videoRotation)
                put("stereoMode", stereoMode)
                put("keepAudioLang", keepAudioLang)
                put("keepSubLang", keepSubLang)
                put("batchLogs", batchLogs)

                put("taskLogs", JSONArray().apply {
                    taskLogs.forEach { l ->
                        put(JSONObject().apply {
                            put("timestamp", l.timestamp)
                            put("taskName", l.taskName)
                            put("success", l.success)
                            put("details", l.details)
                        })
                    }
                })

                put("meta", JSONObject().apply {
                    put("title", metaFields.title)
                    put("artist", metaFields.artist)
                    put("album", metaFields.album)
                    put("albumArtist", metaFields.albumArtist)
                    put("director", metaFields.director)
                    put("producer", metaFields.producer)
                    put("composer", metaFields.composer)
                    put("writer", metaFields.writer)
                    put("actor", metaFields.actor)
                    put("copyright", metaFields.copyright)
                    put("license", metaFields.license)
                    put("encoder", metaFields.encoder)
                    put("muxingApp", metaFields.muxingApp)
                    put("publisher", metaFields.publisher)
                    put("isrc", metaFields.isrc)
                    put("show", metaFields.show)
                    put("seasonNumber", metaFields.seasonNumber)
                    put("episodeId", metaFields.episodeId)
                    put("trackNumber", metaFields.trackNumber)
                    put("discNumber", metaFields.discNumber)
                    put("genre", metaFields.genre)
                    put("date", metaFields.date)
                    put("description", metaFields.description)
                    put("comment", metaFields.comment)
                })

                put("chapters", JSONArray().apply {
                    chapters.forEach { c ->
                        put(JSONObject().apply {
                            put("start", c.startTime)
                            put("end", c.endTime)
                            put("title", c.title)
                        })
                    }
                })

                put("moreInfo", JSONArray().apply {
                    moreInfo.forEach { item ->
                        put(JSONObject().apply {
                            put("target", item.target)
                            put("key", item.key)
                            put("value", item.value)
                        })
                    }
                })

                put("batchUris", JSONArray().apply {
                    batchUris.forEach { put(it.toString()) }
                })

                put("inputFiles", JSONArray().apply {
                    inputFiles.forEach { f ->
                        put(JSONObject().apply {
                            put("index", f.index)
                            put("name", f.name)
                            put("path", f.cacheFile.absolutePath)
                        })
                    }
                })

                put("tracks", JSONArray().apply {
                    tracks.forEach { t ->
                        put(JSONObject().apply {
                            put("uid", t.uid)
                            put("fileIndex", t.fileIndex)
                            put("streamIndex", t.streamIndex)
                            put("trackId", t.trackId)
                            put("type", t.type)
                            put("codec", t.codec)
                            put("details", t.details)
                            put("title", t.title)
                            put("language", t.language)
                            put("handlerName", t.handlerName)
                            put("delayMs", t.delayMs)
                            put("stretchFactor", t.stretchFactor)
                            put("pitchSemitones", t.pitchSemitones)
                            put("mirrorMode", t.mirrorMode)
                            put("cropEnabled", t.cropEnabled)
                            put("cropW", t.cropW)
                            put("cropH", t.cropH)
                            put("cropX", t.cropX)
                            put("cropY", t.cropY)
                            put("targetCodec", t.targetCodec)
                            put("isSelected", t.isSelected)
                            put("isEnabled", t.isEnabled)
                            put("isDefault", t.isDefault)
                            put("isForced", t.isForced)
                            put("isOriginal", t.isOriginal)
                            put("isCommentary", t.isCommentary)
                            put("isHearingImpaired", t.isHearingImpaired)
                            put("isVisualImpaired", t.isVisualImpaired)
                            put("isDescriptions", t.isDescriptions)
                        })
                    }
                })

                put("attachments", JSONArray().apply {
                    attachments.forEach { a ->
                        put(JSONObject().apply {
                            put("name", a.name)
                            put("path", a.file.absolutePath)
                            put("mimeType", a.mimeType)
                            put("isCoverArt", a.isCoverArt)
                        })
                    }
                })
            }
            prefs.edit().putString("session_snapshot_v1", root.toString()).apply()
        } catch (_: Exception) {
        }
    }

    fun clearAllSessionFiles() {
        if (isBusy) return
        inputFiles.forEach { it.cacheFile.delete() }
        attachments.forEach { it.file.delete() }
        pendingSaveFile?.delete()
        pendingSaveFile = null
        inputFiles.clear()
        tracks.clear()
        attachments.clear()
        chapters.clear()
        moreInfo.clear()
        metaFields = MetadataFields()
        prefs.edit().remove("session_snapshot_v1").apply()
        statusMessage = "Cleared."
    }

    override fun onCleared() {
        persistRetainedState()
        super.onCleared()
    }
}
