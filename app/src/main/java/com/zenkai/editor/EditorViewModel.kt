package com.zenkai.editor

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zenkai.editor.core.decode.MediaDecodeEngine
import com.zenkai.editor.core.ingest.AndroidMediaImporter
import com.zenkai.editor.core.media.MediaType
import com.zenkai.editor.core.preview.PreviewQualityMode
import com.zenkai.editor.core.preview.PreviewState
import com.zenkai.editor.core.preview.TimelinePreviewEngine
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.MediaAsset
import com.zenkai.editor.core.project.ProjectSettings
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.recovery.ProjectRepository
import com.zenkai.editor.core.recovery.ProjectSummary
import com.zenkai.editor.core.render.AndroidRenderEngine
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.EditHistory
import com.zenkai.editor.core.timeline.TextOverlayConfig
import com.zenkai.editor.core.timeline.TimelineEngine
import com.zenkai.editor.core.timeline.TrackType
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.integrations.zenkai.IncomingMediaHandoff
import com.zenkai.editor.platform.android.DeviceCapabilityProfile
import com.zenkai.editor.platform.android.DeviceCapabilityProfiler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

import com.zenkai.editor.core.ingest.LocalMediaItem
import com.zenkai.editor.core.ingest.LocalMediaLibrary
import com.zenkai.editor.ui.components.ActiveBrowserMode
import com.zenkai.editor.ui.components.StudioInspectorTab
import com.zenkai.editor.ui.components.StudioOrientationMode

