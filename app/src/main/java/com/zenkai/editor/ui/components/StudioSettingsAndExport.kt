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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkai.editor.core.preview.PreviewQualityMode
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.ProjectSettings
import com.zenkai.editor.core.render.ExportConfig
import com.zenkai.editor.core.render.ExportResolution
import com.zenkai.editor.core.render.ExportStatus
import com.zenkai.editor.core.render.ExportVideoCodec
import com.zenkai.editor.formatTimecode
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSuccess
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated
import com.zenkai.editor.ui.theme.ZenkaiWarning

/**
 * Unified KineMaster + VN + CapCut Project & Studio Settings dialog in Zenkai's dark-crimson style.
 */
@Composable
fun ZenkaiProjectSettingsDialog(
    settings: ProjectSettings,
    orientationMode: StudioOrientationMode,
    previewQuality: PreviewQualityMode,
    onDismiss: () -> Unit,
    onUpdateSettings: (ProjectSettings) -> Unit,
    onSelectOrientation: (StudioOrientationMode) -> Unit,
    onSelectPreviewQuality: (PreviewQualityMode) -> Unit,
) {
    val bgSwatches = listOf(
        0xFF000000L to "Black",
        0xFF18181BL to "Charcoal",
        0xFFFFFFFFL to "White",
        0xFF2C1212L to "Zenkai",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Zenkai Studio Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Screen Orientation (KineMaster Mode)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioOrientationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = orientationMode == mode,
                            onClick = { onSelectOrientation(mode) },
                            label = { Text(mode.name) },
                        )
                    }
                }

                Text("Preview Performance", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewQualityMode.entries.forEach { q ->
                        FilterChip(
                            selected = previewQuality == q,
                            onClick = { onSelectPreviewQuality(q) },
                            label = { Text(q.name) },
                        )
                    }
                }

                Text("Canvas Aspect Ratio", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.aspectRatio == preset,
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        width = preset.width,
                                        height = preset.height,
                                        aspectRatio = preset,
                                    ),
                                )
                            },
                            label = { Text(preset.label) },
                        )
                    }
                }

                Text("Canvas Background (CapCut / VN)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    bgSwatches.forEach { (argb, _) ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb.toInt()))
                                .border(
                                    width = if (settings.canvasBackgroundArgb == argb) 2.5.dp else 1.dp,
                                    color = if (settings.canvasBackgroundArgb == argb) ZenkaiAccent else ZenkaiBorder,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    onUpdateSettings(settings.copy(canvasBackgroundArgb = argb))
                                },
                        )
                    }
                }

                Text("Default Photo Duration", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2_000L, 4_000L, 6_000L).forEach { dur ->
                        FilterChip(
                            selected = settings.defaultImageDurationMs == dur,
                            onClick = { onUpdateSettings(settings.copy(defaultImageDurationMs = dur)) },
                            label = { Text("${dur / 1000}s") },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Magnetic Snapping", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "Snap clips to playhead, markers & cut edges",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.snapEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(snapEnabled = it)) },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
            ) { Text("Done") }
        },
    )
}

/**
 * Unified VN + CapCut + KineMaster Pro Export Studio:
 * - Auto / Manual mode
 * - Resolution (720p / 1080p / 1440p / 4K)
 * - FPS (24 / 25 / 30 / 50 / 60)
 * - Codec (H.264 / H.265)
 * - Bitrate slider (4–60 Mbps) with real-time Estimated File Size (MB)
 * - Audio-Only export (.m4a)
 */
