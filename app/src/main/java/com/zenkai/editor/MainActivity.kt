package com.zenkai.editor

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.zenkai.editor.integrations.zenkai.ZenkaiEcosystemHandoff
import com.zenkai.editor.ui.components.ActiveBrowserMode
import com.zenkai.editor.ui.components.StudioOrientationMode
import com.zenkai.editor.ui.screens.EditorStudioScreen
import com.zenkai.editor.ui.screens.ProjectsHubScreen
import com.zenkai.editor.ui.theme.ZenkaiEditorTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EditorViewModel by viewModels()

    private fun requiredMediaPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_AUDIO,
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    private fun hasAnyMediaPermission(): Boolean =
        requiredMediaPermissions().any { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }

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
                var hasMediaPermission by remember { mutableStateOf(hasAnyMediaPermission()) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                ) { results ->
                    hasMediaPermission = results.values.any { it } || hasAnyMediaPermission()
                    if (hasMediaPermission) {
                        viewModel.refreshMediaLibrary()
                    }
                }

                val videoImportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        viewModel.importMediaUris(uris)
                        viewModel.closeBrowser()
                    }
                }

                val audioImportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        viewModel.importMediaUris(uris)
                        viewModel.closeBrowser()
                    }
                }

                val activeProject = uiState.activeProject

                // True physical-sensor auto-rotate inside the editor:
                // SCREEN_ORIENTATION_SENSOR follows phone tilt automatically even when system auto-rotate is off.
                LaunchedEffect(activeProject != null, uiState.orientationMode) {
                    requestedOrientation = if (activeProject == null) {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    } else {
                        when (uiState.orientationMode) {
                            StudioOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                            StudioOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            StudioOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }
                }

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
                        orientationMode = uiState.orientationMode,
                        onToggleOrientation = { viewModel.cycleOrientationMode() },
                        onSelectOrientation = viewModel::setOrientationMode,
                        onUpdateProjectSettings = viewModel::updateProjectSettings,
                        onSetActiveInspector = viewModel::setActiveInspector,
                        onSetTimelineZoom = viewModel::setTimelineZoom,
                        onToggleTimelineExpanded = viewModel::toggleTimelineExpanded,
                        onToggleFullscreenPreview = viewModel::toggleFullscreenPreview,
                        onBack = {
                            viewModel.closeBrowser()
                            viewModel.setOrientationMode(StudioOrientationMode.AUTO)
                            viewModel.closeActiveProject()
                        },
                        onImportVideoClick = {
                            viewModel.openBrowser(ActiveBrowserMode.MEDIA)
                        },
                        onImportAudioClick = {
                            viewModel.openBrowser(ActiveBrowserMode.AUDIO)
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
                        onSetClipAudioFades = viewModel::setSelectedClipAudioFades,
                        onSetClipTransition = viewModel::setSelectedClipTransition,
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
                        hasMediaPermission = hasMediaPermission,
                        loadMediaThumbnail = { item -> viewModel.mediaLibrary.loadThumbnail(item) },
                        onRequestMediaPermission = {
                            permissionLauncher.launch(requiredMediaPermissions())
                        },
                        onOpenSystemVideoPicker = {
                            videoImportLauncher.launch(arrayOf("video/*", "image/*"))
                        },
                        onOpenSystemAudioPicker = {
                            audioImportLauncher.launch(arrayOf("audio/*"))
                        },
                        onPickMediaUri = { uri ->
                            viewModel.importMediaUris(listOf(uri))
                        },
                        onCloseBrowser = viewModel::closeBrowser,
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
