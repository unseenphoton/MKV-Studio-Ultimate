package com.rahul.mkvstudioapp

import java.io.File
import java.util.UUID

data class InputMediaFile(val index: Int, val name: String, val cacheFile: File)
data class AttachmentItem(
    val name: String,
    val file: File,
    val mimeType: String,
    val isCoverArt: Boolean = false
)
data class ChapterItem(
    var startTime: String,
    var endTime: String,
    var title: String,
    val uid: String = UUID.randomUUID().toString()
)
data class MoreInfoItem(var target: String, var key: String, var value: String)
data class TaskLogEntry(
    val timestamp: String,
    val taskName: String,
    val success: Boolean,
    val details: String
)

data class MediaTrack(
    val uid: String = UUID.randomUUID().toString(),
    val fileIndex: Int,
    var streamIndex: Int,
    var trackId: String = streamIndex.toString(),
    val type: String,
    val codec: String,
    val details: String,
    var title: String = "",
    var language: String = "und",
    var handlerName: String = "",
    var delayMs: String = "0",
    var stretchFactor: String = "1.0",
    var pitchSemitones: String = "0",
    var mirrorMode: String = "None",
    var cropEnabled: Boolean = false,
    var cropW: String = "",
    var cropH: String = "",
    var cropX: String = "0",
    var cropY: String = "0",
    var targetCodec: String = "copy",
    var sourceFrameRate: String = "",
    var frameRateMode: String = "Original",
    var sourceWidth: Int = 0,
    var sourceHeight: Int = 0,
    var isSelected: Boolean = true,
    var isEnabled: Boolean = true,
    var isDefault: Boolean = false,
    var isForced: Boolean = false,
    var isOriginal: Boolean = false,
    var isCommentary: Boolean = false,
    var isHearingImpaired: Boolean = false,
    var isVisualImpaired: Boolean = false,
    var isDescriptions: Boolean = false
)

data class MetadataFields(
    var title: String = "", var artist: String = "", var album: String = "", var albumArtist: String = "",
    var director: String = "", var producer: String = "", var composer: String = "", var writer: String = "",
    var actor: String = "", var copyright: String = "", var license: String = "", var encoder: String = "",
    var muxingApp: String = "", var publisher: String = "", var isrc: String = "", var show: String = "",
    var seasonNumber: String = "", var episodeId: String = "", var trackNumber: String = "",
    var discNumber: String = "", var genre: String = "", var date: String = "", var description: String = "",
    var comment: String = ""
)
