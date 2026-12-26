package com.zenkai.editor.core.media

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    VIDEO,
    AUDIO,
    IMAGE,
    SUBTITLE,
    UNKNOWN,
}

@Serializable
enum class ColorStandard {
    SDR_BT709,
    SDR_BT601,
    DISPLAY_P3,
    HDR_BT2020_PQ,
    HDR_BT2020_HLG,
    UNKNOWN,
}

@Serializable
data class VideoTrackInfo(
    val mimeType: String,
    val width: Int,
    val height: Int,
    val frameRate: Double,
    val rotationDegrees: Int = 0,
    val bitRateBps: Long = 0L,
    val bitDepth: Int = 8,
    val colorStandard: ColorStandard = ColorStandard.SDR_BT709,
) {
    val displayWidth: Int
        get() = if (rotationDegrees % 180 == 90) height else width

    val displayHeight: Int
        get() = if (rotationDegrees % 180 == 90) width else height

    val isHdr: Boolean
        get() = colorStandard == ColorStandard.HDR_BT2020_PQ ||
            colorStandard == ColorStandard.HDR_BT2020_HLG ||
            bitDepth >= 10
}

@Serializable
data class AudioTrackInfo(
    val mimeType: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val bitRateBps: Long = 0L,
)

@Serializable
data class MediaInfo(
    val uri: String,
    val displayName: String,
    val mediaType: MediaType,
    val containerMimeType: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val videoTrack: VideoTrackInfo? = null,
    val audioTrack: AudioTrackInfo? = null,
) {
    val hasVideo: Boolean get() = videoTrack != null
    val hasAudio: Boolean get() = audioTrack != null
}
