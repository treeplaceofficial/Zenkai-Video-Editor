package com.zenkai.editor.core.project

import com.zenkai.editor.core.media.ColorStandard
import com.zenkai.editor.core.media.MediaInfo
import com.zenkai.editor.core.media.MediaType
import com.zenkai.editor.core.media.VideoTrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectSerializerTest {

    @Test
    fun roundTripSerializationPreservesProjectAndRelink() {
        val asset = MediaAsset(
            id = "a1",
            info = MediaInfo(
                uri = "content://media/external/video/media/42",
                displayName = "PUBG_Match.mp4",
                mediaType = MediaType.VIDEO,
                containerMimeType = "video/mp4",
                durationMs = 120_000L,
                fileSizeBytes = 55_000_000L,
                videoTrack = VideoTrackInfo(
                    mimeType = "video/avc",
                    width = 1920,
                    height = 1080,
                    frameRate = 60.0,
                    colorStandard = ColorStandard.SDR_BT709,
                ),
            ),
            addedAtEpochMs = 1_700_000_000_000L,
        )
        val project = ZenkaiProject.createNew(
            name = "PUBG Montage",
            sourceEcosystemApp = "com.zenkai.recorder",
            id = "proj-1",
            nowMs = 1_700_000_000_000L,
        ).copy(assets = listOf(asset))

        val encoded = ProjectSerializer.encode(project)
        val decoded = ProjectSerializer.decode(encoded)

        assertEquals(project, decoded)

        val missing = decoded.markMissingAssets(emptySet())
        assertTrue(missing.findAsset("a1")!!.isMissing)

        val relinked = missing.relinkAsset("a1", "content://media/external/video/media/99")
        assertFalse(relinked.findAsset("a1")!!.isMissing)
        assertEquals("content://media/external/video/media/99", relinked.findAsset("a1")!!.info.uri)
    }
}
