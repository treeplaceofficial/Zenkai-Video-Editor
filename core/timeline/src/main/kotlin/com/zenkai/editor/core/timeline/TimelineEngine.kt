package com.zenkai.editor.core.timeline

import java.util.UUID

/**
 * Pure, deterministic multi-track timeline editing operations.
 * All operations return a new immutable [Timeline] without mutating inputs.
 */
object TimelineEngine {

    const val MIN_CLIP_DURATION_MS: Long = 100L

    fun addTrack(
        timeline: Timeline,
        type: TrackType,
        name: String? = null,
        id: String = UUID.randomUUID().toString(),
    ): Timeline {
        val countOfType = timeline.tracks.count { it.type == type } + 1
        val resolvedName = name ?: "${type.name.lowercase().replaceFirstChar { it.uppercase() }} $countOfType"
        val newTrack = TimelineTrack(id = id, name = resolvedName, type = type)
        return timeline.copy(tracks = timeline.tracks + newTrack)
    }

    fun appendClip(
        timeline: Timeline,
        trackId: String,
        assetId: String,
        label: String,
        sourceDurationMs: Long,
        clipId: String = UUID.randomUUID().toString(),
    ): Timeline {
        require(sourceDurationMs >= MIN_CLIP_DURATION_MS) {
            "Clip duration must be at least ${MIN_CLIP_DURATION_MS}ms"
        }
        val track = timeline.tracks.firstOrNull { it.id == trackId }
            ?: throw IllegalArgumentException("Track not found: $trackId")
        require(!track.isLocked) { "Track is locked: $trackId" }

        val insertStart = track.durationMs
        val newClip = TimelineClip(
            id = clipId,
            assetId = assetId,
            label = label,
            timelineStartMs = insertStart,
            sourceStartMs = 0L,
            sourceEndMs = sourceDurationMs,
        )
        return updateTrack(timeline, trackId) { current ->
            current.copy(clips = (current.clips + newClip).sortedBy { it.timelineStartMs })
        }
    }

    fun addTextClip(
        timeline: Timeline,
        text: String,
        startMs: Long,
        durationMs: Long = 3_000L,
        colorArgb: Long = 0xFFFFFFFFL,
        clipId: String = UUID.randomUUID().toString(),
    ): Timeline {
        require(text.isNotBlank()) { "Text overlay cannot be blank" }
        require(durationMs >= MIN_CLIP_DURATION_MS) { "Text duration must be at least ${MIN_CLIP_DURATION_MS}ms" }

        var working = timeline
        val textTrack = working.tracks.firstOrNull { it.type == TrackType.TEXT }
            ?: run {
                working = addTrack(working, TrackType.TEXT, name = "Text 1")
                working.tracks.last()
            }
        require(!textTrack.isLocked) { "Text track is locked" }

        val clip = TimelineClip(
            id = clipId,
            assetId = "",
            label = text.trim().take(24),
            timelineStartMs = startMs.coerceAtLeast(0L),
            sourceStartMs = 0L,
            sourceEndMs = durationMs,
            textOverlay = TextOverlayConfig(
                text = text.trim(),
                colorArgb = colorArgb,
            ),
        )
        return updateTrack(working, textTrack.id) { current ->
            current.copy(clips = (current.clips + clip).sortedBy { it.timelineStartMs })
        }
    }

    /**
     * Splits a clip at [splitTimelineMs] into two non-destructive adjacent clips.
     */
    fun splitClip(
        timeline: Timeline,
        clipId: String,
        splitTimelineMs: Long,
        secondClipId: String = UUID.randomUUID().toString(),
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }

        val offsetOnTimeline = splitTimelineMs - clip.timelineStartMs
        val remainingOnTimeline = clip.timelineEndMs - splitTimelineMs
        if (offsetOnTimeline < MIN_CLIP_DURATION_MS || remainingOnTimeline < MIN_CLIP_DURATION_MS) {
            throw IllegalArgumentException(
                "Split point $splitTimelineMs is too close to clip boundaries [${clip.timelineStartMs}, ${clip.timelineEndMs}]",
            )
        }

        val sourceOffset = (offsetOnTimeline * clip.speed).toLong()
        val splitSourceMs = (clip.sourceStartMs + sourceOffset)
            .coerceIn(clip.sourceStartMs + 1L, clip.sourceEndMs - 1L)

