package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.AspectRatioPreset
import com.example.model.AudioSettings
import com.example.model.ColorAdjustments
import com.example.model.EffectSettings
import com.example.model.ExportSettings
import com.example.model.WatermarkSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class VideoExportEngine(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private var progressJob: Job? = null

    data class ExportRequest(
        val inputUri: Uri,
        val sourceWidth: Int,
        val sourceHeight: Int,
        val trimStartMs: Long,
        val trimEndMs: Long,
        val playbackSpeed: Float,
        val aspectRatio: AspectRatioPreset,
        val rotationDegrees: Int,
        val audioSettings: AudioSettings,
        val colorAdjustments: ColorAdjustments,
        val effectSettings: EffectSettings,
        val watermarkSettings: WatermarkSettings,
        val exportSettings: ExportSettings,
    )

    fun startExport(
        scope: CoroutineScope,
        request: ExportRequest,
        onProgress: (percent: Int, stageLabel: String) -> Unit,
        onSuccess: (outputPath: String, shareUri: Uri, fileSizeBytes: Long) -> Unit,
        onError: (message: String) -> Unit,
    ) {
        cancel()

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val ext = request.exportSettings.format.extension
        val safePrefix = request.exportSettings.fileNamePrefix
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .ifEmpty { "CineForge" }
        val fileName = "${safePrefix}_${request.exportSettings.resolution.label}_$stamp.$ext"
        val outputFile = File(exportsDir, fileName)

        val trimmedDurationMs = (request.trimEndMs - request.trimStartMs).coerceAtLeast(500L)

        // Build input MediaItem with trim clipping
        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(request.trimStartMs.coerceAtLeast(0L))
            .setEndPositionMs(request.trimEndMs.coerceAtLeast(request.trimStartMs + 500L))
            .build()
        val mediaItem = MediaItem.Builder()
            .setUri(request.inputUri)
            .setClippingConfiguration(clipping)
            .build()

        // Build real audio processor (voice volume 0..200%, clarity boost, fades)
        val audioProcessor = VolumeGainAudioProcessor(
            gain = if (request.audioSettings.isMuted) 0f else request.audioSettings.voiceVolume,
            voiceBoost = request.audioSettings.voiceBoost,
            fadeInSec = request.audioSettings.fadeInSec,
            fadeOutSec = request.audioSettings.fadeOutSec,
            totalDurationMs = trimmedDurationMs,
        )

        val videoEffects = VideoEffectsFactory.buildExportEffects(
            context = context,
            colorAdjustments = request.colorAdjustments,
            effectSettings = request.effectSettings,
            aspectRatio = request.aspectRatio,
            rotationDegrees = request.rotationDegrees,
            watermark = request.watermarkSettings,
            resolution = request.exportSettings.resolution,
            trimmedDurationMs = trimmedDurationMs,
            sourceWidth = request.sourceWidth,
            sourceHeight = request.sourceHeight,
        )

        val effects = Effects(
            /* audioProcessors = */ if (request.audioSettings.isMuted) emptyList() else listOf(audioProcessor),
            /* videoEffects = */ videoEffects,
        )

        val editedMediaItem = EditedMediaItem.Builder(mediaItem)
            .setRemoveAudio(request.audioSettings.isMuted)
            .setFrameRate(request.exportSettings.fps)
            .setEffects(effects)
            .build()

        val videoMimeType = when (request.exportSettings.format.videoMimeType) {
            MimeTypes.VIDEO_H265 -> MimeTypes.VIDEO_H265
            else -> MimeTypes.VIDEO_H264
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(videoMimeType)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
                    progressJob?.cancel()
                    activeTransformer = null
                    scope.launch {
                        val savedPath = withContext(Dispatchers.IO) {
                            copyToGalleryMediaStore(outputFile, fileName, request.exportSettings.format.mimeType)
                                ?: outputFile.absolutePath
                        }
                        val shareUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            outputFile,
                        )
                        val sizeBytes = outputFile.length().coerceAtLeast(0L)
                        onProgress(100, "Saved to Movies/CineForge")
                        onSuccess(savedPath, shareUri, sizeBytes)
                    }
                }

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    progressJob?.cancel()
                    activeTransformer = null
                    outputFile.delete()
                    val msg = exportException.localizedMessage
                        ?: "Export failed on this device codec. Try MP4 (H.264) or 1080p."
                    onError(msg)
                }
            })
            .build()

        activeTransformer = transformer
        onProgress(2, "Preparing timeline & effects…")

        try {
            transformer.start(editedMediaItem, outputFile.absolutePath)
        } catch (e: Exception) {
            activeTransformer = null
            outputFile.delete()
            onError(e.localizedMessage ?: "Unable to start export.")
            return
        }

        val progressHolder = ProgressHolder()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive && activeTransformer != null) {
                val state = activeTransformer?.getProgress(progressHolder) ?: Transformer.PROGRESS_STATE_NOT_STARTED
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val p = progressHolder.progress.coerceIn(1, 99)
                    val stage = when {
                        p < 25 -> "Grading filters & audio gain…"
                        p < 65 -> "Rendering ${request.exportSettings.resolution.label} frames…"
                        p < 90 -> "Burning logo watermark…"
                        else -> "Finalizing ${request.exportSettings.format.extension.uppercase()} file…"
                    }
                    onProgress(p, stage)
                }
                delay(180L)
            }
        }
    }

    fun cancel() {
        progressJob?.cancel()
        progressJob = null
        try {
            activeTransformer?.cancel()
        } catch (_: Exception) {
        }
        activeTransformer = null
    }

    private fun copyToGalleryMediaStore(
        sourceFile: File,
        displayName: String,
        mimeType: String,
    ): String? {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return null
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, if (mimeType == "video/quicktime") "video/mp4" else mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CineForge")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { outStream ->
                sourceFile.inputStream().use { inStream ->
                    inStream.copyTo(outStream)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Movies/CineForge/$displayName"
        } catch (_: Exception) {
            null
        }
    }
}
