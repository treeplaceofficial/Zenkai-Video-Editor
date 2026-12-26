package com.zenkai.editor.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zenkai.editor.EditorUiState
import com.zenkai.editor.core.preview.PreviewState
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.ZenkaiProject
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.core.timeline.TransitionType
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated

enum class StudioOrientationMode(val shortLabel: String) {
    AUTO("AUTO"),
    LANDSCAPE("LAND"),
    PORTRAIT("PORT"),
}

/**
 * Iconic KineMaster 4-Zone Landscape Studio supercharged with CapCut tools, in Zenkai style:
 * - Upper-Left Rail: Back, Undo, Redo, Marker, Settings
 * - Upper-Center: Full-size Video Preview Canvas
 * - Upper-Right Panel: Circular white Export (top-right), Iconic Circular Media Wheel (center),
 *   Ratio pill (bottom-left), Play/Pause button (bottom-right under right thumb) — switches into
 *   KineMaster+CapCut Clip Menu & Inspector when a clip is selected!
 * - Lower-Left Mini-Rail: Expand Timeline (↕), Jump Start (|<), Jump End (>|)
 * - Lower Full-Width Timeline: Crimson playhead pill, yellow trim handles, CapCut [⇄] transition squares
 */
@Composable
fun KineMasterLandscapeStudio(
    project: ZenkaiProject,
    uiState: EditorUiState,
    previewState: PreviewState,
    player: ExoPlayer,
    selectedClip: TimelineClip?,
    activeVideoClip: TimelineClip?,
    activeTextOverlays: List<TimelineClip>,
    activeInspector: StudioInspectorTab,
    dpPerSecond: Float,
    isTimelineExpanded: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleExpandTimeline: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddMarker: () -> Unit,
    onExportClick: () -> Unit,
    onImportVideoClick: () -> Unit,
    onImportAudioClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onTransitionClick: (String) -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onTrimClipStart: (String, Long) -> Unit,
    onTrimClipEnd: (String, Long) -> Unit,
    onOpenInspector: (StudioInspectorTab) -> Unit,
    onApplySpeed: (Double) -> Unit,
    onApplyVolume: (Float, Boolean) -> Unit,
    onApplyAudioFades: (Long, Long) -> Unit,
    onApplyTransition: (TransitionType, Long) -> Unit,
    onApplyColorGrade: (ColorGrade) -> Unit,
    onApplyTransform: (Transform2D) -> Unit,
    onAddText: (String, Long, Long) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSelectCanvasBg: (Long) -> Unit,
    hasMediaPermission: Boolean,
    loadMediaThumbnail: suspend (com.zenkai.editor.core.ingest.LocalMediaItem) -> android.graphics.Bitmap?,
    onRequestMediaPermission: () -> Unit,
    onOpenSystemVideoPicker: () -> Unit,
    onOpenSystemAudioPicker: () -> Unit,
    onPickMediaUri: (android.net.Uri) -> Unit,
    onCloseBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val topWeight = if (isTimelineExpanded) 0.28f else 0.58f
    val bottomWeight = 1f - topWeight
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiBg),
    ) {
        // UPPER STUDIO HALF: either KineMaster In-App Media/Audio Browser OR Preview + Radial Wheel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight),
        ) {
            when (uiState.activeBrowser) {
                ActiveBrowserMode.MEDIA -> {
                    ZenkaiMediaBrowserPanel(
                        items = uiState.localVisualMedia,
                        hasPermission = hasMediaPermission,
                        loadThumbnail = loadMediaThumbnail,
                        onRequestPermission = onRequestMediaPermission,
                        onOpenSystemPicker = onOpenSystemVideoPicker,
                        onSelectItem = onPickMediaUri,
                        onClose = onCloseBrowser,
                    )
                }

                ActiveBrowserMode.AUDIO -> {
                    ZenkaiAudioBrowserPanel(
                        items = uiState.localAudioMedia,
                        hasPermission = hasMediaPermission,
                        onRequestPermission = onRequestMediaPermission,
                        onOpenSystemPicker = onOpenSystemAudioPicker,
                        onSelectAudio = onPickMediaUri,
                        onClose = onCloseBrowser,
                    )
                }

                ActiveBrowserMode.NONE -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        // 1. Upper-Left Vertical Rail (exact KineMaster layout)
                        Column(
                            modifier = Modifier
                                .width(50.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF0E0E11))
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            RailIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
                            RailIconButton(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = uiState.canUndo, onClick = onUndo)
                            RailIconButton(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = uiState.canRedo, onClick = onRedo)
                            RailIconButton(Icons.Default.BookmarkAdd, "Marker", onClick = onAddMarker)
                            RailIconButton(Icons.Default.Settings, "Settings", onClick = onOpenSettings)
                        }

            // 2. Center Maximum-Size Preview Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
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
                                .padding(bottom = 8.dp, start = 8.dp, end = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            activeTextOverlays.forEach { tc ->
                                val cfg = tc.textOverlay ?: return@forEach
                                Text(
                                    text = cfg.text,
                                    color = Color(cfg.colorArgb.toInt()),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(cfg.backgroundColorArgb.toInt()))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    if (project.timeline.durationMs == 0L) {
                        Text(
                            text = "Tap Media on the wheel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 3. Upper-Right KineMaster Panel (Iconic Media Wheel OR Clip Menu & Inspector)
            Box(
                modifier = Modifier
                    .width(236.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF121216))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                when {
                    activeInspector != StudioInspectorTab.NONE -> {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            StudioInlineInspector(
                                tab = activeInspector,
                                selectedClip = selectedClip,
                                currentAspectRatio = project.settings.aspectRatio,
                                currentCanvasBgArgb = project.settings.canvasBackgroundArgb,
                                onClose = { onOpenInspector(StudioInspectorTab.NONE) },
                                onApplySpeed = onApplySpeed,
                                onApplyVolume = onApplyVolume,
                                onApplyAudioFades = onApplyAudioFades,
                                onApplyTransition = onApplyTransition,
                                onApplyColorGrade = onApplyColorGrade,
                                onApplyTransform = onApplyTransform,
                                onAddText = onAddText,
                                onSelectAspectRatio = onSelectAspectRatio,
                                onSelectCanvasBg = onSelectCanvasBg,
                            )
                        }
                    }

                    selectedClip != null -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedClip.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onSelectClip(null) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Done", tint = ZenkaiAccent)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                LandscapeClipToolsGrid(
                                    clip = selectedClip,
                                    onSplit = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSplitClip()
                                    },
                                    onDuplicate = onDuplicateClip,
                                    onDelete = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDeleteClip()
                                    },
                                    onOpenInspector = onOpenInspector,
                                )
                            }
                        }
                    }

                    else -> {
                        // Circular White Export button (top-right — exact KineMaster)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(onClick = onExportClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = "Export",
                                tint = Color(0xFF0A0A0C),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        // Iconic KineMaster Circular Media Wheel
                        ZenkaiRadialMediaWheel(
                            hasClips = project.timeline.durationMs > 0L,
                            onMediaClick = onImportVideoClick,
                            onLayerClick = { onOpenInspector(StudioInspectorTab.ADD_TEXT) },
                            onAudioClick = onImportAudioClick,
                            onCanvasClick = { onOpenInspector(StudioInspectorTab.CANVAS) },
                            onCenterHubClick = {
                                if (project.timeline.durationMs > 0L) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSplitClip()
                                } else {
                                    onImportVideoClick()
                                }
                            },
                            modifier = Modifier.align(Alignment.Center),
                        )

                        // Bottom-Left: Ratio Circle
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ZenkaiSurfaceElevated)
                                .border(1.dp, ZenkaiBorder, CircleShape)
                                .clickable { onOpenInspector(StudioInspectorTab.RATIO) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = project.settings.aspectRatio.label,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        // Bottom-Right: Play / Pause directly under right thumb
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ZenkaiSurfaceElevated)
                                .border(1.dp, ZenkaiBorder, CircleShape)
                                .clickable(onClick = onTogglePlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (previewState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (previewState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
                }
            }
        }

        // LOWER FULL-WIDTH TIMELINE WITH KINEMASTER LEFT MINI-RAIL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(bottomWeight)
                .border(0.5.dp, ZenkaiBorder),
        ) {
            Column(
                modifier = Modifier
                    .width(50.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0E0E11))
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                RailIconButton(
                    icon = if (isTimelineExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                    label = "Expand Timeline",
                    onClick = onToggleExpandTimeline,
                )
                RailIconButton(
                    icon = Icons.Default.SkipPrevious,
                    label = "Jump Start",
                    onClick = { onSeek(0L) },
                )
                RailIconButton(
                    icon = Icons.Default.SkipNext,
                    label = "Jump End",
                    onClick = { onSeek(project.timeline.durationMs) },
                )
            }

            StudioTimelineCanvas(
                timeline = project.timeline,
                positionMs = previewState.positionMs,
                isPlaying = previewState.isPlaying,
                selectedClipId = uiState.selectedClipId,
                clipFilmstrips = uiState.clipFilmstrips,
                dpPerSecond = dpPerSecond,
                onZoomChange = onZoomChange,
                onSeek = onSeek,
                onSelectClip = onSelectClip,
                onTransitionClick = onTransitionClick,
                onTrimClipStart = onTrimClipStart,
                onTrimClipEnd = onTrimClipEnd,
                onAddVideoClick = onImportVideoClick,
                onAddAudioClick = onImportAudioClick,
                onAddTextClick = { onOpenInspector(StudioInspectorTab.ADD_TEXT) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ZenkaiRadialMediaWheel(
    hasClips: Boolean,
    onMediaClick: () -> Unit,
    onLayerClick: () -> Unit,
    onAudioClick: () -> Unit,
    onCanvasClick: () -> Unit,
    onCenterHubClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(170.dp)
            .clip(CircleShape)
            .background(Color(0xFF1A1A20))
            .border(1.dp, ZenkaiBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        WheelButton(
            icon = Icons.Default.VideoLibrary,
            label = "Media",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
            onClick = onMediaClick,
        )
        WheelButton(
            icon = Icons.Default.Layers,
            label = "Layer",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp),
            onClick = onLayerClick,
        )
        WheelButton(
            icon = Icons.Default.MusicNote,
            label = "Audio",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            onClick = onAudioClick,
        )
        WheelButton(
            icon = Icons.Default.FormatColorFill,
            label = "Canvas",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            onClick = onCanvasClick,
        )
        // Center Glowing Zenkai Hub
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFFF3B30), Color(0xFFC91D42)),
                    ),
                )
                .border(2.5.dp, Color(0xFF121216), CircleShape)
                .clickable(onClick = onCenterHubClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (hasClips) Icons.Default.ContentCut else Icons.Default.VideoLibrary,
                contentDescription = if (hasClips) "Quick Split" else "Add Media",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun WheelButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(19.dp))
        Text(text = label, color = Color(0xFFD4D4D8), fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LandscapeClipToolsGrid(
    clip: TimelineClip,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpenInspector: (StudioInspectorTab) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToolGridTile(Icons.Default.ContentCut, "Split", Modifier.weight(1f), onClick = onSplit)
            ToolGridTile(Icons.Default.ContentCopy, "Duplicate", Modifier.weight(1f), onClick = onDuplicate)
        }
        if (!clip.isTextClip) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolGridTile(Icons.Default.Speed, "Speed ${clip.speed}x", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.SPEED)
                }
                ToolGridTile(Icons.Default.AutoAwesomeMotion, "Transition", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.TRANSITION)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolGridTile(
                    if (clip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    "Volume",
                    Modifier.weight(1f),
                ) {
                    onOpenInspector(StudioInspectorTab.VOLUME)
                }
                ToolGridTile(Icons.Default.ColorLens, "Filters", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.ADJUST)
                }
            }
            ToolGridTile(
                icon = Icons.Default.CropRotate,
                label = "Rotate / Mirror / Scale",
                modifier = Modifier.fillMaxWidth(),
            ) {
                onOpenInspector(StudioInspectorTab.TRANSFORM)
            }
        }
        ToolGridTile(
            icon = Icons.Default.Delete,
            label = "Delete Clip",
            modifier = Modifier.fillMaxWidth(),
            tint = ZenkaiAccent,
            onClick = onDelete,
        )
    }
}

@Composable
private fun ToolGridTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ZenkaiSurfaceElevated)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else Color(0xFF52525B),
            modifier = Modifier.size(20.dp),
        )
    }
}

fun formatTimecodeCentis(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val centis = (safe % 1000L) / 10L
    return "%02d:%02d.%02d".format(minutes, seconds, centis)
}