        val leftClip = clip.copy(sourceEndMs = splitSourceMs)
        val rightClip = clip.copy(
            id = secondClipId,
            timelineStartMs = splitTimelineMs,
            sourceStartMs = splitSourceMs,
        )

        return updateTrack(timeline, track.id) { current ->
            val updatedClips = current.clips.flatMap {
                if (it.id == clipId) listOf(leftClip, rightClip) else listOf(it)
            }.sortedBy { it.timelineStartMs }
            current.copy(clips = updatedClips)
        }
    }

    /**
     * Trims the start and/or end of a clip non-destructively within [0, maxAssetDurationMs].
     */
    fun trimClip(
        timeline: Timeline,
        clipId: String,
        newSourceStartMs: Long,
        newSourceEndMs: Long,
        maxAssetDurationMs: Long,
        rippleFollowingClips: Boolean = false,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }

        val clampedStart = newSourceStartMs.coerceIn(0L, maxAssetDurationMs - MIN_CLIP_DURATION_MS)
        val clampedEnd = newSourceEndMs.coerceIn(clampedStart + MIN_CLIP_DURATION_MS, maxAssetDurationMs)
        val oldEnd = clip.timelineEndMs

        val trimmed = clip.copy(
            sourceStartMs = clampedStart,
            sourceEndMs = clampedEnd,
        )
        val deltaEnd = trimmed.timelineEndMs - oldEnd

        return updateTrack(timeline, track.id) { current ->
            val updated = current.clips.map { c ->
                when {
                    c.id == clipId -> trimmed
                    rippleFollowingClips && c.timelineStartMs >= oldEnd ->
                        c.copy(timelineStartMs = (c.timelineStartMs + deltaEnd).coerceAtLeast(0L))
                    else -> c
                }
            }.sortedBy { it.timelineStartMs }
            current.copy(clips = updated)
        }
    }

    /**
     * Moves a clip to [targetStartMs], optionally snapping to nearby clip edges or markers.
     */
    fun moveClip(
        timeline: Timeline,
        clipId: String,
        targetStartMs: Long,
        snapThresholdMs: Long = 150L,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }

        val clampedTarget = targetStartMs.coerceAtLeast(0L)
        val snappedStart = if (snapThresholdMs > 0L) {
            snapTime(timeline, clampedTarget, excludeClipId = clipId, thresholdMs = snapThresholdMs)
        } else {
            clampedTarget
        }

        val moved = clip.copy(timelineStartMs = snappedStart)
        return updateTrack(timeline, track.id) { current ->
            val updated = current.clips.map { if (it.id == clipId) moved else it }
                .sortedBy { it.timelineStartMs }
            current.copy(clips = updated)
        }
    }

    /**
     * Removes a clip, optionally closing the gap (Ripple Delete) for subsequent clips on the same track.
     */
    fun deleteClip(
        timeline: Timeline,
        clipId: String,
        ripple: Boolean = false,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }

        val gapMs = clip.timelineDurationMs
        return updateTrack(timeline, track.id) { current ->
            val remaining = current.clips
                .filterNot { it.id == clipId }
                .map { c ->
                    if (ripple && c.timelineStartMs >= clip.timelineEndMs) {
                        c.copy(timelineStartMs = (c.timelineStartMs - gapMs).coerceAtLeast(0L))
                    } else {
                        c
                    }
                }
                .sortedBy { it.timelineStartMs }
            current.copy(clips = remaining)
        }
    }

    /**
     * Clones a clip immediately after itself on the same track, rippling subsequent clips forward.
     */
    fun duplicateClip(
        timeline: Timeline,
        clipId: String,
        newClipId: String = UUID.randomUUID().toString(),
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }

        val insertAt = clip.timelineEndMs
        val shiftMs = clip.timelineDurationMs
        val clone = clip.copy(id = newClipId, timelineStartMs = insertAt)

        return updateTrack(timeline, track.id) { current ->
            val shifted = current.clips.map { c ->
                if (c.timelineStartMs >= insertAt) {
                    c.copy(timelineStartMs = c.timelineStartMs + shiftMs)
                } else {
                    c
                }
            }
            current.copy(clips = (shifted + clone).sortedBy { it.timelineStartMs })
        }
    }

    fun setClipVolume(timeline: Timeline, clipId: String, volume: Float, isMuted: Boolean = false): Timeline {
        val (track, _) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        val clampedVol = volume.coerceIn(0f, 2f)
        return updateClip(timeline, track.id, clipId) {
            it.copy(volume = clampedVol, isMuted = isMuted)
        }
    }

    fun setClipSpeed(
        timeline: Timeline,
        clipId: String,
        speed: Double,
        rippleFollowingClips: Boolean = true,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        val clampedSpeed = speed.coerceIn(0.25, 4.0)
        val oldEnd = clip.timelineEndMs
        val updatedClip = clip.copy(speed = clampedSpeed)
        val deltaEnd = updatedClip.timelineEndMs - oldEnd

        return updateTrack(timeline, track.id) { current ->
            val updated = current.clips.map { c ->
                when {
                    c.id == clipId -> updatedClip
                    rippleFollowingClips && c.timelineStartMs >= oldEnd ->
                        c.copy(timelineStartMs = (c.timelineStartMs + deltaEnd).coerceAtLeast(0L))
                    else -> c
                }
            }.sortedBy { it.timelineStartMs }
            current.copy(clips = updated)
        }
    }

    fun setClipTransform(timeline: Timeline, clipId: String, transform: Transform2D): Timeline {
        val (track, _) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        return updateClip(timeline, track.id, clipId) { it.copy(transform = transform) }
    }

    fun setClipColorGrade(timeline: Timeline, clipId: String, colorGrade: ColorGrade): Timeline {
        val (track, _) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        return updateClip(timeline, track.id, clipId) { it.copy(colorGrade = colorGrade) }
    }

    fun updateTextClip(timeline: Timeline, clipId: String, config: TextOverlayConfig): Timeline {
        val (track, _) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        return updateClip(timeline, track.id, clipId) {
            it.copy(label = config.text.trim().take(24), textOverlay = config)
        }
    }

    fun setClipTransition(
        timeline: Timeline,
        clipId: String,
        transition: TransitionType,
        durationMs: Long = 500L,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        val clamped = durationMs.coerceIn(200L, (clip.timelineDurationMs / 2L).coerceAtLeast(200L))
        return updateClip(timeline, track.id, clipId) {
            it.copy(transitionIn = transition, transitionDurationMs = clamped)
        }
    }

    fun setClipAudioFades(
        timeline: Timeline,
        clipId: String,
        fadeInMs: Long,
        fadeOutMs: Long,
    ): Timeline {
        val (track, clip) = timeline.findClip(clipId)
            ?: throw IllegalArgumentException("Clip not found: $clipId")
        require(!track.isLocked) { "Track is locked: ${track.id}" }
        val maxFade = (clip.timelineDurationMs / 2L).coerceAtLeast(0L)
        return updateClip(timeline, track.id, clipId) {
            it.copy(
                fadeInMs = fadeInMs.coerceIn(0L, maxFade),
                fadeOutMs = fadeOutMs.coerceIn(0L, maxFade),
            )
        }
    }

    fun addMarker(
        timeline: Timeline,
        timeMs: Long,
        label: String,
        id: String = UUID.randomUUID().toString(),
    ): Timeline {
        val marker = TimelineMarker(id = id, timeMs = timeMs.coerceAtLeast(0L), label = label)
        return timeline.copy(markers = (timeline.markers + marker).sortedBy { it.timeMs })
    }

    fun snapTime(
        timeline: Timeline,
        timeMs: Long,
        excludeClipId: String? = null,
        thresholdMs: Long = 150L,
    ): Long {
        val candidates = buildList {
            add(0L)
            timeline.markers.forEach { add(it.timeMs) }
            timeline.tracks.forEach { track ->
                track.clips.forEach { c ->
                    if (c.id != excludeClipId) {
                        add(c.timelineStartMs)
                        add(c.timelineEndMs)
                    }
                }
            }
        }
        val nearest = candidates.minByOrNull { kotlin.math.abs(it - timeMs) } ?: return timeMs
        return if (kotlin.math.abs(nearest - timeMs) <= thresholdMs) nearest else timeMs
    }

    private fun updateClip(
        timeline: Timeline,
        trackId: String,
        clipId: String,
        transform: (TimelineClip) -> TimelineClip,
    ): Timeline = updateTrack(timeline, trackId) { current ->
        current.copy(clips = current.clips.map { if (it.id == clipId) transform(it) else it })
    }

    private fun updateTrack(
        timeline: Timeline,
        trackId: String,
        transform: (TimelineTrack) -> TimelineTrack,
    ): Timeline = timeline.copy(
        tracks = timeline.tracks.map { if (it.id == trackId) transform(it) else it },
    )
}
