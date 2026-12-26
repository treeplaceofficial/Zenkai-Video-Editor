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
}
