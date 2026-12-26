package com.zenkai.editor.core.recovery

import com.zenkai.editor.core.project.ProjectSerializer
import com.zenkai.editor.core.project.ZenkaiProject
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class ProjectSummary(
    val id: String,
    val name: String,
    val updatedAtEpochMs: Long,
    val durationMs: Long,
    val clipCount: Int,
    val hasAutosaveRecovery: Boolean,
)

data class ProjectIntegrityReport(
    val projectId: String,
    val isValid: Boolean,
    val orphanedClipIds: List<String>,
    val missingAssetIds: List<String>,
    val warnings: List<String>,
)

/**
 * Atomic project persistence and crash-recovery manager.
 * Guarantees that interrupted writes never corrupt the last known-good project file.
 */
class ProjectRepository(private val projectsRootDir: File) {

    init {
        projectsRootDir.mkdirs()
    }

    fun projectDir(projectId: String): File = File(projectsRootDir, sanitizeId(projectId))

    fun projectFile(projectId: String): File = File(projectDir(projectId), "project.zenkai.json")

    fun autosaveFile(projectId: String): File = File(projectDir(projectId), "autosave.zenkai.json")

    fun save(project: ZenkaiProject, clearAutosave: Boolean = true) {
        val dir = projectDir(project.id).apply { mkdirs() }
        val payload = ProjectSerializer.encode(project)
        atomicWrite(File(dir, "project.zenkai.json"), payload)
        if (clearAutosave) {
            autosaveFile(project.id).delete()
        }
    }

    fun saveAutosave(project: ZenkaiProject) {
        val dir = projectDir(project.id).apply { mkdirs() }
        val payload = ProjectSerializer.encode(project)
        atomicWrite(File(dir, "autosave.zenkai.json"), payload)
    }

    fun hasRecoverySnapshot(projectId: String): Boolean {
        val autosave = autosaveFile(projectId)
        val saved = projectFile(projectId)
        if (!autosave.exists()) return false
        if (!saved.exists()) return true
        return autosave.lastModified() >= saved.lastModified()
    }

    fun load(projectId: String, preferAutosave: Boolean = false): ZenkaiProject? {
        val target = if (preferAutosave && autosaveFile(projectId).exists()) {
            autosaveFile(projectId)
        } else {
            projectFile(projectId)
        }
        if (!target.exists()) return null
        return runCatching { ProjectSerializer.decode(target.readText(Charsets.UTF_8)) }.getOrNull()
    }

    fun discardAutosave(projectId: String) {
        autosaveFile(projectId).delete()
    }

    fun deleteProject(projectId: String): Boolean = projectDir(projectId).deleteRecursively()

    fun listProjects(): List<ProjectSummary> {
        val dirs = projectsRootDir.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        return dirs.mapNotNull { dir ->
            val primary = File(dir, "project.zenkai.json")
            val autosave = File(dir, "autosave.zenkai.json")
            val readable = when {
                primary.exists() -> primary
                autosave.exists() -> autosave
                else -> return@mapNotNull null
            }
            val project = runCatching {
                ProjectSerializer.decode(readable.readText(Charsets.UTF_8))
            }.getOrNull() ?: return@mapNotNull null

            val clipCount = project.timeline.tracks.sumOf { it.clips.size }
            ProjectSummary(
                id = project.id,
                name = project.name,
                updatedAtEpochMs = project.updatedAtEpochMs,
                durationMs = project.timeline.durationMs,
                clipCount = clipCount,
                hasAutosaveRecovery = hasRecoverySnapshot(project.id),
            )
        }.sortedByDescending { it.updatedAtEpochMs }
    }

    fun validateIntegrity(project: ZenkaiProject): ProjectIntegrityReport {
        val assetIds = project.assets.map { it.id }.toSet()
        val orphanedClips = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        for (track in project.timeline.tracks) {
            for (clip in track.clips) {
                if (!clip.isTextClip && clip.assetId !in assetIds) {
                    orphanedClips += clip.id
                    warnings += "Clip '${clip.label}' references missing assetId=${clip.assetId}"
                }
            }
        }
        val missingAssets = project.assets.filter { it.isMissing }.map { it.id }
        if (missingAssets.isNotEmpty()) {
            warnings += "${missingAssets.size} media asset(s) need relinking"
        }

        return ProjectIntegrityReport(
            projectId = project.id,
            isValid = orphanedClips.isEmpty() && missingAssets.isEmpty(),
            orphanedClipIds = orphanedClips,
            missingAssetIds = missingAssets,
            warnings = warnings,
        )
    }

    private fun atomicWrite(target: File, content: String) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(temp).use { fos ->
            fos.write(content.toByteArray(Charsets.UTF_8))
            fos.flush()
            fos.fd.sync()
        }
        try {
            Files.move(
                temp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun sanitizeId(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "project" }
}
