package com.zenkai.editor.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportResolution
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.render.ExportVideoCodec
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.ColorPreset
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.TimelineTrack
import com.zenkai.editor.core.timeline.TrackType
import com.zenkai.editor.core.timeline.Transform2D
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
    onAddTextOverlay: (String, Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onSplitClip: () -> Unit,
    onTrimStart: (Long) -> Unit,
    onTrimEnd: (Long) -> Unit,
    onSetClipSpeed: (Double) -> Unit,
    onSetClipTransform: (Transform2D) -> Unit,
    onSetClipColorGrade: (ColorGrade) -> Unit,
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
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showTransformDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearMessage()
    }

    val selectedClip = uiState.selectedClipId?.let { project.timeline.findClip(it)?.second }
    val activeVideoClip = previewState.activeClipId?.let { project.timeline.findClip(it)?.second }
    val activeTextOverlays = project.timeline.activeTextClipsAt(previewState.positionMs)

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
            // 1. Live Preview Viewport with Transform & Text Overlays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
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
                            scaleX = transform.scaleX
                            scaleY = transform.scaleY
                            rotationZ = transform.rotationDegrees
                            alpha = transform.opacity
                        },
                )

                // Live Text Overlays at playhead
                if (activeTextOverlays.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        activeTextOverlays.forEach { tc ->
                            val cfg = tc.textOverlay ?: return@forEach
                            Text(
                                text = cfg.text,
                                color = Color(cfg.colorArgb.toInt()),
                                fontSize = 18.sp,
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
                        text = "Import video, audio, or add text to start editing",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onAddMarker) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Marker")
                        }
                        TextButton(onClick = { onAddTrack(TrackType.AUDIO) }) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ Audio")
                        }
                    }
                }

                project.timeline.tracks.forEach { track ->
                    TimelineTrackRow(
                        track = track,
                        selectedClipId = uiState.selectedClipId,
                        thumbnails = uiState.clipThumbnails,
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
                            Text("In +0.5s")
                        }
                        OutlinedButton(onClick = { onTrimEnd(-500L) }) {
                            Text("Out -0.5s")
                        }
                        if (!selectedClip.isTextClip) {
                            OutlinedButton(onClick = { showSpeedDialog = true }) {
                                Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${selectedClip.speed}x")
                            }
                            OutlinedButton(onClick = { showColorDialog = true }) {
                                Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Color")
                            }
                            OutlinedButton(onClick = { showTransformDialog = true }) {
                                Icon(Icons.Default.CropRotate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Transform")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onImportClick,
                        enabled = !uiState.isImporting,
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.isImporting) "Importing..." else "+ Media")
                    }
                    OutlinedButton(onClick = { showAddTextDialog = true }) {
                        Icon(Icons.Default.Title, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Text")
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = selectedClip?.let { "${it.label} (${formatTimecode(it.timelineDurationMs)})" }
                            ?: "Autosave ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showAddTextDialog) {
        AddTextOverlayDialog(
            onDismiss = { showAddTextDialog = false },
            onAdd = { text, durationMs ->
                showAddTextDialog = false
                onAddTextOverlay(text, durationMs)
            },
        )
    }

    if (showSpeedDialog && selectedClip != null) {
        SpeedInspectorDialog(
            currentSpeed = selectedClip.speed,
            onDismiss = { showSpeedDialog = false },
            onApply = { speed ->
                showSpeedDialog = false
                onSetClipSpeed(speed)
            },
        )
    }

    if (showColorDialog && selectedClip != null) {
        ColorGradeDialog(
            initialGrade = selectedClip.colorGrade,
            onDismiss = { showColorDialog = false },
            onApply = { grade ->
                showColorDialog = false
                onSetClipColorGrade(grade)
            },
        )
    }

    if (showTransformDialog && selectedClip != null) {
        TransformInspectorDialog(
            initial = selectedClip.transform,
            onDismiss = { showTransformDialog = false },
            onApply = { transform ->
                showTransformDialog = false
                onSetClipTransform(transform)
            },
        )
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
    thumbnails: Map<String, Bitmap>,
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
                        thumbnail = thumbnails[clip.id],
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
    thumbnail: Bitmap?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val widthDp = ((clip.timelineDurationMs / 1000f) * 28f).coerceIn(96f, 320f).dp
    val borderColor = if (isSelected) ZenkaiAccent else ZenkaiBorder
    val bgColor = when {
        clip.isTextClip -> Color(0xFF1F2433)
        isSelected -> Color(0xFF2C1717)
        else -> ZenkaiSurfaceElevated
    }

    Box(
        modifier = Modifier
            .width(widthDp)
            .height(58.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x990B0B0C)),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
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
            val badges = buildList {
                add(formatTimecode(clip.timelineDurationMs))
                if (kotlin.math.abs(clip.speed - 1.0) > 0.01) add("${clip.speed}x")
                if (clip.isMuted) add("MUTE")
                if (!clip.colorGrade.isIdentity) add(clip.colorGrade.preset.name)
            }.joinToString(" • ")
            Text(
                text = badges,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD4D4D8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AddTextOverlayDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit,
) {
    var text by remember { mutableStateOf("Zenkai Studio") }
    var durationSec by remember { mutableFloatStateOf(3f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Add Text Overlay") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Title or subtitle") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Duration: ${durationSec.toInt()}s", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = durationSec,
                    onValueChange = { durationSec = it },
                    valueRange = 1f..15f,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onAdd(text, (durationSec * 1000f).toLong()) },
                colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun SpeedInspectorDialog(
    currentSpeed: Double,
    onDismiss: () -> Unit,
    onApply: (Double) -> Unit,
) {
    val presets = listOf(0.5, 0.75, 1.0, 1.25, 1.5, 2.0)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Clip Speed") },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                presets.forEach { sp ->
                    FilterChip(
                        selected = kotlin.math.abs(currentSpeed - sp) < 0.01,
                        onClick = { onApply(sp) },
                        label = { Text("${sp}x") },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ColorGradeDialog(
    initialGrade: ColorGrade,
    onDismiss: () -> Unit,
    onApply: (ColorGrade) -> Unit,
) {
    var preset by remember { mutableStateOf(initialGrade.preset) }
    var brightness by remember { mutableFloatStateOf(initialGrade.brightness) }
    var contrast by remember { mutableFloatStateOf(initialGrade.contrast) }
    var saturation by remember { mutableFloatStateOf(initialGrade.saturation) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("GPU Color Grade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    ColorPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.name) },
                        )
                    }
                }
                Text("Brightness: ${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.5f..0.5f)
                Text("Contrast: ${(contrast * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = -0.5f..0.5f)
                Text("Saturation: ${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = saturation, onValueChange = { saturation = it }, valueRange = -1f..1f)
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(ColorGrade(preset, brightness, contrast, saturation)) },
                colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = { onApply(ColorGrade()) }) { Text("Reset") }
        },
    )
}

@Composable
private fun TransformInspectorDialog(
    initial: Transform2D,
    onDismiss: () -> Unit,
    onApply: (Transform2D) -> Unit,
) {
    var scale by remember { mutableFloatStateOf(initial.scaleX) }
    var rotation by remember { mutableFloatStateOf(initial.rotationDegrees) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("2D Transform") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Scale: ${"%.2f".format(scale)}x", style = MaterialTheme.typography.labelMedium)
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.5f..2.5f)
                Text("Rotation: ${rotation.toInt()}°", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f, 90f, 180f, 270f).forEach { deg ->
                        FilterChip(
                            selected = rotation == deg,
                            onClick = { rotation = deg },
                            label = { Text("${deg.toInt()}°") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(initial.copy(scaleX = scale, scaleY = scale, rotationDegrees = rotation))
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = { onApply(Transform2D()) }) { Text("Reset") }
        },
    )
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
