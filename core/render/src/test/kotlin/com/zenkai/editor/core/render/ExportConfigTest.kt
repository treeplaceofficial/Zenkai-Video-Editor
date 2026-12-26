package com.zenkai.editor.core.render

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportConfigTest {

    @Test
    fun sanitizedFileNameAppendsMp4AndStripsUnsafeCharacters() {
        val config = ExportConfig(outputName = "PUBG/Final:Cut*2026")
        assertEquals("PUBG_Final_Cut_2026.mp4", config.sanitizedFileName())

        val alreadyMp4 = ExportConfig(outputName = "Highlight.MP4")
        assertEquals("Highlight.MP4", alreadyMp4.sanitizedFileName())
    }
}
