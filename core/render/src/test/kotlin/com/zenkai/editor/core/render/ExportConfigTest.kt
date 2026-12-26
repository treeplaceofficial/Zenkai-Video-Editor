package com.zenkai.editor.core.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportConfigTest {

    @Test
    fun sanitizedFileNameHandlesVideoAndAudioOnlyExtensions() {
        val config = ExportConfig(outputName = "PUBG/Final:Cut*2026")
        assertEquals("PUBG_Final_Cut_2026.mp4", config.sanitizedFileName())

        val alreadyMp4 = ExportConfig(outputName = "Highlight.MP4")
        assertEquals("Highlight.mp4", alreadyMp4.sanitizedFileName())

        val audioOnly = ExportConfig(outputName = "Voiceover", audioOnly = true)
        assertEquals("Voiceover.m4a", audioOnly.sanitizedFileName())
    }

    @Test
    fun estimatedSizeMbComputesRealisticFileSize() {
        val config = ExportConfig(outputName = "Clip", bitrateMbps = 16)
        // 16.192 Mbps * 20s / 8 = 40.48 MB
        val mb = config.estimatedSizeMb(20_000L)
        assertTrue(mb in 40.0..41.0)
    }
}
