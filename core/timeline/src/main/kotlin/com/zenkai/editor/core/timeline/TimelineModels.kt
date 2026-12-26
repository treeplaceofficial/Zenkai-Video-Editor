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
    val opacity: Float = 1f,
)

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
    val transform: Transform2D = Transform2D(),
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
}
