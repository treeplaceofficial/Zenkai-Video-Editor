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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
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
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.Transform2D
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
 * Refined KineMaster-inspired Landscape Studio:
 * - Upper Left Rail: Back, Undo, Redo, Rotate/Lock, Quality
 * - Upper Center: Maximum-size Video Preview Canvas
 * - Upper Right: Circular Export top-right, Radial Media Wheel center (with Split/+ hub),
 *   Ratio bottom-left, and ergonomic Play/Pause button bottom-right under the right thumb
 * - Lower Left Mini-Rail: Expand Timeline (↕), Jump Start (|<), Jump End (>|)
 * - Lower Full-Width Timeline: Crimson playhead pill, multi-track filmstrips, pinch-to-zoom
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
    orientationMode: StudioOrientationMode,
    onBack: () -> Unit,
    onToggleOrientation: () -> Unit,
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
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onTrimClipStart: (String, Long) -> Unit,
    onTrimClipEnd: (String, Long) -> Unit,
    onOpenInspector: (StudioInspectorTab) -> Unit,
    onApplySpeed: (Double) -> Unit,
    onApplyVolume: (Float, Boolean) -> Unit,
    onApplyColorGrade: (ColorGrade) -> Unit,
    onApplyTransform: (Transform2D) -> Unit,
    onAddText: (String, Long, Long) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onQualityModeChange: (PreviewQualityMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topWeight = if (isTimelineExpanded) 0.28f else 0.56f
    val bottomWeight = 1f - topWeight

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiBg),
    ) {
        // UPPER STUDIO HALF
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight),
        ) {
            // 1. Upper-Left Vertical Rail
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0E0E11))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                RailIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
                RailIconButton(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = uiState.canUndo, onClick = onUndo)
                RailIconButton(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = uiState.canRedo, onClick = onRedo)
                RailIconButton(
                    icon = Icons.Default.ScreenRotation,
                    label = orientationMode.shortLabel,
                    tint = Color(0xFFD4D4D8),
                    onClick = onToggleOrientation,
                )
                val nextQuality = when (previewState.qualityMode) {
                    PreviewQualityMode.AUTO -> PreviewQualityMode.SMOOTH
                    PreviewQualityMode.SMOOTH -> PreviewQualityMode.SHARP
                    PreviewQualityMode.SHARP -> PreviewQualityMode.AUTO
                }
                RailIconButton(
                    icon = Icons.Default.Tune,
                    label = previewState.qualityMode.name,
                    tint = ZenkaiAccent,
                    onClick = { onQualityModeChange(nextQuality) },
                )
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
                            text = "Tap Media to add footage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 3. Upper-Right Studio Wheel & Inspector Panel
            Box(
                modifier = Modifier
                    .width(234.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF121215))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                when {
                    activeInspector != StudioInspectorTab.NONE -> {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            StudioInlineInspector(
                                tab = activeInspector,
                                selectedClip = selectedClip,
                                currentAspectRatio = project.settings.aspectRatio,
                                onClose = { onOpenInspector(StudioInspectorTab.NONE) },
                                onApplySpeed = onApplySpeed,
                                onApplyVolume = onApplyVolume,
                                onApplyColorGrade = onApplyColorGrade,
                                onApplyTransform = onApplyTransform,
                                onAddText = onAddText,
                                onSelectAspectRatio = onSelectAspectRatio,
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
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Done", tint = ZenkaiAccent)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                LandscapeClipToolsGrid(
                                    clip = selectedClip,
                                    onSplit = onSplitClip,
                                    onDuplicate = onDuplicateClip,
                                    onDelete = onDeleteClip,
                                    onOpenInspector = onOpenInspector,
                                )
                            }
                        }
                    }

                    else -> {
                        // Circular White Export button (top-right, exact KineMaster ergonomics)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(onClick = onExportClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = "Export",
                                tint = Color(0xFF0B0B0C),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        // Center Radial Studio Wheel
                        ZenkaiRadialMediaWheel(
                            hasClips = project.timeline.durationMs > 0L,
                            onMediaClick = onImportVideoClick,
                            onLayerClick = { onOpenInspector(StudioInspectorTab.ADD_TEXT) },
                            onAudioClick = onImportAudioClick,
                            onMarkerClick = onAddMarker,
                            onCenterHubClick = {
                                if (project.timeline.durationMs > 0L) onSplitClip() else onImportVideoClick()
                            },
                            modifier = Modifier.align(Alignment.Center),
                        )

                        // Bottom-Left: Ratio pill button
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .size(38.dp)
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

                        // Bottom-Right: Play / Pause directly under right thumb!
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(40.dp)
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
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }

        // LOWER FULL-WIDTH TIMELINE WITH LEFT MINI-RAIL (Expand, Jump Start, Jump End)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(bottomWeight)
                .border(0.5.dp, ZenkaiBorder),
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0E0E11))
                    .padding(vertical = 8.dp),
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
                    label = "Jump to Start",
                    onClick = { onSeek(0L) },
                )
                RailIconButton(
                    icon = Icons.Default.SkipNext,
                    label = "Jump to End",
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
    onMarkerClick: () -> Unit,
    onCenterHubClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(164.dp)
            .clip(CircleShape)
            .background(Color(0xFF1A1A1F))
            .border(1.dp, ZenkaiBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        WheelButton(
            icon = Icons.Default.VideoLibrary,
            label = "Media",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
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
            icon = Icons.Default.BookmarkAdd,
            label = "Marker",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            onClick = onMarkerClick,
        )
        // Center Crimson Hub: Quick Split (when clips exist) or Quick Add
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFE53935), Color(0xFFB71C1C)),
                    ),
                )
                .border(2.dp, Color(0xFF121215), CircleShape)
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
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolGridTile(Icons.Default.ContentCut, "Split", Modifier.weight(1f), onClick = onSplit)
            ToolGridTile(Icons.Default.ContentCopy, "Duplicate", Modifier.weight(1f), onClick = onDuplicate)
        }
        if (!clip.isTextClip) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolGridTile(Icons.Default.Speed, "Speed ${clip.speed}x", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.SPEED)
                }
                ToolGridTile(
                    if (clip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    "Volume",
                    Modifier.weight(1f),
                ) {
                    onOpenInspector(StudioInspectorTab.VOLUME)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolGridTile(Icons.Default.ColorLens, "Adjust", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.ADJUST)
                }
                ToolGridTile(Icons.Default.CropRotate, "Transform", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.TRANSFORM)
                }
            }
        }
        ToolGridTile(
            icon = Icons.Default.Delete,
            label = "Ripple Delete",
            modifier = Modifier.fillMaxWidth(),
            tint = Color(0xFFEF4444),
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
            .clip(RoundedCornerShape(8.dp))
            .background(ZenkaiSurfaceElevated)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
        modifier = Modifier.size(38.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else Color(0xFF52525B),
            modifier = Modifier.size(20.dp),
        )
    }
}
