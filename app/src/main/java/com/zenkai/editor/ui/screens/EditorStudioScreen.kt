package com.zenkai.editor.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zenkai.editor.EditorUiState
import com.zenkai.editor.core.preview.PreviewQualityMode
import com.zenkai.editor.core.preview.PreviewState
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportResolution
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.render.ExportVideoCodec
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.TimelineTrack
import com.zenkai.editor.core.timeline.TrackType
import com.zenkai.editor.formatTimecode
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
    onBack: () -> Unit,
    onImportClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onSplitClip: () -> Unit,
    onTrimStart: (Long) -> Unit,
    onTrimEnd: (Long) -> Unit,
    onToggleMuteClip: () -> Unit,
    onDeleteClip: (Boolean) -> Unit,
    onAddMarker: () -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onQualityModeChange: (PreviewQualityMode) -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
    onResetExport: () -> Unit,
    onClearMessage: () -> Unit,
) {
    var showExportDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearMessage()
    }

    val selectedClip = uiState.selectedClipId?.let { project.timeline.findClip(it)?.second }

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
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${project.settings.width}x${project.settings.height} • ${project.settings.frameRate.toInt()} fps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onUndo, enabled = uiState.canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = uiState.canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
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
            // 1. Preview Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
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
                    modifier = Modifier.fillMaxSize(),
                )
                if (project.timeline.durationMs == 0L) {
                    Text(
                        text = "Import video or audio to start editing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. Transport & Preview Quality Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZenkaiSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            imageVector = if (previewState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (previewState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = "${formatTimecode(previewState.positionMs)} / ${formatTimecode(project.timeline.durationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PreviewQualityMode.entries.forEach { mode ->
                        val active = previewState.qualityMode == mode
                        Text(
                            text = mode.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ZenkaiAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Color(0xFF2C1717) else ZenkaiSurfaceElevated)
                                .clickable { onQualityModeChange(mode) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // 3. Playhead Scrubber
            if (project.timeline.durationMs > 0L) {
                Slider(
                    value = previewState.positionMs.toFloat().coerceIn(0f, project.timeline.durationMs.toFloat()),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..project.timeline.durationMs.toFloat().coerceAtLeast(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = ZenkaiAccent,
                        activeTrackColor = ZenkaiAccent,
                        inactiveTrackColor = ZenkaiBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
            }

            // 4. Multi-track Timeline Canvas
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TIMELINE (${project.timeline.tracks.size} tracks • ${project.timeline.markers.size} markers)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onAddMarker) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Marker")
                        }
                        TextButton(onClick = { onAddTrack(TrackType.VIDEO) }) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ Track")
                        }
                    }
                }

                project.timeline.tracks.forEach { track ->
                    TimelineTrackRow(
                        track = track,
                        selectedClipId = uiState.selectedClipId,
                        onSelectClip = onSelectClip,
                    )
                }
            }

            // 5. Contextual Bottom Studio Toolbar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZenkaiSurface)
                    .border(1.dp, ZenkaiBorder)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedClip != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onSplitClip) {
                            Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Split")
                        }
                        OutlinedButton(onClick = { onTrimStart(500L) }) {
                            Text("Trim In +0.5s")
                        }
                        OutlinedButton(onClick = { onTrimEnd(-500L) }) {
                            Text("Trim Out -0.5s")
                        }
                        OutlinedButton(onClick = onToggleMuteClip) {
                            Icon(
                                imageVector = if (selectedClip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (selectedClip.isMuted) "Unmute" else "Mute")
                        }
                        OutlinedButton(onClick = { onDeleteClip(true) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ripple Del")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onImportClick,
                        enabled = !uiState.isImporting,
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.isImporting) "Importing..." else "Import Media")
                    }
                    Text(
                        text = if (selectedClip != null) {
                            "Selected: ${selectedClip.label} (${formatTimecode(selectedClip.timelineDurationMs)})"
                        } else {
                            "Non-destructive • Autosave ON"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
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
private fun TimelineTrackRow(
    track: TimelineTrack,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(10.dp))
            .padding(8.dp),
    ) {
        Text(
            text = "${track.name} • ${track.type.name}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        if (track.clips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ZenkaiSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Empty track",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                track.clips.forEach { clip ->
                    TimelineClipBlock(
                        clip = clip,
                        isSelected = clip.id == selectedClipId,
                        onClick = { onSelectClip(if (clip.id == selectedClipId) null else clip.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineClipBlock(
    clip: TimelineClip,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val widthDp = ((clip.timelineDurationMs / 1000f) * 28f).coerceIn(88f, 320f).dp
    val borderColor = if (isSelected) ZenkaiAccent else ZenkaiBorder
    val bgColor = if (isSelected) Color(0xFF2C1717) else ZenkaiSurfaceElevated

    Column(
        modifier = Modifier
            .width(widthDp)
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = clip.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${formatTimecode(clip.timelineDurationMs)}${if (clip.isMuted) " • MUTED" else ""}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
