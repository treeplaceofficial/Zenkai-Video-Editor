package com.zenkai.editor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkai.editor.BuildConfig
import com.zenkai.editor.EditorUiState
import com.zenkai.editor.core.project.AspectRatioPreset
import com.zenkai.editor.core.project.ProjectSettings
import com.zenkai.editor.core.recovery.ProjectSummary
import com.zenkai.editor.formatTimecode
import com.zenkai.editor.platform.android.DeviceCapabilityProfile
import com.zenkai.editor.ui.theme.ZenkaiAccent
import com.zenkai.editor.ui.theme.ZenkaiBg
import com.zenkai.editor.ui.theme.ZenkaiBorder
import com.zenkai.editor.ui.theme.ZenkaiSuccess
import com.zenkai.editor.ui.theme.ZenkaiSurface
import com.zenkai.editor.ui.theme.ZenkaiSurfaceElevated
import com.zenkai.editor.ui.theme.ZenkaiWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsHubScreen(
    uiState: EditorUiState,
    onCreateProject: (String, ProjectSettings) -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onResolveRecovery: (String, Boolean) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeviceDiagnostics by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ZenkaiBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZenkaiBg),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "ZENKAI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZenkaiAccent,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDeviceDiagnostics = true }) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Device Capabilities",
                            tint = Color(0xFFD4D4D8),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            // Hero Action Row (inspired by clean dark Create New + Device Studio cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFF4F4F5))
                        .clickable { showCreateDialog = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create New",
                            tint = Color(0xFF0B0B0C),
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create New",
                            color = Color(0xFF0B0B0C),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ZenkaiSurfaceElevated)
                        .border(1.dp, ZenkaiBorder, RoundedCornerShape(18.dp))
                        .clickable { showDeviceDiagnostics = true }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Device Engine",
                            tint = ZenkaiAccent,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = uiState.deviceProfile?.performanceTier?.name ?: "Profiler",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = if (uiState.deviceProfile?.supports4kExport == true) "4K HW Ready" else "1080p Studio",
                            color = Color(0xFFA1A1AA),
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (uiState.projects.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = Color(0xFF52525B),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No projects yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap Create New or share a recording from Zenkai Screen Recorder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                var sortMode by remember { mutableStateOf(0) } // 0=Date Modified, 1=Name, 2=Duration
                val sortLabel = when (sortMode) {
                    1 -> "Name ∨"
                    2 -> "Duration ∨"
                    else -> "Date Modified ∨"
                }
                val sortedProjects = remember(uiState.projects, sortMode) {
                    when (sortMode) {
                        1 -> uiState.projects.sortedBy { it.name.lowercase() }
                        2 -> uiState.projects.sortedByDescending { it.durationMs }
                        else -> uiState.projects.sortedByDescending { it.updatedAtEpochMs }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { sortMode = (sortMode + 1) % 3 }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                    )
                    Text(
                        text = "${uiState.projects.size} project(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA1A1AA),
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(sortedProjects, key = { it.id }) { summary ->
                        ProjectRow(
                            summary = summary,
                            onClick = { onOpenProject(summary.id) },
                            onDelete = { onDeleteProject(summary.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            supports4k = uiState.deviceProfile?.supports4kExport == true,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, settings ->
                showCreateDialog = false
                onCreateProject(name, settings)
            },
        )
    }

    if (showDeviceDiagnostics && uiState.deviceProfile != null) {
        DeviceCapabilitiesDialog(
            profile = uiState.deviceProfile,
            onDismiss = { showDeviceDiagnostics = false },
        )
    }

    uiState.pendingRecoveryProjectId?.let { recoveryId ->
        AlertDialog(
            onDismissRequest = { onResolveRecovery(recoveryId, false) },
            containerColor = ZenkaiSurface,
            icon = { Icon(Icons.Default.Restore, contentDescription = null, tint = ZenkaiWarning) },
            title = { Text("Recover Unsaved Changes?") },
            text = {
                Text("An autosave snapshot newer than the last saved version was found for this project.")
            },
            confirmButton = {
                Button(
                    onClick = { onResolveRecovery(recoveryId, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                ) {
                    Text("Recover Snapshot")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { onResolveRecovery(recoveryId, false) }) {
                    Text("Open Last Saved")
                }
            },
        )
    }
}

@Composable
private fun ProjectRow(
    summary: ProjectSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateLabel = remember(summary.updatedAtEpochMs) {
        SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.getDefault()).format(Date(summary.updatedAtEpochMs))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ZenkaiSurface)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ZenkaiSurfaceElevated)
                .border(1.dp, ZenkaiBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MovieCreation,
                contentDescription = null,
                tint = ZenkaiAccent,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = summary.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (summary.hasAutosaveRecovery) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RECOVERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZenkaiWarning,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF71717A),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${formatTimecode(summary.durationMs)}  |  ${summary.clipCount} clip(s)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA1A1AA),
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete Project",
                tint = Color(0xFF71717A),
            )
        }
    }
}

@Composable
private fun CreateProjectDialog(
    supports4k: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, ProjectSettings) -> Unit,
) {
    val defaultName = remember {
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
    }
    var name by remember { mutableStateOf(defaultName) }
    var aspectRatio by remember { mutableStateOf(AspectRatioPreset.RATIO_16_9) }
    var fps by remember { mutableStateOf(30.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Create New Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Aspect Ratio",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = aspectRatio == preset,
                            onClick = { aspectRatio = preset },
                            label = { Text(preset.label) },
                        )
                    }
                }
                Text(
                    text = "Frame Rate${if (supports4k) " • 4K HW Supported" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24.0, 30.0, 60.0).forEach { rate ->
                        FilterChip(
                            selected = fps == rate,
                            onClick = { fps = rate },
                            label = { Text("${rate.toInt()} fps") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val settings = ProjectSettings(
                        width = aspectRatio.width,
                        height = aspectRatio.height,
                        frameRate = fps,
                        aspectRatio = aspectRatio,
                    )
                    onCreate(name, settings)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DeviceCapabilitiesDialog(
    profile: DeviceCapabilityProfile,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("Device Capability Profiler") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${profile.manufacturer} ${profile.model} (Android ${profile.androidVersion}, API ${profile.apiLevel})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "CPU cores: ${profile.cpuCores} • RAM: ${profile.availableRamMb}/${profile.totalRamMb} MB • Storage free: ${profile.availableStorageMb} MB • HDR10: ${if (profile.supportsHdr10Pipeline) "Supported" else "SDR Only"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                profile.codecs.forEach { cap ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ZenkaiSurfaceElevated)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = cap.codec.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Dec: ${if (cap.hasHardwareDecoder) "HW" else if (cap.hasSoftwareDecoder) "SW" else "No"} (${cap.maxDecodeWidth}x${cap.maxDecodeHeight}) • Enc: ${if (cap.hasHardwareEncoder) "HW" else if (cap.hasSoftwareEncoder) "SW" else "No"} (${cap.maxEncodeWidth}x${cap.maxEncodeHeight})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cap.hasHardwareEncoder) ZenkaiSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
