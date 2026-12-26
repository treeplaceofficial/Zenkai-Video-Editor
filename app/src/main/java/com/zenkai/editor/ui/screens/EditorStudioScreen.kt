package com.zenkai.editor.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zenkai.editor.EditorUiState
import com.zenkai.editor.core.preview.PreviewQualityMode
import com.zenkai.editor.core.preview.PreviewState
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.ProjectSettings
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.core.timeline.TransitionType
import com.zenkai.editor.ui.components.KineMasterLandscapeStudio
import com.zenkai.editor.ui.components.StudioBottomDock
import com.zenkai.editor.ui.components.StudioInlineInspector
import com.zenkai.editor.ui.components.StudioInspectorTab
import com.zenkai.editor.ui.components.StudioOrientationMode
import com.zenkai.editor.ui.components.StudioTimelineCanvas
import com.zenkai.editor.ui.components.ZenkaiProExportDialog
import com.zenkai.editor.ui.components.ZenkaiProjectSettingsDialog
import com.zenkai.editor.ui.components.formatTimecodeCentis
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorStudioScreen(
    project: ZenkaiProject,
    uiState: EditorUiState,
    previewState: PreviewState,
    player: ExoPlayer,
    orientationMode: StudioOrientationMode,
    onToggleOrientation: () -> Unit,
    onSelectOrientation: (StudioOrientationMode) -> Unit,
    onUpdateProjectSettings: (ProjectSettings) -> Unit,
    onSetActiveInspector: (StudioInspectorTab) -> Unit,
    onSetTimelineZoom: (Float) -> Unit,
    onToggleTimelineExpanded: () -> Unit,
    onToggleFullscreenPreview: () -> Unit,
    onBack: () -> Unit,
    onImportVideoClick: () -> Unit,
    onImportAudioClick: () -> Unit,
    onAddTextOverlay: (String, Long, Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onSelectPlayheadClip: () -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onTrimClipStart: (String, Long) -> Unit,
    onTrimClipEnd: (String, Long) -> Unit,
    onSetClipSpeed: (Double) -> Unit,
    onSetClipVolume: (Float, Boolean) -> Unit,
    onSetClipAudioFades: (Long, Long) -> Unit,
    onSetClipTransition: (TransitionType, Long) -> Unit,
    onSetClipTransform: (Transform2D) -> Unit,
    onSetClipColorGrade: (ColorGrade) -> Unit,
    onSetAspectRatio: (AspectRatioPreset) -> Unit,
    onDeleteClip: (Boolean) -> Unit,
    onAddMarker: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onQualityModeChange: (PreviewQualityMode) -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
    onResetExport: () -> Unit,
    onClearMessage: () -> Unit,
    hasMediaPermission: Boolean,
    loadMediaThumbnail: suspend (com.zenkai.editor.core.ingest.LocalMediaItem) -> android.graphics.Bitmap?,
    onRequestMediaPermission: () -> Unit,
    onOpenSystemVideoPicker: () -> Unit,
    onOpenSystemAudioPicker: () -> Unit,
    onPickMediaUri: (android.net.Uri) -> Unit,
    onCloseBrowser: () -> Unit,
) {
    var showExportDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearMessage()
    }

    val selectedClip = uiState.selectedClipId?.let { project.timeline.findClip(it)?.second }
    val activeVideoClip = previewState.activeClipId?.let { project.timeline.findClip(it)?.second }
    val activeTextOverlays = project.timeline.activeTextClipsAt(previewState.positionMs)

    val openTransitionForClip: (String) -> Unit = { clipId ->
        onSelectClip(clipId)
        onSetActiveInspector(StudioInspectorTab.TRANSITION)
    }

    val selectCanvasBg: (Long) -> Unit = { argb ->
        onUpdateProjectSettings(project.settings.copy(canvasBackgroundArgb = argb))
    }

    // Fullscreen Preview Overlay
    if (uiState.isFullscreenPreview) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            val transform = activeVideoClip?.transform ?: Transform2D()
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = player
                    }
                },
                update = { it.player = player },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = transform.effectiveScaleX
                        scaleY = transform.effectiveScaleY
                        rotationZ = transform.rotationDegrees
                        alpha = transform.opacity
                    },
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xAA0A0A0C))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatTimecodeCentis(previewState.positionMs)} / ${formatTimecodeCentis(project.timeline.durationMs)}",
                    style = TextStyle(fontSize = 13.sp, fontFeatureSettings = "tnum", color = Color.White),
                )
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (previewState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = onToggleFullscreenPreview, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Fullscreen", tint = Color.White)
                }
            }
        }
        return
    }

    if (isLandscape) {
        Scaffold(
            containerColor = ZenkaiBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            KineMasterLandscapeStudio(
                project = project,
                uiState = uiState,
                previewState = previewState,
                player = player,
                selectedClip = selectedClip,
                activeVideoClip = activeVideoClip,
                activeTextOverlays = activeTextOverlays,
                activeInspector = uiState.activeInspector,
                dpPerSecond = uiState.timelineDpPerSecond,
                isTimelineExpanded = uiState.isTimelineExpanded,
                onBack = onBack,
                onOpenSettings = { showSettingsDialog = true },
                onToggleExpandTimeline = onToggleTimelineExpanded,
                onZoomChange = onSetTimelineZoom,
                onUndo = onUndo,
                onRedo = onRedo,
                onAddMarker = onAddMarker,
                onExportClick = { showExportDialog = true },
                onImportVideoClick = onImportVideoClick,
                onImportAudioClick = onImportAudioClick,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onSelectClip = onSelectClip,
                onTransitionClick = openTransitionForClip,
                onSplitClip = onSplitClip,
                onDuplicateClip = onDuplicateClip,
                onDeleteClip = { onDeleteClip(true) },
                onTrimClipStart = onTrimClipStart,
                onTrimClipEnd = onTrimClipEnd,
                onOpenInspector = onSetActiveInspector,
                onApplySpeed = onSetClipSpeed,
                onApplyVolume = onSetClipVolume,
                onApplyAudioFades = onSetClipAudioFades,
                onApplyTransition = onSetClipTransition,
                onApplyColorGrade = onSetClipColorGrade,
                onApplyTransform = onSetClipTransform,
                onAddText = onAddTextOverlay,
                onSelectAspectRatio = onSetAspectRatio,
                onSelectCanvasBg = selectCanvasBg,
                hasMediaPermission = hasMediaPermission,
                loadMediaThumbnail = loadMediaThumbnail,
                onRequestMediaPermission = onRequestMediaPermission,
                onOpenSystemVideoPicker = onOpenSystemVideoPicker,
                onOpenSystemAudioPicker = onOpenSystemAudioPicker,
                onPickMediaUri = onPickMediaUri,
                onCloseBrowser = onCloseBrowser,
                modifier = Modifier.padding(padding),
            )
        }
    } else {
        val previewWeight = if (uiState.isTimelineExpanded) 0.24f else 0.44f
        val timelineWeight = 1f - previewWeight

        Scaffold(
            containerColor = ZenkaiBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ZenkaiBg),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Text(
                            text = "${project.settings.aspectRatio.label} · ${project.settings.frameRate.toInt()}fps",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSetActiveInspector(StudioInspectorTab.RATIO) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    },
                    actions = {
                        IconButton(onClick = { showSettingsDialog = true }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Project Settings",
                                tint = Color(0xFFD4D4D8),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZenkaiAccent)
                                .clickable { showExportDialog = true }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.FileUpload, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Export", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                // 1. Upper Area: In-App Media/Audio Browser OR Pure Preview Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(previewWeight)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    when (uiState.activeBrowser) {
                        com.zenkai.editor.ui.components.ActiveBrowserMode.MEDIA -> {
                            com.zenkai.editor.ui.components.ZenkaiMediaBrowserPanel(
                                items = uiState.localVisualMedia,
                                hasPermission = hasMediaPermission,
                                loadThumbnail = loadMediaThumbnail,
                                onRequestPermission = onRequestMediaPermission,
                                onOpenSystemPicker = onOpenSystemVideoPicker,
                                onSelectItem = onPickMediaUri,
                                onClose = onCloseBrowser,
                            )
                        }

                        com.zenkai.editor.ui.components.ActiveBrowserMode.AUDIO -> {
                            com.zenkai.editor.ui.components.ZenkaiAudioBrowserPanel(
                                items = uiState.localAudioMedia,
                                hasPermission = hasMediaPermission,
                                onRequestPermission = onRequestMediaPermission,
                                onOpenSystemPicker = onOpenSystemAudioPicker,
                                onSelectAudio = onPickMediaUri,
                                onClose = onCloseBrowser,
                            )
                        }

                        com.zenkai.editor.ui.components.ActiveBrowserMode.NONE -> {
                    val ratio = project.settings.aspectRatio.ratio
                    val transform = activeVideoClip?.transform ?: Transform2D()

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                            .background(Color(project.settings.canvasBackgroundArgb.toInt())),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    this.player = player
                                }
                            },
                            update = { it.player = player },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = transform.effectiveScaleX
                                    scaleY = transform.effectiveScaleY
                                    rotationZ = transform.rotationDegrees
                                    alpha = transform.opacity
                                },
                        )

                        if (activeTextOverlays.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp, start = 12.dp, end = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                activeTextOverlays.forEach { tc ->
                                    val cfg = tc.textOverlay ?: return@forEach
                                    Text(
                                        text = cfg.text,
                                        color = Color(cfg.colorArgb.toInt()),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(cfg.backgroundColorArgb.toInt()))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        if (project.timeline.durationMs == 0L) {
                            Text(
                                text = "Tap Media below to start editing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleFullscreenPreview,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Fullscreen Preview",
                            tint = Color.White,
                        )
                    }
                        }
                    }
                }

                // 2. Control Bar (48dp touch targets): Timecode left, Prev/Play/Next center, Undo/Redo/Expand right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(ZenkaiSurface)
                        .border(0.5.dp, ZenkaiBorder)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${formatTimecodeCentis(previewState.positionMs)} / ${formatTimecodeCentis(project.timeline.durationMs)}",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                            color = Color(0xFFE4E4E7),
                        ),
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSeek(0L) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = Color(0xFFD4D4D8))
                        }
                        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (previewState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (previewState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        IconButton(
                            onClick = { onSeek(project.timeline.durationMs) },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color(0xFFD4D4D8))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onUndo, enabled = uiState.canUndo, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onRedo, enabled = uiState.canRedo, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onToggleTimelineExpanded, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (uiState.isTimelineExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                contentDescription = "Expand Timeline",
                                tint = Color(0xFFD4D4D8),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                // 3. Timeline Area (~34%)
                StudioTimelineCanvas(
                    timeline = project.timeline,
                    positionMs = previewState.positionMs,
                    isPlaying = previewState.isPlaying,
                    selectedClipId = uiState.selectedClipId,
                    clipFilmstrips = uiState.clipFilmstrips,
                    dpPerSecond = uiState.timelineDpPerSecond,
                    onZoomChange = onSetTimelineZoom,
                    onSeek = onSeek,
                    onSelectClip = onSelectClip,
                    onTransitionClick = openTransitionForClip,
                    onTrimClipStart = onTrimClipStart,
                    onTrimClipEnd = onTrimClipEnd,
                    onAddVideoClick = onImportVideoClick,
                    onAddAudioClick = onImportAudioClick,
                    onAddTextClick = { onSetActiveInspector(StudioInspectorTab.ADD_TEXT) },
                    modifier = Modifier.weight(timelineWeight),
                )

                // 4. Contextual Bottom Sheet Inspector
                StudioInlineInspector(
                    tab = uiState.activeInspector,
                    selectedClip = selectedClip,
                    currentAspectRatio = project.settings.aspectRatio,
                    currentCanvasBgArgb = project.settings.canvasBackgroundArgb,
                    onClose = { onSetActiveInspector(StudioInspectorTab.NONE) },
                    onApplySpeed = onSetClipSpeed,
                    onApplyVolume = onSetClipVolume,
                    onApplyAudioFades = onSetClipAudioFades,
                    onApplyTransition = onSetClipTransition,
                    onApplyColorGrade = onSetClipColorGrade,
                    onApplyTransform = onSetClipTransform,
                    onAddText = onAddTextOverlay,
                    onSelectAspectRatio = onSetAspectRatio,
                    onSelectCanvasBg = selectCanvasBg,
                )

                // 5. Strictly Single-Row Contextual Bottom Toolbar
                StudioBottomDock(
                    selectedClip = selectedClip,
                    activeInspector = uiState.activeInspector,
                    onDeselectClip = { onSelectClip(null) },
                    onSelectPlayheadClip = onSelectPlayheadClip,
                    onImportVideo = onImportVideoClick,
                    onImportAudio = onImportAudioClick,
                    onOpenInspector = onSetActiveInspector,
                    onSplit = onSplitClip,
                    onDuplicate = onDuplicateClip,
                    onDelete = { onDeleteClip(true) },
                )
            }
        }
    }

    if (showSettingsDialog) {
        ZenkaiProjectSettingsDialog(
            settings = project.settings,
            orientationMode = orientationMode,
            previewQuality = previewState.qualityMode,
            onDismiss = { showSettingsDialog = false },
            onUpdateSettings = onUpdateProjectSettings,
            onSelectOrientation = onSelectOrientation,
            onSelectPreviewQuality = onQualityModeChange,
        )
    }

    if (showExportDialog) {
        ZenkaiProExportDialog(
            projectName = project.name,
            projectDurationMs = project.timeline.durationMs,
            supports4k = uiState.deviceProfile?.supports4kExport == true,
            status = uiState.exportStatus,
            onDismiss = {
                if (uiState.exportStatus !is ExportStatus.Running) {
                    onResetExport()
                    showExportDialog = false
                }
            },
            onStartExport = onStartExport,
            onCancelExport = onCancelExport,
        )
    }
}
