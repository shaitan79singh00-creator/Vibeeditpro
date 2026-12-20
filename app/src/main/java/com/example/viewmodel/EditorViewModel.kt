package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CineForgeDatabase
import com.example.data.ExportRecord
import com.example.data.ProjectDraft
import com.example.engine.VideoExportEngine
import com.example.model.AspectRatioPreset
import com.example.model.AudioSettings
import com.example.model.ColorAdjustments
import com.example.model.EditorTab
import com.example.model.EffectSettings
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.ExportResolution
import com.example.model.ExportSettings
import com.example.model.ExportStatus
import com.example.model.FilterPreset
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.VideoMetadata
import com.example.model.WatermarkPosition
import com.example.model.WatermarkSettings
import com.example.model.WatermarkStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppScreen {
    data object Home : AppScreen
    data object Editor : AppScreen
}

data class EditorUiState(
    val screen: AppScreen = AppScreen.Home,
    val video: VideoMetadata = VideoMetadata(),
    val previewThumbnail: Bitmap? = null,
    val activeTab: EditorTab = EditorTab.AUDIO,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 15_000L,
    val playbackSpeed: Float = 1.0f,
    val rotationDegrees: Int = 0,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.ORIGINAL,
    val audio: AudioSettings = AudioSettings(),
    val color: ColorAdjustments = ColorAdjustments(),
    val effects: EffectSettings = EffectSettings(),
    val watermark: WatermarkSettings = WatermarkSettings(),
    val exportSettings: ExportSettings = ExportSettings(),
    val exportStatus: ExportStatus = ExportStatus.Idle,
    val showExportSheet: Boolean = false,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val toastMessage: String? = null,
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = CineForgeDatabase.getInstance(application)
    private val dao = db.studioDao()
    private val exportEngine = VideoExportEngine(application)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val recentExports: StateFlow<List<ExportRecord>> = dao.observeExports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentDrafts: StateFlow<List<ProjectDraft>> = dao.observeDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun importVideo(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            // Persist read permission safely when returned by document picker
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Photo Picker URIs are session-scoped and may throw here — safe to ignore
            }

            val meta = withContext(Dispatchers.IO) { extractVideoMetadata(uri) }
            val thumb = withContext(Dispatchers.IO) { extractFrameThumbnail(uri) }

            _uiState.update {
                it.copy(
                    screen = AppScreen.Editor,
                    video = meta,
                    previewThumbnail = thumb,
                    trimStartMs = 0L,
                    trimEndMs = meta.durationMs.coerceAtLeast(1_000L),
                    currentPositionMs = 0L,
                    playbackSpeed = 1.0f,
                    rotationDegrees = 0,
                    aspectRatio = AspectRatioPreset.ORIGINAL,
                    exportStatus = ExportStatus.Idle,
                    isPlaying = true,
                    toastMessage = "Loaded: ${meta.displayName}",
                )
            }
            saveDraftSnapshot()
        }
    }

    fun openDemoStudio() {
        _uiState.update {
            it.copy(
                screen = AppScreen.Editor,
                video = VideoMetadata(
                    uri = null,
                    displayName = "Studio Sample",
                    durationMs = 15_000L,
                    width = 1920,
                    height = 1080,
                    isRealVideo = false,
                ),
                previewThumbnail = null,
                trimStartMs = 0L,
                trimEndMs = 15_000L,
                currentPositionMs = 0L,
                isPlaying = true,
                exportStatus = ExportStatus.Idle,
            )
        }
    }

    fun navigateHome() {
        saveDraftSnapshot()
        _uiState.update {
            it.copy(
                screen = AppScreen.Home,
                isPlaying = false,
                showExportSheet = false,
            )
        }
    }

    fun selectTab(tab: EditorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun updatePlaybackPosition(posMs: Long) {
        _uiState.update { it.copy(currentPositionMs = posMs) }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val duration = _uiState.value.video.durationMs.coerceAtLeast(1_000L)
        val safeStart = startMs.coerceIn(0L, duration - 500L)
        val safeEnd = endMs.coerceIn(safeStart + 500L, duration)
        _uiState.update {
            it.copy(
                trimStartMs = safeStart,
                trimEndMs = safeEnd,
                currentPositionMs = it.currentPositionMs.coerceIn(safeStart, safeEnd),
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.update { it.copy(playbackSpeed = speed.coerceIn(0.5f, 2.0f)) }
    }

    fun rotate90() {
        _uiState.update { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        _uiState.update { it.copy(aspectRatio = preset) }
    }

    // Audio Controls
    fun setVoiceVolume(volume: Float) {
        _uiState.update {
            it.copy(
                audio = it.audio.copy(
                    voiceVolume = volume.coerceIn(0f, 2.0f),
                    isMuted = if (volume > 0.01f) false else it.audio.isMuted,
                )
            )
        }
    }

    fun toggleMute() {
        _uiState.update { it.copy(audio = it.audio.copy(isMuted = !it.audio.isMuted)) }
    }

    fun setVoiceBoost(boost: Float) {
        _uiState.update { it.copy(audio = it.audio.copy(voiceBoost = boost.coerceIn(0f, 1f))) }
    }

    fun setFadeIn(sec: Float) {
        _uiState.update { it.copy(audio = it.audio.copy(fadeInSec = sec.coerceIn(0f, 3f))) }
    }

    fun setFadeOut(sec: Float) {
        _uiState.update { it.copy(audio = it.audio.copy(fadeOutSec = sec.coerceIn(0f, 3f))) }
    }

    fun setBgMusic(uri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { queryDisplayName(uri) ?: "Music Track" }
            _uiState.update {
                it.copy(
                    audio = it.audio.copy(bgMusicUri = uri, bgMusicName = name),
                    toastMessage = "Added track: $name",
                )
            }
        }
    }

    fun clearBgMusic() {
        _uiState.update { it.copy(audio = it.audio.copy(bgMusicUri = null, bgMusicName = null)) }
    }

    fun setBgMusicVolume(volume: Float) {
        _uiState.update { it.copy(audio = it.audio.copy(bgMusicVolume = volume.coerceIn(0f, 1.5f))) }
    }

    // Filters & Color Adjustments
    fun selectFilter(preset: FilterPreset) {
        _uiState.update { it.copy(color = it.color.copy(filterPreset = preset)) }
    }

    fun setFilterIntensity(intensity: Float) {
        _uiState.update { it.copy(color = it.color.copy(filterIntensity = intensity.coerceIn(0f, 1f))) }
    }

    fun setBrightness(value: Float) {
        _uiState.update { it.copy(color = it.color.copy(brightness = value.coerceIn(-1f, 1f))) }
    }

    fun setContrast(value: Float) {
        _uiState.update { it.copy(color = it.color.copy(contrast = value.coerceIn(0.5f, 1.8f))) }
    }

    fun setSaturation(value: Float) {
        _uiState.update { it.copy(color = it.color.copy(saturation = value.coerceIn(0f, 2f))) }
    }

    fun setWarmth(value: Float) {
        _uiState.update { it.copy(color = it.color.copy(warmth = value.coerceIn(-1f, 1f))) }
    }

    // Effects & Transitions
    fun selectEffect(effect: VideoEffectType) {
        _uiState.update { it.copy(effects = it.effects.copy(effect = effect)) }
    }

    fun setEffectIntensity(value: Float) {
        _uiState.update { it.copy(effects = it.effects.copy(effectIntensity = value.coerceIn(0f, 1f))) }
    }

    fun selectTransition(transition: TransitionType) {
        _uiState.update { it.copy(effects = it.effects.copy(transition = transition)) }
    }

    fun setTransitionDuration(sec: Float) {
        _uiState.update { it.copy(effects = it.effects.copy(transitionDurationSec = sec.coerceIn(0.3f, 3.0f))) }
    }

    fun toggleTransitionIntro() {
        _uiState.update { it.copy(effects = it.effects.copy(applyTransitionIntro = !it.effects.applyTransitionIntro)) }
    }

    fun toggleTransitionOutro() {
        _uiState.update { it.copy(effects = it.effects.copy(applyTransitionOutro = !it.effects.applyTransitionOutro)) }
    }

    // Custom Branding & Watermark
    fun setWatermarkEnabled(enabled: Boolean) {
        _uiState.update { it.copy(watermark = it.watermark.copy(enabled = enabled)) }
    }

    fun setIncludeAppLogo(include: Boolean) {
        _uiState.update { it.copy(watermark = it.watermark.copy(includeAppLogo = include)) }
    }

    fun setCustomLogo(uri: Uri?) {
        _uiState.update {
            it.copy(
                watermark = it.watermark.copy(customLogoUri = uri, includeAppLogo = true, enabled = true),
                toastMessage = if (uri != null) "Custom logo applied" else "Using CineForge emblem",
            )
        }
    }

    fun setBrandText(text: String) {
        _uiState.update { it.copy(watermark = it.watermark.copy(brandText = text.take(28))) }
    }

    fun setWatermarkPosition(position: WatermarkPosition) {
        _uiState.update { it.copy(watermark = it.watermark.copy(position = position)) }
    }

    fun setWatermarkStyle(style: WatermarkStyle) {
        _uiState.update { it.copy(watermark = it.watermark.copy(style = style)) }
    }

    fun setWatermarkOpacity(opacity: Float) {
        _uiState.update { it.copy(watermark = it.watermark.copy(opacity = opacity.coerceIn(0.15f, 1.0f))) }
    }

    fun setWatermarkScale(scale: Float) {
        _uiState.update { it.copy(watermark = it.watermark.copy(scale = scale.coerceIn(0.5f, 1.8f))) }
    }

    fun resetAllEdits() {
        _uiState.update {
            it.copy(
                playbackSpeed = 1.0f,
                rotationDegrees = 0,
                aspectRatio = AspectRatioPreset.ORIGINAL,
                audio = AudioSettings(),
                color = ColorAdjustments(),
                effects = EffectSettings(),
                watermark = WatermarkSettings(),
                trimStartMs = 0L,
                trimEndMs = it.video.durationMs,
                toastMessage = "All edits reset",
            )
        }
    }

    // Export Controls
    fun openExportSheet() {
        _uiState.update {
            it.copy(
                showExportSheet = true,
                isPlaying = false,
                exportStatus = if (it.exportStatus is ExportStatus.Success || it.exportStatus is ExportStatus.Error) {
                    ExportStatus.Idle
                } else {
                    it.exportStatus
                },
            )
        }
    }

    fun closeExportSheet() {
        if (_uiState.value.exportStatus !is ExportStatus.Exporting) {
            _uiState.update { it.copy(showExportSheet = false) }
        }
    }

    fun setExportResolution(res: ExportResolution) {
        _uiState.update { it.copy(exportSettings = it.exportSettings.copy(resolution = res)) }
    }

    fun setExportFormat(format: ExportFormat) {
        _uiState.update { it.copy(exportSettings = it.exportSettings.copy(format = format)) }
    }

    fun setExportQuality(quality: ExportQuality) {
        _uiState.update { it.copy(exportSettings = it.exportSettings.copy(quality = quality)) }
    }

    fun setExportFps(fps: Int) {
        _uiState.update { it.copy(exportSettings = it.exportSettings.copy(fps = fps)) }
    }

    fun startExport() {
        val state = _uiState.value
        val uri = state.video.uri
        if (uri == null || !state.video.isRealVideo) {
            _uiState.update {
                it.copy(
                    exportStatus = ExportStatus.Error(
                        "Import a video from your gallery first to export a real edited file."
                    )
                )
            }
            return
        }

        val request = VideoExportEngine.ExportRequest(
            inputUri = uri,
            sourceWidth = state.video.width,
            sourceHeight = state.video.height,
            trimStartMs = state.trimStartMs,
            trimEndMs = state.trimEndMs,
            playbackSpeed = state.playbackSpeed,
            aspectRatio = state.aspectRatio,
            rotationDegrees = state.rotationDegrees,
            audioSettings = state.audio,
            colorAdjustments = state.color,
            effectSettings = state.effects,
            watermarkSettings = state.watermark,
            exportSettings = state.exportSettings,
        )

        exportEngine.startExport(
            scope = viewModelScope,
            request = request,
            onProgress = { percent, stage ->
                _uiState.update { it.copy(exportStatus = ExportStatus.Exporting(percent, stage)) }
            },
            onSuccess = { outputPath, shareUri, sizeBytes ->
                _uiState.update {
                    it.copy(
                        exportStatus = ExportStatus.Success(
                            outputPath = outputPath,
                            shareUri = shareUri,
                            fileSizeBytes = sizeBytes,
                            resolutionLabel = state.exportSettings.resolution.label,
                            formatLabel = state.exportSettings.format.label,
                        )
                    )
                }
                viewModelScope.launch {
                    dao.insertExport(
                        ExportRecord(
                            title = state.video.displayName,
                            outputUriString = shareUri.toString(),
                            filePath = outputPath,
                            resolutionLabel = state.exportSettings.resolution.label,
                            formatLabel = state.exportSettings.format.label,
                            durationMs = (state.trimEndMs - state.trimStartMs).coerceAtLeast(500L),
                            fileSizeBytes = sizeBytes,
                            filterName = state.color.filterPreset.displayName,
                            watermarkEnabled = state.watermark.enabled,
                        )
                    )
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(exportStatus = ExportStatus.Error(msg)) }
            },
        )
    }

    fun cancelExport() {
        exportEngine.cancel()
        _uiState.update { it.copy(exportStatus = ExportStatus.Idle) }
    }

    fun deleteExportRecord(id: Long) {
        viewModelScope.launch { dao.deleteExport(id) }
    }

    fun deleteDraft(uriString: String) {
        viewModelScope.launch { dao.deleteDraft(uriString) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun saveDraftSnapshot() {
        val state = _uiState.value
        val uri = state.video.uri ?: return
        if (!state.video.isRealVideo) return
        viewModelScope.launch {
            dao.upsertDraft(
                ProjectDraft(
                    videoUriString = uri.toString(),
                    title = state.video.displayName,
                    durationMs = state.video.durationMs,
                    width = state.video.width,
                    height = state.video.height,
                    filterName = state.color.filterPreset.displayName,
                    voiceVolume = state.audio.voiceVolume,
                    effectName = state.effects.effect.displayName,
                    transitionName = state.effects.transition.displayName,
                    watermarkText = state.watermark.brandText,
                    watermarkEnabled = state.watermark.enabled,
                )
            )
        }
    }

    private fun extractVideoMetadata(uri: Uri): VideoMetadata {
        val retriever = MediaMetadataRetriever()
        var durationMs = 10_000L
        var width = 1280
        var height = 720
        try {
            retriever.setDataSource(getApplication(), uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(500L) ?: 10_000L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        val name = queryDisplayName(uri) ?: "Studio Video"
        return VideoMetadata(
            uri = uri,
            displayName = name,
            durationMs = durationMs,
            width = width,
            height = height,
            isRealVideo = true,
        )
    }

    private fun extractFrameThumbnail(uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(getApplication(), uri)
            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        exportEngine.cancel()
        super.onCleared()
    }
}