data class EditorUiState(
    val projects: List<ProjectSummary> = emptyList(),
    val activeProject: ZenkaiProject? = null,
    val selectedClipId: String? = null,
    val clipFilmstrips: Map<String, List<Bitmap>> = emptyMap(),
    val activeInspector: StudioInspectorTab = StudioInspectorTab.NONE,
    val activeBrowser: ActiveBrowserMode = ActiveBrowserMode.NONE,
    val localVisualMedia: List<LocalMediaItem> = emptyList(),
    val localAudioMedia: List<LocalMediaItem> = emptyList(),
    val timelineDpPerSecond: Float = 52f,
    val isTimelineExpanded: Boolean = false,
    val isFullscreenPreview: Boolean = false,
    val orientationMode: StudioOrientationMode = StudioOrientationMode.AUTO,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val deviceProfile: DeviceCapabilityProfile? = null,
    val exportStatus: ExportStatus = ExportStatus.Idle,
    val statusMessage: String? = null,
    val isImporting: Boolean = false,
    val pendingRecoveryProjectId: String? = null,
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(File(application.filesDir, "zenkai_projects"))
    private val importer = AndroidMediaImporter(application)
    val mediaLibrary = LocalMediaLibrary(application)
    val previewEngine = TimelinePreviewEngine(application)
    private val renderEngine = AndroidRenderEngine(application)

    private var history: EditHistory<ZenkaiProject>? = null

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()
    val previewState: StateFlow<PreviewState> = previewEngine.state

    init {
        viewModelScope.launch {
            val profile = withContext(Dispatchers.Default) {
                DeviceCapabilityProfiler.probe(getApplication())
            }
            previewEngine.setQualityMode(PreviewQualityMode.AUTO, profile.recommendedPreviewHeight)
            val projects = withContext(Dispatchers.IO) { repository.listProjects() }
            _uiState.update { it.copy(deviceProfile = profile, projects = projects) }
        }

        viewModelScope.launch {
            while (isActive) {
                if (previewEngine.player.isPlaying) {
                    previewEngine.updatePosition()
                }
                delay(60L)
            }
        }
    }

    fun createProject(name: String, settings: ProjectSettings, sourceApp: String? = null) {
        val project = ZenkaiProject.createNew(name = name, settings = settings, sourceEcosystemApp = sourceApp)
        viewModelScope.launch(Dispatchers.IO) {
            repository.save(project)
            val list = repository.listProjects()
            withContext(Dispatchers.Main) {
                openLoadedProject(project, list)
            }
        }
    }

    fun openProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.hasRecoverySnapshot(projectId)) {
                _uiState.update { it.copy(pendingRecoveryProjectId = projectId) }
                return@launch
            }
            val loaded = repository.load(projectId, preferAutosave = false) ?: return@launch
            val checked = verifyAssetAvailability(loaded)
            withContext(Dispatchers.Main) {
                openLoadedProject(checked, _uiState.value.projects)
            }
        }
    }

    fun resolveRecovery(projectId: String, recoverAutosave: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.load(projectId, preferAutosave = recoverAutosave)
            if (!recoverAutosave) {
                repository.discardAutosave(projectId)
            }
            val list = repository.listProjects()
            if (loaded != null) {
                val checked = verifyAssetAvailability(loaded)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(pendingRecoveryProjectId = null) }
                    openLoadedProject(checked, list)
                }
            } else {
                _uiState.update { it.copy(pendingRecoveryProjectId = null, projects = list) }
            }
        }
    }

    fun closeActiveProject() {
        previewEngine.pause()
        val current = _uiState.value.activeProject
        if (current != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.save(current, clearAutosave = true)
                val list = repository.listProjects()
                _uiState.update {
                    it.copy(
                        activeProject = null,
                        selectedClipId = null,
                        clipFilmstrips = emptyMap(),
                        projects = list,
                        exportStatus = ExportStatus.Idle,
                    )
                }
            }
        } else {
            _uiState.update { it.copy(activeProject = null, selectedClipId = null, clipFilmstrips = emptyMap()) }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProject(projectId)
            val list = repository.listProjects()
            _uiState.update { it.copy(projects = list) }
        }
    }

    fun handleEcosystemHandoff(handoff: IncomingMediaHandoff) {
        val suggested = handoff.suggestedProjectName ?: "Zenkai Edit"
        val project = ZenkaiProject.createNew(
            name = suggested,
            sourceEcosystemApp = handoff.sourceApp,
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.save(project)
            val list = repository.listProjects()
            withContext(Dispatchers.Main) {
                openLoadedProject(project, list)
                importMediaUris(handoff.uris)
            }
        }
    }

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val baseProject = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, statusMessage = null) }
            var working = baseProject
            var importedCount = 0
            var lastError: String? = null

            for (uri in uris) {
                val result = importer.inspect(uri)
                result.onSuccess { info ->
                    val asset = MediaAsset(
                        id = UUID.randomUUID().toString(),
                        info = info,
                        addedAtEpochMs = System.currentTimeMillis(),
                    )
                    val targetTrackType = when (info.mediaType) {
                        MediaType.AUDIO -> TrackType.AUDIO
                        MediaType.IMAGE -> TrackType.VIDEO
                        else -> TrackType.VIDEO
                    }
                    val targetTrack = working.timeline.tracks.firstOrNull { it.type == targetTrackType }
                        ?: run {
                            val updatedTimeline = TimelineEngine.addTrack(working.timeline, targetTrackType)
                            working = working.copy(timeline = updatedTimeline)
                            working.timeline.tracks.last()
                        }
                    val updatedTimeline = TimelineEngine.appendClip(
                        timeline = working.timeline,
                        trackId = targetTrack.id,
                        assetId = asset.id,
                        label = info.displayName,
                        sourceDurationMs = info.durationMs,
                    )
                    working = working.copy(
                        assets = working.assets + asset,
                        timeline = updatedTimeline,
                        updatedAtEpochMs = System.currentTimeMillis(),
                    )
                    importedCount++
                }.onFailure { err ->
                    lastError = err.localizedMessage ?: "Failed to inspect selected media."
                }
            }

            if (importedCount > 0) {
                commitEdit(working, reloadPreview = true)
                loadMissingThumbnails(working)
            }
            _uiState.update {
                it.copy(
                    isImporting = false,
                    statusMessage = lastError ?: if (importedCount > 0) "Imported $importedCount file(s)" else null,
                )
            }
        }
    }

    fun selectClip(clipId: String?) {
        _uiState.update { state ->
            val resetInspector = if (clipId == null &&
                state.activeInspector in setOf(
                    StudioInspectorTab.SPEED,
                    StudioInspectorTab.VOLUME,
                    StudioInspectorTab.ADJUST,
                    StudioInspectorTab.TRANSFORM,
                    StudioInspectorTab.TRANSITION,
                    StudioInspectorTab.BLUR_MASK,
                )
            ) {
                StudioInspectorTab.NONE
            } else {
                state.activeInspector
            }
            state.copy(selectedClipId = clipId, activeInspector = resetInspector)
        }
    }

    fun setActiveInspector(tab: StudioInspectorTab) {
        _uiState.update { state ->
            val next = if (state.activeInspector == tab) StudioInspectorTab.NONE else tab
            state.copy(activeInspector = next)
        }
    }

    fun openBrowser(mode: ActiveBrowserMode) {
        _uiState.update {
            it.copy(
                activeBrowser = mode,
                activeInspector = StudioInspectorTab.NONE,
            )
        }
        if (mode != ActiveBrowserMode.NONE) {
            refreshMediaLibrary()
        }
    }

    fun closeBrowser() {
        _uiState.update { it.copy(activeBrowser = ActiveBrowserMode.NONE) }
    }

    fun refreshMediaLibrary() {
        viewModelScope.launch {
            val visual = mediaLibrary.loadVisualMedia()
            val audio = mediaLibrary.loadAudioMedia()
            _uiState.update { it.copy(localVisualMedia = visual, localAudioMedia = audio) }
        }
    }

    fun setTimelineZoom(dpPerSecond: Float) {
        _uiState.update { it.copy(timelineDpPerSecond = dpPerSecond.coerceIn(24f, 130f)) }
    }

    fun toggleTimelineExpanded() {
        _uiState.update { it.copy(isTimelineExpanded = !it.isTimelineExpanded) }
    }

    fun toggleFullscreenPreview() {
        _uiState.update { it.copy(isFullscreenPreview = !it.isFullscreenPreview) }
    }

    fun setOrientationMode(mode: StudioOrientationMode) {
        _uiState.update { it.copy(orientationMode = mode) }
    }

    fun cycleOrientationMode(): StudioOrientationMode {
        val next = when (_uiState.value.orientationMode) {
            StudioOrientationMode.AUTO -> StudioOrientationMode.LANDSCAPE
            StudioOrientationMode.LANDSCAPE -> StudioOrientationMode.PORTRAIT
            StudioOrientationMode.PORTRAIT -> StudioOrientationMode.AUTO
        }
        _uiState.update { it.copy(orientationMode = next) }
        return next
    }

    fun selectClipAtPlayhead() {
        val current = _uiState.value.activeProject ?: return
        val pos = previewState.value.positionMs
        val primary = current.timeline.tracks.firstOrNull { it.type == TrackType.VIDEO }
        val clip = primary?.clips?.firstOrNull { pos in it.timelineStartMs..it.timelineEndMs }
            ?: primary?.clips?.firstOrNull()
        _uiState.update { it.copy(selectedClipId = clip?.id) }
    }

    fun setAspectRatio(aspectRatio: AspectRatioPreset) {
        val current = _uiState.value.activeProject ?: return
        updateProjectSettings(
            current.settings.copy(
                width = aspectRatio.width,
                height = aspectRatio.height,
                aspectRatio = aspectRatio,
            ),
        )
    }

    fun updateProjectSettings(newSettings: ProjectSettings) {
        val current = _uiState.value.activeProject ?: return
        val updated = current.copy(
            settings = newSettings,
            timeline = current.timeline.copy(frameRate = newSettings.frameRate),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        commitEdit(updated, reloadPreview = false)
    }

    fun setSelectedClipTransition(
        transition: com.zenkai.editor.core.timeline.TransitionType,
        durationMs: Long = 500L,
    ) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipTransition(current.timeline, clipId, transition, durationMs)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
        _uiState.update { it.copy(statusMessage = "Transition: ${transition.label}") }
    }

    fun setSelectedClipAudioFades(fadeInMs: Long, fadeOutMs: Long) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipAudioFades(current.timeline, clipId, fadeInMs, fadeOutMs)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
    }

    fun duplicateSelectedClip() {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        runCatching {
            TimelineEngine.duplicateClip(current.timeline, clipId)
        }.onSuccess { updatedTimeline ->
            val next = current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis())
            commitEdit(next, reloadPreview = true)
            loadMissingThumbnails(next)
            _uiState.update { it.copy(statusMessage = "Clip duplicated") }
        }
    }

    fun addTrack(type: TrackType) {
        val current = _uiState.value.activeProject ?: return
        val updated = current.copy(
            timeline = TimelineEngine.addTrack(current.timeline, type),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        commitEdit(updated, reloadPreview = false)
    }

    fun addTextOverlayAtPlayhead(text: String, durationMs: Long = 3_000L, colorArgb: Long = 0xFFFFFFFFL) {
        val current = _uiState.value.activeProject ?: return
        val pos = previewState.value.positionMs
        runCatching {
            TimelineEngine.addTextClip(
                timeline = current.timeline,
                text = text,
                startMs = pos,
                durationMs = durationMs,
                colorArgb = colorArgb,
            )
        }.onSuccess { updatedTimeline ->
            commitEdit(
                current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
                reloadPreview = false,
            )
            _uiState.update { it.copy(statusMessage = "Text overlay added at ${formatTimecode(pos)}") }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message) }
        }
    }

    fun updateSelectedTextOverlay(config: TextOverlayConfig) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.updateTextClip(current.timeline, clipId, config)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
    }

    fun splitSelectedClipAtPlayhead() {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: previewState.value.activeClipId ?: return
        val playheadMs = previewState.value.positionMs
        runCatching {
            TimelineEngine.splitClip(current.timeline, clipId, playheadMs)
        }.onSuccess { updatedTimeline ->
            val next = current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis())
            commitEdit(next, reloadPreview = true)
            loadMissingThumbnails(next)
            _uiState.update { it.copy(statusMessage = "Clip split at ${formatTimecode(playheadMs)}") }
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message ?: "Move playhead inside the clip to split.") }
        }
    }

    fun trimClip(clipId: String, deltaStartMs: Long = 0L, deltaEndMs: Long = 0L) {
        val current = _uiState.value.activeProject ?: return
        val (_, clip) = current.timeline.findClip(clipId) ?: return
        val maxDuration = if (clip.isTextClip) {
            60_000L
        } else {
            current.findAsset(clip.assetId)?.info?.durationMs ?: return
        }
        runCatching {
            TimelineEngine.trimClip(
                timeline = current.timeline,
                clipId = clipId,
                newSourceStartMs = clip.sourceStartMs + deltaStartMs,
                newSourceEndMs = clip.sourceEndMs + deltaEndMs,
                maxAssetDurationMs = maxDuration,
                rippleFollowingClips = true,
            )
        }.onSuccess { updatedTimeline ->
            commitEdit(
                current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
                reloadPreview = !clip.isTextClip,
            )
        }.onFailure { err ->
            _uiState.update { it.copy(statusMessage = err.message) }
        }
    }

    fun setSelectedClipSpeed(speed: Double) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipSpeed(current.timeline, clipId, speed)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = true,
        )
    }

    fun setSelectedClipVolume(volume: Float, isMuted: Boolean = false) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipVolume(current.timeline, clipId, volume, isMuted)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
        previewEngine.updatePosition()
    }

    fun toggleMuteSelectedClip() {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val (_, clip) = current.timeline.findClip(clipId) ?: return
        setSelectedClipVolume(clip.volume, !clip.isMuted)
    }

    fun setSelectedClipTransform(transform: Transform2D) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipTransform(current.timeline, clipId, transform)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
    }

    fun setSelectedClipColorGrade(colorGrade: ColorGrade) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val updatedTimeline = TimelineEngine.setClipColorGrade(current.timeline, clipId, colorGrade)
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
    }

    fun deleteSelectedClip(ripple: Boolean) {
        val current = _uiState.value.activeProject ?: return
        val clipId = _uiState.value.selectedClipId ?: return
        val (_, clip) = current.timeline.findClip(clipId) ?: return
        runCatching {
            TimelineEngine.deleteClip(current.timeline, clipId, ripple = ripple)
        }.onSuccess { updatedTimeline ->
            _uiState.update { it.copy(selectedClipId = null) }
            commitEdit(
                current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
                reloadPreview = !clip.isTextClip,
            )
        }
    }

    fun addMarkerAtPlayhead() {
        val current = _uiState.value.activeProject ?: return
        val pos = previewState.value.positionMs
        val updatedTimeline = TimelineEngine.addMarker(
            timeline = current.timeline,
            timeMs = pos,
            label = "M${current.timeline.markers.size + 1}",
        )
        commitEdit(
            current.copy(timeline = updatedTimeline, updatedAtEpochMs = System.currentTimeMillis()),
            reloadPreview = false,
        )
    }

    fun undo() {
        val prev = history?.undo() ?: return
        applyRestoredState(prev)
    }

    fun redo() {
        val next = history?.redo() ?: return
        applyRestoredState(next)
    }

    fun setPreviewQuality(mode: PreviewQualityMode) {
        val recommended = _uiState.value.deviceProfile?.recommendedPreviewHeight ?: 720
        previewEngine.setQualityMode(mode, recommended)
    }

    fun startExport(config: ExportConfig) {
        val project = _uiState.value.activeProject ?: return
        previewEngine.pause()
        renderEngine.startExport(project, config) { status ->
            _uiState.update { it.copy(exportStatus = status) }
        }
    }

    fun cancelExport() {
        renderEngine.cancelExport()
        _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
    }

    fun resetExportStatus() {
        _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun openLoadedProject(project: ZenkaiProject, projects: List<ProjectSummary>) {
        history = EditHistory(project)
        previewEngine.loadProject(project)
        _uiState.update {
            it.copy(
                activeProject = project,
                projects = projects,
                selectedClipId = null,
                clipFilmstrips = emptyMap(),
                canUndo = false,
                canRedo = false,
                exportStatus = ExportStatus.Idle,
            )
        }
        loadMissingThumbnails(project)
    }

    private fun loadMissingThumbnails(project: ZenkaiProject) {
        val existing = _uiState.value.clipFilmstrips.keys
        val videoClips = project.timeline.tracks
            .filter { it.type == TrackType.VIDEO }
            .flatMap { it.clips }
            .filter { it.id !in existing }
        if (videoClips.isEmpty()) return

        viewModelScope.launch {
            for (clip in videoClips) {
                val asset = project.findAsset(clip.assetId) ?: continue
                if (asset.isMissing || !asset.info.hasVideo) continue
                val uri = Uri.parse(asset.info.uri)
                val dur = (clip.sourceEndMs - clip.sourceStartMs).coerceAtLeast(1L)
                val sampleTimes = listOf(
                    clip.sourceStartMs,
                    clip.sourceStartMs + dur / 2L,
                    (clip.sourceEndMs - 100L).coerceAtLeast(clip.sourceStartMs),
                )
                val frames = sampleTimes.mapNotNull { t ->
                    MediaDecodeEngine.extractThumbnail(
                        context = getApplication(),
                        uri = uri,
                        timeMs = t,
                        maxWidth = 160,
                        maxHeight = 96,
                    )
                }
                if (frames.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(clipFilmstrips = state.clipFilmstrips + (clip.id to frames))
                    }
                }
            }
        }
    }

    private fun commitEdit(nextProject: ZenkaiProject, reloadPreview: Boolean) {
        history?.push(nextProject)
        if (reloadPreview) {
            previewEngine.loadProject(nextProject)
        }
        _uiState.update {
            it.copy(
                activeProject = nextProject,
                canUndo = history?.canUndo == true,
                canRedo = history?.canRedo == true,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveAutosave(nextProject)
        }
    }

    private fun applyRestoredState(project: ZenkaiProject) {
        previewEngine.loadProject(project)
        _uiState.update {
            it.copy(
                activeProject = project,
                canUndo = history?.canUndo == true,
                canRedo = history?.canRedo == true,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveAutosave(project)
        }
    }

    private fun verifyAssetAvailability(project: ZenkaiProject): ZenkaiProject {
        val reachable = project.assets
            .filter { importer.isUriAccessible(it.info.uri) }
            .map { it.info.uri }
            .toSet()
        return project.markMissingAssets(reachable)
    }

    override fun onCleared() {
        renderEngine.cancelExport()
        previewEngine.release()
        super.onCleared()
    }
}

fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}
