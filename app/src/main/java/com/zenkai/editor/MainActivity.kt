package com.zenkai.editor

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.zenkai.editor.integrations.zenkai.ZenkaiEcosystemHandoff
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

                val importLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        viewModel.importMediaUris(uris)
                    }
                }

                val activeProject = uiState.activeProject
                if (activeProject == null) {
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
                        onBack = viewModel::closeActiveProject,
                        onImportClick = {
                            importLauncher.launch(arrayOf("video/*", "audio/*", "image/*"))
                        },
                        onAddTextOverlay = { text, durationMs ->
                            viewModel.addTextOverlayAtPlayhead(text, durationMs)
                        },
                        onTogglePlayPause = viewModel.previewEngine::togglePlayPause,
                        onSeek = viewModel.previewEngine::seekToTimelineMs,
                        onSelectClip = viewModel::selectClip,
                        onSplitClip = viewModel::splitSelectedClipAtPlayhead,
                        onTrimStart = { delta -> viewModel.trimSelectedClip(deltaStartMs = delta) },
                        onTrimEnd = { delta -> viewModel.trimSelectedClip(deltaEndMs = delta) },
                        onSetClipSpeed = viewModel::setSelectedClipSpeed,
                        onSetClipTransform = viewModel::setSelectedClipTransform,
                        onSetClipColorGrade = viewModel::setSelectedClipColorGrade,
                        onToggleMuteClip = viewModel::toggleMuteSelectedClip,
                        onDeleteClip = viewModel::deleteSelectedClip,
                        onAddMarker = viewModel::addMarkerAtPlayhead,
                        onAddTrack = viewModel::addTrack,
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