@Composable
fun ZenkaiProExportDialog(
    projectName: String,
    projectDurationMs: Long,
    supports4k: Boolean,
    status: ExportStatus,
    onDismiss: () -> Unit,
    onStartExport: (ExportConfig) -> Unit,
    onCancelExport: () -> Unit,
) {
    var fileName by remember { mutableStateOf(projectName) }
    var isManual by remember { mutableStateOf(true) }
    var resolution by remember { mutableStateOf(ExportResolution.FHD_1080P) }
    var fps by remember { mutableIntStateOf(30) }
    var codec by remember { mutableStateOf(ExportVideoCodec.H264) }
    var bitrateMbps by remember { mutableFloatStateOf(16f) }
    var audioOnly by remember { mutableStateOf(false) }

    val activeConfig = ExportConfig(
        outputName = fileName,
        resolution = if (isManual) resolution else ExportResolution.FHD_1080P,
        codec = if (isManual) codec else ExportVideoCodec.H264,
        frameRate = if (isManual) fps else 30,
        bitrateMbps = if (isManual) bitrateMbps.toInt() else 16,
        audioOnly = audioOnly,
    )
    val estMb = activeConfig.estimatedSizeMb(projectDurationMs)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Zenkai Pro Export Studio", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (status) {
                    ExportStatus.Idle -> {
                        OutlinedTextField(
                            value = fileName,
                            onValueChange = { fileName = it },
                            label = { Text(if (audioOnly) "Output filename (.m4a)" else "Output filename (.mp4)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isManual,
                                onClick = { isManual = false },
                                label = { Text("Auto") },
                            )
                            FilterChip(
                                selected = isManual,
                                onClick = { isManual = true },
                                label = { Text("Manual Pro") },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Export Audio Only (.m4a)", style = MaterialTheme.typography.labelMedium)
                            Switch(checked = audioOnly, onCheckedChange = { audioOnly = it })
                        }

                        if (!audioOnly && isManual) {
                            Text("Resolution", style = MaterialTheme.typography.labelMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                ExportResolution.entries.forEach { res ->
                                    FilterChip(
                                        selected = resolution == res,
                                        onClick = {
                                            resolution = res
                                            bitrateMbps = when (res) {
                                                ExportResolution.HD_720P -> 8f
                                                ExportResolution.FHD_1080P -> 16f
                                                ExportResolution.QHD_1440P -> 28f
                                                ExportResolution.UHD_4K -> 45f
                                            }
                                        },
                                        label = { Text(res.label) },
                                    )
                                }
                            }
                            if (resolution == ExportResolution.UHD_4K && !supports4k) {
                                Text(
                                    text = "Hardware 4K encoder not detected on this device; export may fall back or fail.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZenkaiWarning,
                                )
                            }

                            Text("Frame Rate (FPS)", style = MaterialTheme.typography.labelMedium)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                listOf(24, 25, 30, 50, 60).forEach { rate ->
                                    FilterChip(
                                        selected = fps == rate,
                                        onClick = { fps = rate },
                                        label = { Text("$rate") },
                                    )
                                }
                            }

                            Text("Codec", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExportVideoCodec.entries.forEach { c ->
                                    FilterChip(
                                        selected = codec == c,
                                        onClick = { codec = c },
                                        label = { Text(c.label) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Average Bitrate", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${bitrateMbps.toInt()} Mbps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZenkaiAccent,
                                )
                            }
                            Slider(
                                value = bitrateMbps,
                                onValueChange = { bitrateMbps = it },
                                valueRange = 4f..60f,
                                colors = SliderDefaults.colors(thumbColor = ZenkaiAccent, activeTrackColor = ZenkaiAccent),
                            )
                        }

                        // Estimated File Size Summary Card (VN / KineMaster signature)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZenkaiSurfaceElevated)
                                .border(1.dp, ZenkaiBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Estimated File Size", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "~${"%.1f".format(estMb)} MB",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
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
                        val folder = if (audioOnly) "Music/Zenkai" else "Movies/Zenkai"
                        Text(
                            text = "File: $folder/${status.displayName}\nDuration: ${formatTimecode(status.verification.durationMs)}\nTracks: Video=${status.verification.hasVideoTrack}, Audio=${status.verification.hasAudioTrack}\nSize: ${status.verification.fileSizeBytes / 1024} KB",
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
                        onClick = { onStartExport(activeConfig) },
                        colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                    ) {
                        Text(if (audioOnly) "Export Audio" else "Export Video")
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
