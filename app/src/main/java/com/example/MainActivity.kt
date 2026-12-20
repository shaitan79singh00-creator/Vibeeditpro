package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.ExportSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.CineForgeTheme
import com.example.ui.theme.StudioObsidian
import com.example.viewmodel.AppScreen
import com.example.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CineForgeTheme {
                val context = LocalContext.current
                val viewModel: EditorViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val recentExports by viewModel.recentExports.collectAsStateWithLifecycle()
                val recentDrafts by viewModel.recentDrafts.collectAsStateWithLifecycle()

                // Zero-permission Android Photo Picker for videos
                val videoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri: Uri? ->
                    if (uri != null) viewModel.importVideo(uri)
                }

                // Zero-permission Android Photo Picker for custom brand logo images
                val logoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri: Uri? ->
                    if (uri != null) viewModel.setCustomLogo(uri)
                }

                // SAF document picker for optional background music audio tracks
                val musicPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri: Uri? ->
                    if (uri != null) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        } catch (_: SecurityException) {
                        }
                        viewModel.setBgMusic(uri)
                    }
                }

                LaunchedEffect(uiState.toastMessage) {
                    val msg = uiState.toastMessage
                    if (msg != null) {
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        viewModel.consumeToast()
                    }
                }

                val launchShareVideo: (Uri, String) -> Unit = { uri, mime ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = if (mime == "video/quicktime") "video/mp4" else mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(Intent.createChooser(shareIntent, "Share Video"))
                    } catch (_: Exception) {
                        Toast.makeText(context, "No app available to share video", Toast.LENGTH_SHORT).show()
                    }
                }

                val launchPlayVideo: (Uri, String) -> Unit = { uri, mime ->
                    val playIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, if (mime == "video/quicktime") "video/mp4" else mime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(playIntent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "No video player found", Toast.LENGTH_SHORT).show()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = StudioObsidian,
                ) {
                    Crossfade(
                        targetState = uiState.screen,
                        label = "app_screen_transition",
                    ) { screen ->
                        when (screen) {
                            AppScreen.Home -> {
                                HomeScreen(
                                    recentExports = recentExports,
                                    recentDrafts = recentDrafts,
                                    onImportVideo = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    onExploreStudio = viewModel::openDemoStudio,
                                    onOpenDraft = { draft ->
                                        runCatching { Uri.parse(draft.videoUriString) }
                                            .onSuccess { viewModel.importVideo(it) }
                                    },
                                    onDeleteDraft = viewModel::deleteDraft,
                                    onShareExport = { record ->
                                        runCatching { Uri.parse(record.outputUriString) }
                                            .onSuccess { launchShareVideo(it, "video/mp4") }
                                    },
                                    onPlayExport = { record ->
                                        runCatching { Uri.parse(record.outputUriString) }
                                            .onSuccess { launchPlayVideo(it, "video/mp4") }
                                    },
                                    onDeleteExport = viewModel::deleteExportRecord,
                                )
                            }
                            AppScreen.Editor -> {
                                EditorScreen(
                                    state = uiState,
                                    viewModel = viewModel,
                                    onPickVideo = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    onPickBgMusic = {
                                        musicPickerLauncher.launch(arrayOf("audio/*"))
                                    },
                                    onPickCustomLogo = {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                )
                            }
                        }
                    }

                    if (uiState.showExportSheet) {
                        ExportSheet(
                            state = uiState,
                            onDismiss = viewModel::closeExportSheet,
                            onSelectResolution = viewModel::setExportResolution,
                            onSelectFormat = viewModel::setExportFormat,
                            onSelectQuality = viewModel::setExportQuality,
                            onSelectFps = viewModel::setExportFps,
                            onToggleWatermark = viewModel::setWatermarkEnabled,
                            onStartExport = viewModel::startExport,
                            onCancelExport = viewModel::cancelExport,
                            onImportVideo = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onShareExported = launchShareVideo,
                            onPlayExported = launchPlayVideo,
                        )
                    }
                }
            }
        }
    }
}
