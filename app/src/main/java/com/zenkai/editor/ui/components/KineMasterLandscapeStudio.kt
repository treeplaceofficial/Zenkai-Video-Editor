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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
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
 * Zenkai Studio 0.5.1 Compact Landscape Workspace:
 * - Left column (52 dp, 48x48 dp targets): Back, Undo, Redo, Settings, Expand Timeline
 * - Center-top: Clean video preview + compact Prev / Play-Pause / Next & tabular-nums timecode beneath
 * - Right compact panel: Export at top + Media, Layer, Audio, Text, Edit (no bulky radial wheel!)
 * - Bottom: Full-width multi-track timeline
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
    onExportClick: () -> Unit,
    onImportVideoClick: () -> Unit,
    onImportAudioClick: () -> Unit,
    onSelectPlayheadClip: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onSplitClip: () -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val topWeight = if (isTimelineExpanded) 0.30f else 0.56f
    val bottomWeight = 1f - topWeight
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ZenkaiBg),
    ) {
        // UPPER ZONE: Left Rail + Center Preview/Controls + Right Compact Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight),
        ) {
            // 1. Left Column (48x48 dp touch targets)
            Column(
                modifier = Modifier
                    .width(52.dp)
                    .fillMaxHeight()
                    .background(ZenkaiSurface)
                    .border(0.5.dp, ZenkaiBorder)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                RailIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
                RailIconButton(Icons.AutoMirrored.Filled.Undo, "Undo", enabled = uiState.canUndo, onClick = onUndo)
                RailIconButton(Icons.AutoMirrored.Filled.Redo, "Redo", enabled = uiState.canRedo, onClick = onRedo)
                RailIconButton(Icons.Default.Settings, "Settings", onClick = onOpenSettings)
                RailIconButton(
                    icon = if (isTimelineExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                    label = "Expand Timeline",
                    onClick = onToggleExpandTimeline,
                )
            }

            // 2. Center-Top: Video Preview + Compact Playback Bar underneath
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.Black),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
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
                                text = "Tap Media to add footage",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Compact Playback Bar directly under preview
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
                        text = "${formatTimecodeCentis(previewState.positionMs)} / ${formatTimecodeCentis(project.timeline.durationMs)}",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                            color = Color(0xFFE4E4E7),
                        ),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = { onSeek(0L) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Start", tint = Color(0xFFD4D4D8))
                        }
                        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(44.dp)) {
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
                            Icon(Icons.Default.SkipNext, contentDescription = "End", tint = Color(0xFFD4D4D8))
                        }
                    }
                    Text(
                        text = "${project.settings.aspectRatio.label} · ${project.settings.frameRate.toInt()}fps",
                        fontSize = 11.sp,
                        color = Color(0xFFA1A1AA),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenInspector(StudioInspectorTab.RATIO) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            // 3. Right Compact Tool Panel (Export top + clean tool list, no bulky wheel)
            Column(
                modifier = Modifier
                    .width(208.dp)
                    .fillMaxHeight()
                    .background(ZenkaiSurface)
                    .border(0.5.dp, ZenkaiBorder)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            activeInspector != StudioInspectorTab.NONE -> activeInspector.name
                            selectedClip != null -> selectedClip.label
                            else -> "TOOLS"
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
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = ZenkaiAccent)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZenkaiAccent)
                                .clickable(onClick = onExportClick)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.FileUpload, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Export", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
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
                                onSplit = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSplitClip()
                                },
                                onDelete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeleteClip()
                                },
                                onOpenInspector = onOpenInspector,
                            )
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ToolGridTile(Icons.Default.VideoLibrary, "Media", Modifier.weight(1f), onClick = onImportVideoClick)
                                    ToolGridTile(Icons.Default.Layers, "Layer", Modifier.weight(1f)) {
                                        onOpenInspector(StudioInspectorTab.ADD_TEXT)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ToolGridTile(Icons.Default.MusicNote, "Audio", Modifier.weight(1f), onClick = onImportAudioClick)
                                    ToolGridTile(Icons.Default.Title, "Text", Modifier.weight(1f)) {
                                        onOpenInspector(StudioInspectorTab.ADD_TEXT)
                                    }
                                }
                                ToolGridTile(
                                    icon = Icons.Default.ContentCut,
                                    label = "Edit Clip at Playhead",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = onSelectPlayheadClip,
                                )
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM ZONE: Full-Width Multi-Track Timeline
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
                .fillMaxWidth()
                .weight(bottomWeight),
        )
    }
}

@Composable
private fun LandscapeClipToolsGrid(
    clip: TimelineClip,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onOpenInspector: (StudioInspectorTab) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToolGridTile(Icons.Default.ContentCut, "Split", Modifier.weight(1f), onClick = onSplit)
            if (!clip.isTextClip) {
                ToolGridTile(Icons.Default.Speed, "${clip.speed}x", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.SPEED)
                }
            }
        }
        if (!clip.isTextClip) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolGridTile(Icons.Default.CropRotate, "Transform", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.TRANSFORM)
                }
                ToolGridTile(
                    if (clip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    "Volume",
                    Modifier.weight(1f),
                ) {
                    onOpenInspector(StudioInspectorTab.VOLUME)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolGridTile(Icons.Default.BlurOn, "Blur/Mask", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.BLUR_MASK)
                }
                ToolGridTile(Icons.Default.ColorLens, "Adjust", Modifier.weight(1f)) {
                    onOpenInspector(StudioInspectorTab.ADJUST)
                }
            }
        }
        ToolGridTile(
            icon = Icons.Default.Delete,
            label = "Delete",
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
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ZenkaiSurfaceElevated)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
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
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else Color(0xFF52525B),
            modifier = Modifier.size(21.dp),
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
