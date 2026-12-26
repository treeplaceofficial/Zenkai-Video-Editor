package com.zenkai.editor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.timeline.ColorGrade
import com.zenkai.editor.core.timeline.ColorPreset
import com.zenkai.editor.core.timeline.TimelineClip
import com.zenkai.editor.core.timeline.Transform2D
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated

enum class StudioInspectorTab {
    NONE,
    SPEED,
    VOLUME,
    ADJUST,
    TRANSFORM,
    ADD_TEXT,
    RATIO,
}

/**
 * CapCut / VN-style bottom icon dock.
 * Switches contextually between the Main Dock and Clip Edit Dock when a clip is selected.
 */
@Composable
fun StudioBottomDock(
    selectedClip: TimelineClip?,
    activeInspector: StudioInspectorTab,
    onDeselectClip: () -> Unit,
    onSelectPlayheadClip: () -> Unit,
    onImportVideo: () -> Unit,
    onImportAudio: () -> Unit,
    onOpenInspector: (StudioInspectorTab) -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onAddMarker: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectedClip == null) {
            DockActionItem(Icons.Default.ContentCut, "Edit", false, onClick = onSelectPlayheadClip)
            DockActionItem(Icons.Default.VideoLibrary, "Media", false, onClick = onImportVideo)
            DockActionItem(Icons.Default.MusicNote, "Audio", false, onClick = onImportAudio)
            DockActionItem(
                Icons.Default.Title,
                "Text",
                activeInspector == StudioInspectorTab.ADD_TEXT,
            ) { onOpenInspector(StudioInspectorTab.ADD_TEXT) }
            DockActionItem(
                Icons.Default.AspectRatio,
                "Ratio",
                activeInspector == StudioInspectorTab.RATIO,
            ) { onOpenInspector(StudioInspectorTab.RATIO) }
            DockActionItem(Icons.Default.BookmarkAdd, "Marker", false, onClick = onAddMarker)
        } else {
            // Back chevron to main dock (CapCut / VN muscle memory)
            Box(
                modifier = Modifier
                    .size(40.dp, 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ZenkaiSurfaceElevated)
                    .clickable(onClick = onDeselectClip),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(4.dp))
            DockActionItem(Icons.Default.ContentCut, "Split", false, onClick = onSplit)
            if (!selectedClip.isTextClip) {
                DockActionItem(
                    Icons.Default.Speed,
                    "${selectedClip.speed}x",
                    activeInspector == StudioInspectorTab.SPEED,
                ) { onOpenInspector(StudioInspectorTab.SPEED) }
                DockActionItem(
                    if (selectedClip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    "Volume",
                    activeInspector == StudioInspectorTab.VOLUME,
                ) { onOpenInspector(StudioInspectorTab.VOLUME) }
                DockActionItem(
                    Icons.Default.ColorLens,
                    "Adjust",
                    activeInspector == StudioInspectorTab.ADJUST,
                ) { onOpenInspector(StudioInspectorTab.ADJUST) }
                DockActionItem(
                    Icons.Default.CropRotate,
                    "Transform",
                    activeInspector == StudioInspectorTab.TRANSFORM,
                ) { onOpenInspector(StudioInspectorTab.TRANSFORM) }
            }
            DockActionItem(Icons.Default.ContentCopy, "Duplicate", false, onClick = onDuplicate)
            DockActionItem(Icons.Default.Delete, "Delete", false, tint = Color(0xFFEF4444), onClick = onDelete)
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    val activeTint = if (isActive) ZenkaiAccent else tint
    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) Color(0xFF2C1717) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = activeTint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = if (isActive) ZenkaiAccent else Color(0xFFD4D4D8),
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/**
 * Inline docked inspector panel (keeps the video preview visible above while adjusting!).
 */
@Composable
fun StudioInlineInspector(
    tab: StudioInspectorTab,
    selectedClip: TimelineClip?,
    currentAspectRatio: AspectRatioPreset,
    onClose: () -> Unit,
    onApplySpeed: (Double) -> Unit,
    onApplyVolume: (Float, Boolean) -> Unit,
    onApplyColorGrade: (ColorGrade) -> Unit,
    onApplyTransform: (Transform2D) -> Unit,
    onAddText: (String, Long, Long) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
) {
    if (tab == StudioInspectorTab.NONE) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (tab) {
                    StudioInspectorTab.SPEED -> "SPEED"
                    StudioInspectorTab.VOLUME -> "AUDIO VOLUME"
                    StudioInspectorTab.ADJUST -> "FILTERS & ADJUST"
                    StudioInspectorTab.TRANSFORM -> "TRANSFORM"
                    StudioInspectorTab.ADD_TEXT -> "ADD TEXT OVERLAY"
                    StudioInspectorTab.RATIO -> "CANVAS RATIO"
                    StudioInspectorTab.NONE -> ""
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Check, contentDescription = "Done", tint = ZenkaiAccent)
            }
        }

        when (tab) {
            StudioInspectorTab.SPEED -> {
                val clip = selectedClip ?: return
                val presets = listOf(0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 2.0, 3.0)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { sp ->
                        FilterChip(
                            selected = kotlin.math.abs(clip.speed - sp) < 0.01,
                            onClick = { onApplySpeed(sp) },
                            label = { Text("${sp}x") },
                        )
                    }
                }
            }

            StudioInspectorTab.VOLUME -> {
                val clip = selectedClip ?: return
                var vol by remember(clip.id, clip.volume) { mutableFloatStateOf(clip.volume) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(onClick = { onApplyVolume(vol, !clip.isMuted) }) {
                        Icon(
                            imageVector = if (clip.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute",
                            tint = if (clip.isMuted) ZenkaiAccent else Color.White,
                        )
                    }
                    Slider(
                        value = vol,
                        onValueChange = { vol = it },
                        onValueChangeFinished = { onApplyVolume(vol, false) },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = ZenkaiAccent, activeTrackColor = ZenkaiAccent),
                        modifier = Modifier.weight(1f),
                    )
                    Text("${(vol * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
            }

            StudioInspectorTab.ADJUST -> {
                val clip = selectedClip ?: return
                val grade = clip.colorGrade
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ColorPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = grade.preset == preset,
                            onClick = { onApplyColorGrade(grade.copy(preset = preset)) },
                            label = { Text(preset.name) },
                        )
                    }
                }
                CompactSliderRow("Exposure", grade.exposure, -0.5f..0.5f) {
                    onApplyColorGrade(grade.copy(exposure = it))
                }
                CompactSliderRow("Brightness", grade.brightness, -0.5f..0.5f) {
                    onApplyColorGrade(grade.copy(brightness = it))
                }
                CompactSliderRow("Contrast", grade.contrast, -0.5f..0.5f) {
                    onApplyColorGrade(grade.copy(contrast = it))
                }
                CompactSliderRow("Saturation", grade.saturation, -1f..1f) {
                    onApplyColorGrade(grade.copy(saturation = it))
                }
                CompactSliderRow("Warmth", grade.warmth, -1f..1f) {
                    onApplyColorGrade(grade.copy(warmth = it))
                }
            }

            StudioInspectorTab.TRANSFORM -> {
                val clip = selectedClip ?: return
                val t = clip.transform
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            onApplyTransform(t.copy(rotationDegrees = (t.rotationDegrees + 90f) % 360f))
                        },
                        leadingIcon = { Icon(Icons.Default.RotateRight, null, Modifier.size(16.dp)) },
                        label = { Text("${t.rotationDegrees.toInt()}°") },
                    )
                    FilterChip(
                        selected = t.flipHorizontal,
                        onClick = { onApplyTransform(t.copy(flipHorizontal = !t.flipHorizontal)) },
                        leadingIcon = { Icon(Icons.Default.Flip, null, Modifier.size(16.dp)) },
                        label = { Text("Flip H") },
                    )
                    FilterChip(
                        selected = t.flipVertical,
                        onClick = { onApplyTransform(t.copy(flipVertical = !t.flipVertical)) },
                        label = { Text("Flip V") },
                    )
                    TextButton(onClick = { onApplyTransform(Transform2D()) }) {
                        Text("Reset")
                    }
                }
                CompactSliderRow("Scale", t.scaleX, 0.5f..2.5f) {
                    onApplyTransform(t.copy(scaleX = it, scaleY = it))
                }
            }

            StudioInspectorTab.ADD_TEXT -> {
                var text by remember { mutableStateOf("") }
                var durationMs by remember { mutableLongStateOf(3_000L) }
                var colorArgb by remember { mutableLongStateOf(0xFFFFFFFFL) }
                val swatches = listOf(0xFFFFFFFFL, 0xFFFACC15L, 0xFFE57373L, 0xFF38BDF8L)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Enter caption or title…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (text.isNotBlank()) {
                                onAddText(text, durationMs, colorArgb)
                                onClose()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) { Text("Add") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2_000L, 3_000L, 5_000L).forEach { dur ->
                            FilterChip(
                                selected = durationMs == dur,
                                onClick = { durationMs = dur },
                                label = { Text("${dur / 1000}s") },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        swatches.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (colorArgb == argb) 2.5.dp else 1.dp,
                                        color = if (colorArgb == argb) ZenkaiAccent else ZenkaiBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable { colorArgb = argb },
                            )
                        }
                    }
                }
            }

            StudioInspectorTab.RATIO -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = currentAspectRatio == preset,
                            onClick = { onSelectAspectRatio(preset) },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }

            StudioInspectorTab.NONE -> Unit
        }
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueCommit: (Float) -> Unit,
) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onValueCommit(local) },
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ZenkaiAccent, activeTrackColor = ZenkaiAccent),
            modifier = Modifier.weight(1f).height(28.dp),
        )
    }
}
