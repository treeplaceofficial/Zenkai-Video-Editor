package com.zenkai.editor.core.timeline

import kotlinx.serialization.Serializable

@Serializable
enum class TrackType {
    VIDEO,
    AUDIO,
    IMAGE,
    TEXT,
    GRAPHICS,
    EFFECTS,
    ADJUSTMENT,
}

@Serializable
enum class EasingType {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT,
    BEZIER,
    HOLD,
}

@Serializable
enum class ColorPreset {
    NONE,
    VIVID,
    CINEMA,
    MONOCHROME,
    WARM,
    COOL,
    MOODY,
    MATTE,
}

@Serializable
enum class TransitionType(val label: String) {
    NONE("None"),
    FADE_BLACK("Fade Black"),
    CROSSFADE("Dissolve"),
    ZOOM_IN("Zoom"),
}

@Serializable
enum class TextPosition(val label: String, val normalizedY: Float) {
    TOP("Top", -0.70f),
    CENTER("Center", 0f),
    BOTTOM("Bottom", 0.72f),
}

@Serializable
data class ColorGrade(
    val preset: ColorPreset = ColorPreset.NONE,
    val brightness: Float = 0f,   // -1.0 .. 1.0
    val contrast: Float = 0f,     // -1.0 .. 1.0
    val saturation: Float = 0f,   // -1.0 .. 1.0
    val exposure: Float = 0f,     // -1.0 .. 1.0
    val warmth: Float = 0f,       // -1.0 .. 1.0
) {
    val isIdentity: Boolean
        get() = preset == ColorPreset.NONE &&
            brightness == 0f &&
            contrast == 0f &&
            saturation == 0f &&
            exposure == 0f &&
            warmth == 0f
}

@Serializable
data class TextOverlayConfig(
    val text: String,
    val fontSizeSp: Float = 28f,
    val colorArgb: Long = 0xFFFFFFFFL,
    val backgroundColorArgb: Long = 0x80000000L,
    val showBackgroundPill: Boolean = true,
    val position: TextPosition = TextPosition.BOTTOM,
    val offsetX: Float = 0f,
    val offsetY: Float = 0.72f,
)

@Serializable
data class Keyframe(
    val id: String,
    val timeMs: Long,
    val property: String,
    val value: Double,
    val easing: EasingType = EasingType.LINEAR,
)

@Serializable
data class Transform2D(
    val positionX: Float = 0f,
    val positionY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val opacity: Float = 1f,
) {
    val effectiveScaleX: Float get() = if (flipHorizontal) -scaleX else scaleX
    val effectiveScaleY: Float get() = if (flipVertical) -scaleY else scaleY

    val isIdentity: Boolean
        get() = positionX == 0f &&
            positionY == 0f &&
            scaleX == 1f &&
            scaleY == 1f &&
            rotationDegrees == 0f &&
            !flipHorizontal &&
            !flipVertical &&
            opacity == 1f
}

@Serializable
data class TimelineMarker(
    val id: String,
    val timeMs: Long,
    val label: String,
    val colorArgb: Long = 0xFFE0A84BL,
)

/**
 * Non-destructive clip on a timeline track.
 * [sourceStartMs] and [sourceEndMs] define the trimmed slice inside the original media asset,
 * while [timelineStartMs] places that slice on the composition timeline.
 * For generator clips (e.g. TEXT tracks), [assetId] is empty and [textOverlay] holds the payload.
 */
@Serializable
data class TimelineClip(
    val id: String,
    val assetId: String,
    val label: String,
    val timelineStartMs: Long,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val speed: Double = 1.0,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 500L,
    val transform: Transform2D = Transform2D(),
    val colorGrade: ColorGrade = ColorGrade(),
    val textOverlay: TextOverlayConfig? = null,
    val keyframes: List<Keyframe> = emptyList(),
) {
    init {
        require(timelineStartMs >= 0L) { "timelineStartMs must be >= 0" }
        require(sourceStartMs >= 0L) { "sourceStartMs must be >= 0" }
        require(sourceEndMs > sourceStartMs) { "sourceEndMs must be > sourceStartMs" }
        require(speed > 0.0) { "speed must be > 0" }
    }

    val sourceDurationMs: Long
        get() = sourceEndMs - sourceStartMs

    val timelineDurationMs: Long
        get() = (sourceDurationMs / speed).toLong().coerceAtLeast(1L)

    val timelineEndMs: Long
        get() = timelineStartMs + timelineDurationMs

    val isTextClip: Boolean
        get() = textOverlay != null
}

@Serializable
data class TimelineTrack(
    val id: String,
    val name: String,
    val type: TrackType,
    val clips: List<TimelineClip> = emptyList(),
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
) {
    val durationMs: Long
        get() = clips.maxOfOrNull { it.timelineEndMs } ?: 0L
}

@Serializable
data class Timeline(
    val tracks: List<TimelineTrack> = emptyList(),
    val markers: List<TimelineMarker> = emptyList(),
    val frameRate: Double = 30.0,
) {
    val durationMs: Long
        get() = tracks.maxOfOrNull { it.durationMs } ?: 0L

    fun findClip(clipId: String): Pair<TimelineTrack, TimelineClip>? {
        for (track in tracks) {
            val clip = track.clips.firstOrNull { it.id == clipId }
            if (clip != null) return track to clip
        }
        return null
    }

    fun activeTextClipsAt(timeMs: Long): List<TimelineClip> =
        tracks
            .filter { it.type == TrackType.TEXT && it.isVisible }
            .flatMap { it.clips }
            .filter { it.isTextClip && timeMs in it.timelineStartMs..it.timelineEndMs }
}
