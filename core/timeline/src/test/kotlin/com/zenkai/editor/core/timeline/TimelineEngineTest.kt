package com.zenkai.editor.core.timeline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEngineTest {

    private fun baseTimeline(): Timeline {
        var t = Timeline()
        t = TimelineEngine.addTrack(t, TrackType.VIDEO, name = "V1", id = "v1")
        t = TimelineEngine.appendClip(t, "v1", "asset-1", "Clip 1", 10_000L, clipId = "c1")
        t = TimelineEngine.appendClip(t, "v1", "asset-2", "Clip 2", 6_000L, clipId = "c2")
        return t
    }

    @Test
    fun splitClipCreatesTwoAdjacentNonDestructiveSlices() {
        val timeline = baseTimeline()
        val split = TimelineEngine.splitClip(timeline, "c1", 4_000L, secondClipId = "c1b")
        val clips = split.tracks.first().clips

        assertEquals(3, clips.size)
        assertEquals(0L, clips[0].timelineStartMs)
        assertEquals(4_000L, clips[0].sourceEndMs)
        assertEquals(4_000L, clips[1].timelineStartMs)
        assertEquals(4_000L, clips[1].sourceStartMs)
        assertEquals(10_000L, clips[1].sourceEndMs)
        assertEquals(16_000L, split.durationMs)
    }

    @Test
    fun trimClipWithRippleShiftsFollowingClips() {
        val timeline = baseTimeline()
        val trimmed = TimelineEngine.trimClip(
            timeline = timeline,
            clipId = "c1",
            newSourceStartMs = 2_000L,
            newSourceEndMs = 8_000L,
            maxAssetDurationMs = 10_000L,
            rippleFollowingClips = true,
        )
        val clips = trimmed.tracks.first().clips
        assertEquals(6_000L, clips[0].timelineDurationMs)
        assertEquals(6_000L, clips[1].timelineStartMs)
        assertEquals(12_000L, trimmed.durationMs)
    }

    @Test
    fun rippleDeleteClosesGap() {
        val timeline = baseTimeline()
        val deleted = TimelineEngine.deleteClip(timeline, "c1", ripple = true)
        val clips = deleted.tracks.first().clips

        assertEquals(1, clips.size)
        assertEquals("c2", clips[0].id)
        assertEquals(0L, clips[0].timelineStartMs)
    }

    @Test
    fun moveClipSnapsToMarkerWithinThreshold() {
        var timeline = baseTimeline()
        timeline = TimelineEngine.addMarker(timeline, 5_000L, "Beat", id = "m1")
        val moved = TimelineEngine.moveClip(timeline, "c2", targetStartMs = 5_080L, snapThresholdMs = 150L)
        val (_, c2) = moved.findClip("c2")!!
        assertEquals(5_000L, c2.timelineStartMs)
    }

    @Test
    fun editHistoryUndoRedoWorksDeterministically() {
        val t0 = baseTimeline()
        val history = EditHistory(t0)
        assertFalse(history.canUndo)

        val t1 = TimelineEngine.deleteClip(t0, "c2", ripple = false)
        history.push(t1)
        assertTrue(history.canUndo)
        assertEquals(1, history.current.tracks.first().clips.size)

        val undone = history.undo()
        assertEquals(t0, undone)
        assertTrue(history.canRedo)

        val redone = history.redo()
        assertEquals(t1, redone)
    }

    @Test
    fun textOverlaySpeedColorAndTransformUpdateNonDestructively() {
        var timeline = baseTimeline()
        timeline = TimelineEngine.addTextClip(timeline, "Headshot!", startMs = 2_000L, durationMs = 3_000L, clipId = "txt1")
        assertEquals(1, timeline.activeTextClipsAt(3_500L).size)
        assertEquals(0, timeline.activeTextClipsAt(6_000L).size)

        timeline = TimelineEngine.setClipSpeed(timeline, "c1", speed = 2.0, rippleFollowingClips = true)
        val (_, c1) = timeline.findClip("c1")!!
        val (_, c2) = timeline.findClip("c2")!!
        assertEquals(5_000L, c1.timelineDurationMs)
        assertEquals(5_000L, c2.timelineStartMs)

        timeline = TimelineEngine.setClipColorGrade(
            timeline,
            "c1",
            ColorGrade(preset = ColorPreset.CINEMA, contrast = 0.2f),
        )
        timeline = TimelineEngine.setClipTransform(
            timeline,
            "c1",
            Transform2D(scaleX = 1.5f, scaleY = 1.5f, rotationDegrees = 90f, flipHorizontal = true),
        )
        val (_, updatedC1) = timeline.findClip("c1")!!
        assertEquals(ColorPreset.CINEMA, updatedC1.colorGrade.preset)
        assertEquals(90f, updatedC1.transform.rotationDegrees, 0.001f)
        assertEquals(-1.5f, updatedC1.transform.effectiveScaleX, 0.001f)

        val duplicated = TimelineEngine.duplicateClip(timeline, "c1", newClipId = "c1-copy")
        val vClips = duplicated.tracks.first().clips
        assertEquals(3, vClips.size)
        assertEquals("c1-copy", vClips[1].id)
        assertEquals(5_000L, vClips[1].timelineStartMs)
        assertEquals(10_000L, vClips[2].timelineStartMs)
    }
}
