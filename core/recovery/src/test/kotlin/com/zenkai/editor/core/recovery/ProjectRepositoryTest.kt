package com.zenkai.editor.core.recovery

import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.timeline.TimelineEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProjectRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun atomicSaveAndAutosaveCrashRecoveryWorkCorrectly() {
        val repo = ProjectRepository(tempFolder.newFolder("projects"))
        val initial = ZenkaiProject.createNew(name = "Crash Test", id = "p1", nowMs = 1000L)
        repo.save(initial)
        assertFalse(repo.hasRecoverySnapshot("p1"))

        val edited = initial.copy(name = "Crash Test Edited", updatedAtEpochMs = 2000L)
        repo.saveAutosave(edited)
        assertTrue(repo.hasRecoverySnapshot("p1"))

        val recovered = repo.load("p1", preferAutosave = true)
        assertEquals("Crash Test Edited", recovered?.name)

        val savedOnly = repo.load("p1", preferAutosave = false)
        assertEquals("Crash Test", savedOnly?.name)

        repo.save(edited, clearAutosave = true)
        assertFalse(repo.hasRecoverySnapshot("p1"))
    }

    @Test
    fun integrityValidationFlagsOrphanedClips() {
        val repo = ProjectRepository(tempFolder.newFolder("projects2"))
        val base = ZenkaiProject.createNew(name = "Orphan Check", id = "p2")
        val brokenTimeline = TimelineEngine.appendClip(
            timeline = base.timeline,
            trackId = "video-1",
            assetId = "nonexistent-asset",
            label = "Ghost Clip",
            sourceDurationMs = 5_000L,
            clipId = "ghost-1",
        )
        val report = repo.validateIntegrity(base.copy(timeline = brokenTimeline))
        assertFalse(report.isValid)
        assertEquals(listOf("ghost-1"), report.orphanedClipIds)
    }
}
