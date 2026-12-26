package com.zenkai.editor

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zenkai.editor.integrations.zenkai.ZenkaiEcosystemHandoff
import com.zenkai.editor.ui.components.StudioOrientationMode
import com.zenkai.editor.ui.screens.EditorStudioScreen
import com.zenkai.editor.ui.screens.ProjectsHubScreen
import com.zenkai.editor.ui.theme.ZenkaiEditorTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            ZenkaiEcosystemHandoff.parseIntent(intent)?.let { handoff ->
                viewModel.handleEcosystemHandoff(handoff)
            }
        }

        setContent {
            ZenkaiEditorTheme {
                val uiState by viewModel.uiState.collectAsState()
                val previewState by viewModel.previewState.collectAsState()
                var orientationMode by remember { mutableStateOf(StudioOrientationMode.AUTO) }

                val videoImportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) viewModel.importMediaUris(uris)
                }

                val audioImportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) viewModel.importMediaUris(uris)
                }

                val activeProject = uiState.activeProject
                if (activeProject == null) {
                    if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                    ProjectsHubScreen(
                        uiState = uiState,
                        onCreateProject = { name, settings ->
                            viewModel.createProject(name, settings)
                        },
                        onOpenProject = viewModel::openProject,
                        onDeleteProject = viewModel::deleteProject,
                        onResolveRecovery = viewModel::resolveRecovery,
                    )
                } else {
                    EditorStudioScreen(
                        project = activeProject,
                        uiState = uiState,
                        previewState = previewState,
                        player = viewModel.previewEngine.player,
                        orientationMode = orientationMode,
                        onToggleOrientation = {
                            val next = when (orientationMode) {
                                StudioOrientationMode.AUTO -> StudioOrientationMode.LANDSCAPE
                                StudioOrientationMode.LANDSCAPE -> StudioOrientationMode.PORTRAIT
                                StudioOrientationMode.PORTRAIT -> StudioOrientationMode.AUTO
                            }
                            orientationMode = next
                            requestedOrientation = when (next) {
                                StudioOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                StudioOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                StudioOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            }
                        },
                        onSelectOrientation = { mode ->
                            orientationMode = mode
                            requestedOrientation = when (mode) {
                                StudioOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                StudioOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                StudioOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            }
                        },
                        onUpdateProjectSettings = viewModel::updateProjectSettings,
                        onBack = {
                            orientationMode = StudioOrientationMode.AUTO
                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            viewModel.closeActiveProject()
                        },
                        onImportVideoClick = {
                            videoImportLauncher.launch(arrayOf("video/*", "image/*"))
                        },
                        onImportAudioClick = {
                            audioImportLauncher.launch(arrayOf("audio/*"))
                        },
                        onAddTextOverlay = { text, durationMs, colorArgb ->
                            viewModel.addTextOverlayAtPlayhead(text, durationMs, colorArgb)
                        },
                        onTogglePlayPause = viewModel.previewEngine::togglePlayPause,
                        onSeek = viewModel.previewEngine::seekToTimelineMs,
                        onSelectClip = viewModel::selectClip,
                        onSelectPlayheadClip = viewModel::selectClipAtPlayhead,
                        onSplitClip = viewModel::splitSelectedClipAtPlayhead,
                        onDuplicateClip = viewModel::duplicateSelectedClip,
                        onTrimClipStart = { clipId, deltaMs ->
                            viewModel.trimClip(clipId, deltaStartMs = deltaMs)
                        },
                        onTrimClipEnd = { clipId, deltaMs ->
                            viewModel.trimClip(clipId, deltaEndMs = deltaMs)
                        },
                        onSetClipSpeed = viewModel::setSelectedClipSpeed,
                        onSetClipVolume = viewModel::setSelectedClipVolume,
                        onSetClipTransform = viewModel::setSelectedClipTransform,
                        onSetClipColorGrade = viewModel::setSelectedClipColorGrade,
                        onSetAspectRatio = viewModel::setAspectRatio,
                        onDeleteClip = viewModel::deleteSelectedClip,
                        onAddMarker = viewModel::addMarkerAtPlayhead,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onQualityModeChange = viewModel::setPreviewQuality,
                        onStartExport = viewModel::startExport,
                        onCancelExport = viewModel::cancelExport,
                        onResetExport = viewModel::resetExportStatus,
                        onClearMessage = viewModel::clearStatusMessage,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        ZenkaiEcosystemHandoff.parseIntent(intent)?.let { handoff ->
            viewModel.handleEcosystemHandoff(handoff)
        }
    }
}
