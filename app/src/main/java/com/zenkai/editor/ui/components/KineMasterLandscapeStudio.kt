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
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.formatTimecode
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
 * KineMaster-inspired 4-zone Landscape Studio workspace:
 * 1. Left Action Rail (Back, Undo/Redo, Orientation, Expand Timeline, Jump Start, Marker)
 * 2. Center Preview Viewport (with live Aspect Ratio canvas, Transforms, Text Overlays)
 * 3. Right Studio Panel (Radial Media Wheel when idle, Contextual Clip Inspector when selected)
 * 4. Full-Width Bottom Multi-Track Timeline (expandable to 72% height for heavy layer work)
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
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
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
    val topWeight = if (isTimelineExpanded) 0.30f else 0.54f
    val bottomWeight = 1f - topWeight

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiBg),
    ) {
        // UPPER STUDIO HALF: Left Rail + Center Preview + Right Radial Wheel / Inspector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight),
        ) {
            // 1. Left Vertical Action Rail (KineMaster signature left bar)
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .background(ZenkaiSurface)
                    .border(0.5.dp, ZenkaiBorder)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                RailIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
                RailIconButton(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = uiState.canUndo, onClick = onUndo)
                RailIconButton(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = uiState.canRedo, onClick = onRedo)
                RailIconButton(
                    icon = Icons.Default.ScreenRotation,
                    label = orientationMode.shortLabel,
                    tint = ZenkaiAccent,
                    onClick = onToggleOrientation,
                )
                RailIconButton(
                    icon = if (isTimelineExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                    label = "Expand",
                    onClick = onToggleExpandTimeline,
                )
                RailIconButton(Icons.Default.FirstPage, "Start", onClick = { onSeek(0L) })
                RailIconButton(Icons.Default.BookmarkAdd, "Marker", onClick = onAddMarker)
            }

            // 2. Center Preview Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.Black)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = project.settings.aspectRatio.ratio
                val transform = activeVideoClip?.transform ?: Transform2D()

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(4.dp))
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
                            text = "Tap Media on the wheel to start",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Floating compact timecode & quality badge (top-left of preview)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA0B0B0C))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${formatTimecode(previewState.positionMs)} / ${formatTimecode(project.timeline.durationMs)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color.White,
                    )
                    val nextQuality = when (previewState.qualityMode) {
                        PreviewQualityMode.AUTO -> PreviewQualityMode.SMOOTH
                        PreviewQualityMode.SMOOTH -> PreviewQualityMode.SHARP
                        PreviewQualityMode.SHARP -> PreviewQualityMode.AUTO
                    }
                    Text(
                        text = previewState.qualityMode.name,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZenkaiAccent,
                        modifier = Modifier.clickable { onQualityModeChange(nextQuality) },
                    )
                }

                // Floating timeline zoom controls (bottom-right of preview)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA0B0B0C)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onZoomOut, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onZoomIn, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(15.dp))
                    }
                }
            }

            // 3. Right Studio Panel: Radial Media Wheel OR Contextual Clip Inspector
            Column(
                modifier = Modifier
                    .width(236.dp)
                    .fillMaxHeight()
                    .background(ZenkaiSurface)
                    .border(0.5.dp, ZenkaiBorder)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                // Top row: Context title + Export button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            activeInspector != StudioInspectorTab.NONE -> activeInspector.name
                            selectedClip != null -> selectedClip.label
                            else -> project.settings.aspectRatio.label
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedClip != null || activeInspector != StudioInspectorTab.NONE) {
                        IconButton(
                            onClick = {
                                if (activeInspector != StudioInspectorTab.NONE) {
                                    onOpenInspector(StudioInspectorTab.NONE)
                                } else {
                                    onSelectClip(null)
                                }
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = ZenkaiAccent)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(ZenkaiAccent)
                                .clickable(onClick = onExportClick)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.FileUpload, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Export", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Panel Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        activeInspector != StudioInspectorTab.NONE -> {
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

                        selectedClip != null -> {
                            LandscapeClipToolsGrid(
                                clip = selectedClip,
                                onSplit = onSplitClip,
                                onDuplicate = onDuplicateClip,
                                onDelete = onDeleteClip,
                                onOpenInspector = onOpenInspector,
                            )
                        }

                        else -> {
                            ZenkaiRadialMediaWheel(
                                isPlaying = previewState.isPlaying,
                                onMediaClick = onImportVideoClick,
                                onLayerTextClick = { onOpenInspector(StudioInspectorTab.ADD_TEXT) },
                                onAudioClick = onImportAudioClick,
                                onRatioClick = { onOpenInspector(StudioInspectorTab.RATIO) },
                                onPlayPauseClick = onTogglePlayPause,
                            )
                        }
                    }
                }
            }
        }

        // 4. FULL-WIDTH BOTTOM MULTI-TRACK TIMELINE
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
            onAddTextClick = { onOpenInspector(StudioInspectorTab.ADD_TEXT) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(bottomWeight),
        )
    }
}

/**
 * KineMaster-inspired circular Radial Media Wheel in Zenkai's dark-crimson studio identity.
 */
@Composable
private fun ZenkaiRadialMediaWheel(
    isPlaying: Boolean,
    onMediaClick: () -> Unit,
    onLayerTextClick: () -> Unit,
    onAudioClick: () -> Unit,
    onRatioClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(164.dp)
            .clip(CircleShape)
            .background(ZenkaiSurfaceElevated)
            .border(1.5.dp, ZenkaiBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Top: Media
        WheelButton(
            icon = Icons.Default.VideoLibrary,
            label = "Media",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
            onClick = onMediaClick,
        )
        // Left: Layer / Text
        WheelButton(
            icon = Icons.Default.Title,
            label = "Layer",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp),
            onClick = onLayerTextClick,
        )
        // Right: Audio
        WheelButton(
            icon = Icons.Default.MusicNote,
            label = "Audio",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            onClick = onAudioClick,
        )
        // Bottom: Ratio
        WheelButton(
            icon = Icons.Default.AspectRatio,
            label = "Ratio",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            onClick = onRatioClick,
        )
        // Center Crimson Hub: Play / Pause
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(ZenkaiAccent)
                .border(2.dp, ZenkaiBg, CircleShape)
                .clickable(onClick = onPlayPauseClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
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
            modifier = Modifier.size(19.dp),
        )
    }
}
