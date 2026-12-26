package com.zenkai.editor.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zenkai.editor.EditorUiState
import com.zenkai.editor.core.preview.PreviewQualityMode
import com.zenkai.editor.core.preview.PreviewState
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportResolution
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.render.ExportVideoCodec
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.formatTimecode
import com.zenkai.editor.ui.components.KineMasterLandscapeStudio
import com.zenkai.editor.ui.components.StudioBottomDock
import com.zenkai.editor.ui.components.StudioInlineInspector
import com.zenkai.editor.ui.components.StudioInspectorTab
import com.zenkai.editor.ui.components.StudioOrientationMode
import com.zenkai.editor.ui.components.StudioTimelineCanvas
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSuccess
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated
import com.zenkai.editor.ui.theme.ZenkaiWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorStudioScreen(
    project: ZenkaiProject,
    uiState: EditorUiState,
    previewState: PreviewState,
    player: ExoPlayer,
    orientationMode: StudioOrientationMode,
    onToggleOrientation: () -> Unit,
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
) {
    var showExportDialog by remember { mutableStateOf(false) }
    var activeInspector by remember { mutableStateOf(StudioInspectorTab.NONE) }
    var dpPerSecond by remember { mutableFloatStateOf(52f) }
    var isTimelineExpanded by remember { mutableStateOf(false) }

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

    LaunchedEffect(selectedClip?.id) {
        if (selectedClip == null &&
            activeInspector in setOf(
                StudioInspectorTab.SPEED,
                StudioInspectorTab.VOLUME,
                StudioInspectorTab.ADJUST,
                StudioInspectorTab.TRANSFORM,
            )
        ) {
            activeInspector = StudioInspectorTab.NONE
        }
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
                activeInspector = activeInspector,
                dpPerSecond = dpPerSecond,
                isTimelineExpanded = isTimelineExpanded,
                orientationMode = orientationMode,
                onBack = onBack,
                onToggleOrientation = onToggleOrientation,
                onToggleExpandTimeline = { isTimelineExpanded = !isTimelineExpanded },
                onZoomIn = { dpPerSecond = (dpPerSecond + 12f).coerceAtMost(110f) },
                onZoomOut = { dpPerSecond = (dpPerSecond - 12f).coerceAtLeast(28f) },
                onUndo = onUndo,
                onRedo = onRedo,
                onAddMarker = onAddMarker,
                onExportClick = { showExportDialog = true },
                onImportVideoClick = onImportVideoClick,
                onImportAudioClick = onImportAudioClick,
                onTogglePlayPause = onTogglePlayPause,
                onSeek = onSeek,
                onSelectClip = onSelectClip,
                onSplitClip = onSplitClip,
                onDuplicateClip = onDuplicateClip,
                onDeleteClip = { onDeleteClip(true) },
                onTrimClipStart = onTrimClipStart,
                onTrimClipEnd = onTrimClipEnd,
                onOpenInspector = { tab ->
                    activeInspector = if (activeInspector == tab) StudioInspectorTab.NONE else tab
                },
                onApplySpeed = onSetClipSpeed,
                onApplyVolume = onSetClipVolume,
                onApplyColorGrade = onSetClipColorGrade,
                onApplyTransform = onSetClipTransform,
                onAddText = onAddTextOverlay,
                onSelectAspectRatio = onSetAspectRatio,
                onQualityModeChange = onQualityModeChange,
                modifier = Modifier.padding(padding),
            )
        }
    } else {
    Scaffold(
        containerColor = ZenkaiBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZenkaiBg),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = "${project.settings.aspectRatio.label} • ${project.settings.frameRate.toInt()}fps",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD4D4D8),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ZenkaiSurfaceElevated)
                                .clickable { activeInspector = StudioInspectorTab.RATIO }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleOrientation) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = "Rotate Studio (${orientationMode.shortLabel})",
                            tint = Color(0xFFD4D4D8),
                        )
                    }
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(end = 10.dp).height(34.dp),
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", fontSize = 12.sp)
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
            // 1. Full-Bleed Preview Stage with Selected Aspect Ratio Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = project.settings.aspectRatio.ratio
                val transform = activeVideoClip?.transform ?: Transform2D()

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF050506)),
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
                            text = "Tap + Media to start editing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 2. Compact VN / CapCut Transport Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(ZenkaiSurface)
                    .border(0.5.dp, ZenkaiBorder)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatTimecode(previewState.positionMs)} / ${formatTimecode(project.timeline.durationMs)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFFE4E4E7),
                )

                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (previewState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (previewState.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = onUndo, enabled = uiState.canUndo, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRedo, enabled = uiState.canRedo, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { dpPerSecond = (dpPerSecond - 12f).coerceAtLeast(28f) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = { dpPerSecond = (dpPerSecond + 12f).coerceAtMost(110f) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(16.dp))
                    }
                    val nextQuality = when (previewState.qualityMode) {
                        PreviewQualityMode.AUTO -> PreviewQualityMode.SMOOTH
                        PreviewQualityMode.SMOOTH -> PreviewQualityMode.SHARP
                        PreviewQualityMode.SHARP -> PreviewQualityMode.AUTO
                    }
                    Text(
                        text = previewState.qualityMode.name,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ZenkaiAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF2C1717))
                            .clickable { onQualityModeChange(nextQuality) }
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            // 3. Multi-Track Center-Playhead Timeline Canvas (VN / CapCut / KineMaster)
            StudioTimelineCanvas(
                timeline = project.timeline,
                positionMs = previewState.positionMs,
                isPlaying = previewState.isPlaying,
                selectedClipId = uiState.selectedClipId,
                clipFilmstrips = uiState.clipFilmstrips,
                dpPerSecond = dpPerSecond,
                onSeek = onSeek,
                onSelectClip = onSelectClip,
                onTrimClipStart = onTrimClipStart,
                onTrimClipEnd = onTrimClipEnd,
                onAddVideoClick = onImportVideoClick,
                onAddAudioClick = onImportAudioClick,
                onAddTextClick = { activeInspector = StudioInspectorTab.ADD_TEXT },
                modifier = Modifier.weight(0.54f),
            )

            // 4. Inline Docked Inspector (keeps preview visible above!)
            StudioInlineInspector(
                tab = activeInspector,
                selectedClip = selectedClip,
                currentAspectRatio = project.settings.aspectRatio,
                onClose = { activeInspector = StudioInspectorTab.NONE },
                onApplySpeed = onSetClipSpeed,
                onApplyVolume = onSetClipVolume,
                onApplyColorGrade = onSetClipColorGrade,
                onApplyTransform = onSetClipTransform,
                onAddText = onAddTextOverlay,
                onSelectAspectRatio = onSetAspectRatio,
            )

            // 5. Contextual CapCut / VN Bottom Icon Dock
            StudioBottomDock(
                selectedClip = selectedClip,
                activeInspector = activeInspector,
                onDeselectClip = {
                    activeInspector = StudioInspectorTab.NONE
                    onSelectClip(null)
                },
                onSelectPlayheadClip = onSelectPlayheadClip,
                onImportVideo = onImportVideoClick,
                onImportAudio = onImportAudioClick,
                onOpenInspector = { tab ->
                    activeInspector = if (activeInspector == tab) StudioInspectorTab.NONE else tab
                },
                onSplit = onSplitClip,
                onDuplicate = onDuplicateClip,
                onDelete = { onDeleteClip(true) },
                onAddMarker = onAddMarker,
            )
        }
    }
    }

    if (showExportDialog) {
        ExportStudioDialog(
            projectName = project.name,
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

@Composable
private fun ExportStudioDialog(
    projectName: String,
    supports4k: Boolean,
    status: ExportStatus,
    onDismiss: () -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
) {
    var fileName by remember { mutableStateOf(projectName) }
    var resolution by remember { mutableStateOf(ExportResolution.FHD_1080P) }
    var codec by remember { mutableStateOf(ExportVideoCodec.H264) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Export Studio (Original Sources)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (status) {
                    ExportStatus.Idle -> {
                        OutlinedTextField(
                            value = fileName,
                            onValueChange = { fileName = it },
                            label = { Text("Output filename (.mp4)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Resolution", style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            ExportResolution.entries.forEach { res ->
                                FilterChip(
                                    selected = resolution == res,
                                    onClick = { resolution = res },
                                    label = { Text(res.label) },
                                )
                            }
                        }
                        if (resolution == ExportResolution.UHD_4K && !supports4k) {
                            Text(
                                text = "Hardware 4K encoder was not detected on this device; export may fail or fall back.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZenkaiWarning,
                            )
                        }
                        Text("Video Codec", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportVideoCodec.entries.forEach { c ->
                                FilterChip(
                                    selected = codec == c,
                                    onClick = { codec = c },
                                    label = { Text(c.label) },
                                )
                            }
                        }
                    }

                    is ExportStatus.Running -> {
                        Text("Rendering from original sources… ${status.progressPercent}%")
                        LinearProgressIndicator(
                            progress = { status.progressPercent / 100f },
                            color = ZenkaiAccent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is ExportStatus.Completed -> {
                        Text(
                            text = "Export Verified & Saved",
                            color = ZenkaiSuccess,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "File: Movies/Zenkai/${status.displayName}\nDuration: ${formatTimecode(status.verification.durationMs)}\nTracks: Video=${status.verification.hasVideoTrack}, Audio=${status.verification.hasAudioTrack}\nSize: ${status.verification.fileSizeBytes / 1024} KB",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    is ExportStatus.Failed -> {
                        Text(
                            text = "Export Failed",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(text = status.reason, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            when (status) {
                ExportStatus.Idle -> {
                    Button(
                        onClick = {
                            onStartExport(
                                ExportConfig(
                                    outputName = fileName,
                                    resolution = resolution,
                                    codec = codec,
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) {
                        Text("Start Export")
                    }
                }

                is ExportStatus.Running -> {
                    OutlinedButton(onClick = onCancelExport) { Text("Cancel Export") }
                }

                is ExportStatus.Completed, is ExportStatus.Failed -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) {
                        Text("Done")
                    }
                }
            }
        },
        dismissButton = {
            if (status is ExportStatus.Idle) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}
