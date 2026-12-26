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
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkai.editor.BuildConfig
import com.zenkai.editor.EditorUiState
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
                    Column {
                        Text(
                            text = "ZENKAI STUDIO",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Video Editor v${BuildConfig.VERSION_NAME} • Offline-First",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDeviceDiagnostics = true }) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Device Capabilities",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ZenkaiAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Project")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            uiState.deviceProfile?.let { profile ->
                DeviceSummaryBanner(
                    profile = profile,
                    onClick = { showDeviceDiagnostics = true },
                )
                Spacer(Modifier.height(16.dp))
            }

            if (uiState.projects.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No projects yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create a non-destructive project or share a recording from Zenkai Screen Recorder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ZenkaiAccent),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("New Project")
                        }
                    }
                }
            } else {
                Text(
                    text = "PROJECTS (${uiState.projects.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.projects, key = { it.id }) { summary ->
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
private fun DeviceSummaryBanner(
    profile: DeviceCapabilityProfile,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${profile.manufacturer} ${profile.model} • ${profile.performanceTier.name}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "RAM ${profile.availableRamMb}/${profile.totalRamMb} MB • 4K HW: ${if (profile.supports4kExport) "Yes" else "No"} • Thermal: ${profile.thermalState.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "Details",
            style = MaterialTheme.typography.labelMedium,
            color = ZenkaiAccent,
        )
    }
}

@Composable
private fun ProjectRow(
    summary: ProjectSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ZenkaiSurface)
            .border(1.dp, ZenkaiBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${summary.clipCount} clip(s) • ${formatTimecode(summary.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete Project",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    var name by remember { mutableStateOf("New Edit") }
    var preset by remember { mutableStateOf(0) } // 0=1080p30, 1=1080p60, 2=4K30

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZenkaiSurface,
        title = { Text("New Project") },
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
                    text = "Timeline Profile",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preset == 0,
                        onClick = { preset = 0 },
                        label = { Text("1080p 30") },
                    )
                    FilterChip(
                        selected = preset == 1,
                        onClick = { preset = 1 },
                        label = { Text("1080p 60") },
                    )
                    FilterChip(
                        selected = preset == 2,
                        onClick = { preset = 2 },
                        label = { Text(if (supports4k) "4K 30" else "4K (SW)") },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val settings = when (preset) {
                        1 -> ProjectSettings(width = 1920, height = 1080, frameRate = 60.0)
                        2 -> ProjectSettings(width = 3840, height = 2160, frameRate = 30.0)
                        else -> ProjectSettings(width = 1920, height = 1080, frameRate = 30.0)
                    }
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
                    text = "CPU cores: ${profile.cpuCores} • Storage free: ${profile.availableStorageMb} MB • HDR10: ${if (profile.supportsHdr10Pipeline) "Supported" else "SDR Only"}",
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
