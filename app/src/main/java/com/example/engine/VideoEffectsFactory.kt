package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Crop
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.OverlaySettings
import androidx.media3.effect.TextureOverlay
import com.example.model.AspectRatioPreset
import com.example.model.ColorAdjustments
import com.example.model.EffectSettings
import com.example.model.ExportResolution
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.WatermarkPosition
import com.example.model.WatermarkSettings
import com.example.model.toCombinedColorMatrix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Converts CineForge editor settings into real hardware-accelerated Media3 GL video effects
 * for export through Transformer.
 */
@OptIn(UnstableApi::class)
object VideoEffectsFactory {

    fun buildExportEffects(
        context: Context,
        colorAdjustments: ColorAdjustments,
        effectSettings: EffectSettings,
        aspectRatio: AspectRatioPreset,
        rotationDegrees: Int,
        watermark: WatermarkSettings,
        resolution: ExportResolution,
        trimmedDurationMs: Long,
        sourceWidth: Int,
        sourceHeight: Int,
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        // 1. Rotation
        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        if (normalizedRot != 0) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(-normalizedRot.toFloat())
                    .build()
            )
        }

        // 2. Aspect Ratio Crop
        aspectRatio.ratio?.let { targetRatio ->
            val srcW = if (normalizedRot == 90 || normalizedRot == 270) sourceHeight else sourceWidth
            val srcH = if (normalizedRot == 90 || normalizedRot == 270) sourceWidth else sourceHeight
            if (srcW > 0 && srcH > 0) {
                val srcRatio = srcW.toFloat() / srcH.toFloat()
                if (srcRatio > targetRatio * 1.02f) {
                    val cropHalfWidth = (targetRatio / srcRatio).coerceIn(0.2f, 1f)
                    effects.add(Crop(-cropHalfWidth, cropHalfWidth, -1f, 1f))
                } else if (srcRatio < targetRatio * 0.98f) {
                    val cropHalfHeight = (srcRatio / targetRatio).coerceIn(0.2f, 1f)
                    effects.add(Crop(-1f, 1f, -cropHalfHeight, cropHalfHeight))
                }
            }
        }

        // 3. Resolution Scaling
        effects.add(Presentation.createForHeight(resolution.targetHeight))

        // 4. Mirror Flip visual effect
        if (effectSettings.effect == VideoEffectType.MIRROR_FLIP) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setScale(-1f, 1f)
                    .build()
            )
        }

        // 5. Color Grading Matrix + Brightness/Contrast
        val combined = colorAdjustments.toCombinedColorMatrix()
        val glMatrix = androidColorMatrixToGl4x4(combined)
        effects.add(
            RgbMatrix { _, _ -> glMatrix }
        )
        // Map Android offset column average (-75..75) gently to Media3 Brightness (-0.5..0.5)
        val avgOffset = ((combined[4] + combined[9] + combined[14]) / 3f) / 255f
        if (kotlin.math.abs(avgOffset) > 0.01f) {
            effects.add(Brightness(avgOffset.coerceIn(-0.45f, 0.45f)))
        }
        // Extra subtle punch for Drama HDR
        if (colorAdjustments.filterPreset == com.example.model.FilterPreset.DRAMATIC_HDR) {
            effects.add(Contrast(0.12f * colorAdjustments.filterIntensity))
        }

        // 6. Motion Visual Effects (Pulse / Handheld Shake)
        when (effectSettings.effect) {
            VideoEffectType.ZOOM_PULSE -> {
                val amp = 0.03f + 0.09f * effectSettings.effectIntensity
                effects.add(
                    MatrixTransformation { timeUs ->
                        val tSec = timeUs / 1_000_000.0
                        val s = 1f + ((sin(tSec * 2.4) * 0.5 + 0.5) * amp).toFloat()
                        android.graphics.Matrix().apply { postScale(s, s) }
                    }
                )
            }
            VideoEffectType.SHAKE -> {
                val amp = 0.012f + 0.035f * effectSettings.effectIntensity
                effects.add(
                    MatrixTransformation { timeUs ->
                        val tSec = timeUs / 1_000_000.0
                        val dx = (sin(tSec * 11.3) * amp).toFloat()
                        val dy = (cos(tSec * 14.7) * amp * 0.7f).toFloat()
                        android.graphics.Matrix().apply {
                            postScale(1.08f, 1.08f)
                            postTranslate(dx, dy)
                        }
                    }
                )
            }
            else -> Unit
        }

        // 7. Intro / Outro Transitions (Matrix-based: Zoom / Slide / Whip Spin)
        val transDurUs = (effectSettings.transitionDurationSec.coerceIn(0.3f, 3.0f) * 1_000_000f).toLong()
        val totalDurUs = (trimmedDurationMs * 1000L).coerceAtLeast(transDurUs)
        val transition = effectSettings.transition
        val doIntro = effectSettings.applyTransitionIntro && transition != TransitionType.NONE
        val doOutro = effectSettings.applyTransitionOutro && transition != TransitionType.NONE

        if (doIntro || doOutro) {
            when (transition) {
                TransitionType.ZOOM_IN,
                TransitionType.ZOOM_OUT,
                TransitionType.SLIDE_LEFT,
                TransitionType.SLIDE_RIGHT,
                TransitionType.WHIP_SPIN -> {
                    effects.add(
                        MatrixTransformation { timeUs ->
                            val p = computeTransitionProgress(timeUs, totalDurUs, transDurUs, doIntro, doOutro)
                            val matrix = android.graphics.Matrix()
                            if (p < 0.999f) {
                                val ease = 1f - (1f - p) * (1f - p)
                                when (transition) {
                                    TransitionType.ZOOM_IN -> {
                                        val s = 0.4f + 0.6f * ease
                                        matrix.postScale(s, s)
                                    }
                                    TransitionType.ZOOM_OUT -> {
                                        val s = 1.65f - 0.65f * ease
                                        matrix.postScale(s, s)
                                    }
                                    TransitionType.SLIDE_LEFT -> {
                                        matrix.postTranslate((1f - ease) * 1.4f, 0f)
                                    }
                                    TransitionType.SLIDE_RIGHT -> {
                                        matrix.postTranslate(-(1f - ease) * 1.4f, 0f)
                                    }
                                    TransitionType.WHIP_SPIN -> {
                                        val s = 0.6f + 0.4f * ease
                                        matrix.postScale(s, s)
                                        matrix.postRotate((1f - ease) * 28f)
                                    }
                                    else -> Unit
                                }
                            }
                            matrix
                        }
                    )
                }
                else -> Unit
            }
        }

        // 8. Texture Overlays (Vignette, VHS Lines, Fade Black/White transitions, and Watermark Logo!)
        val overlays = mutableListOf<TextureOverlay>()

        if (effectSettings.effect == VideoEffectType.VIGNETTE) {
            val vignetteBmp = createVignetteBitmap(effectSettings.effectIntensity)
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(vignetteBmp))
        } else if (effectSettings.effect == VideoEffectType.VHS_RETRO) {
            val scanBmp = createScanlinesBitmap(effectSettings.effectIntensity)
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(scanBmp))
        } else if (effectSettings.effect == VideoEffectType.LENS_GLOW) {
            val glowBmp = createLensGlowBitmap(effectSettings.effectIntensity)
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(glowBmp))
        }

        if ((doIntro || doOutro) &&
            (transition == TransitionType.FADE_BLACK || transition == TransitionType.FADE_WHITE)
        ) {
            val tintColor = if (transition == TransitionType.FADE_WHITE) Color.WHITE else Color.BLACK
            val fadeBitmap = WatermarkBitmapFactory.createSolidTintOverlay(16, 16, tintColor)
            overlays.add(object : BitmapOverlay() {
                override fun getBitmap(presentationTimeUs: Long): Bitmap = fadeBitmap
                override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
                    val p = computeTransitionProgress(presentationTimeUs, totalDurUs, transDurUs, doIntro, doOutro)
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    return OverlaySettings.Builder()
                        .setAlphaScale(alpha)
                        .build()
                }
            })
        }

        // Burn-in Custom Branding & App Logo Watermark!
        if (watermark.enabled) {
            val watermarkBmp = WatermarkBitmapFactory.createWatermarkBitmap(
                context = context,
                settings = watermark,
                targetVideoHeight = resolution.targetHeight,
            )
            val (anchorX, anchorY) = when (watermark.position) {
                WatermarkPosition.TOP_LEFT -> -0.82f to 0.80f
                WatermarkPosition.TOP_RIGHT -> 0.82f to 0.80f
                WatermarkPosition.CENTER -> 0f to 0f
                WatermarkPosition.BOTTOM_LEFT -> -0.82f to -0.80f
                WatermarkPosition.BOTTOM_RIGHT -> 0.82f to -0.80f
            }
            val overlayAnchorX = when (watermark.position) {
                WatermarkPosition.TOP_LEFT, WatermarkPosition.BOTTOM_LEFT -> -1f
                WatermarkPosition.TOP_RIGHT, WatermarkPosition.BOTTOM_RIGHT -> 1f
                WatermarkPosition.CENTER -> 0f
            }
            val overlayAnchorY = when (watermark.position) {
                WatermarkPosition.TOP_LEFT, WatermarkPosition.TOP_RIGHT -> 1f
                WatermarkPosition.BOTTOM_LEFT, WatermarkPosition.BOTTOM_RIGHT -> -1f
                WatermarkPosition.CENTER -> 0f
            }
            val overlaySettings = OverlaySettings.Builder()
                .setBackgroundFrameAnchor(anchorX, anchorY)
                .setOverlayFrameAnchor(overlayAnchorX, overlayAnchorY)
                .build()
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(watermarkBmp, overlaySettings))
        }

        if (overlays.isNotEmpty()) {
            effects.add(OverlayEffect(overlays))
        }

        return effects
    }

    private fun computeTransitionProgress(
        timeUs: Long,
        totalDurUs: Long,
        transDurUs: Long,
        doIntro: Boolean,
        doOutro: Boolean,
    ): Float {
        var p = 1f
        if (doIntro && timeUs < transDurUs) {
            p = min(p, (timeUs.toFloat() / transDurUs.toFloat()).coerceIn(0f, 1f))
        }
        if (doOutro && totalDurUs > transDurUs && timeUs > totalDurUs - transDurUs) {
            val remaining = (totalDurUs - timeUs).coerceAtLeast(0L)
            p = min(p, (remaining.toFloat() / transDurUs.toFloat()).coerceIn(0f, 1f))
        }
        return p
    }

    private fun androidColorMatrixToGl4x4(m: FloatArray): FloatArray {
        // Android ColorMatrix is row-major 4x5:
        // R' = m[0]*R + m[1]*G + m[2]*B + m[3]*A + m[4]
        // OpenGL RgbMatrix is column-major 4x4 (RGB linear part).
        return floatArrayOf(
            m[0], m[5], m[10], m[15],
            m[1], m[6], m[11], m[16],
            m[2], m[7], m[12], m[17],
            m[3], m[8], m[13], m[18],
        )
    }

    private fun createVignetteBitmap(intensity: Float): Bitmap {
        val w = 320
        val h = 180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val alpha = (intensity.coerceIn(0.2f, 1f) * 200).toInt()
        val grad = RadialGradient(
            w / 2f,
            h / 2f,
            w * 0.62f,
            intArrayOf(Color.TRANSPARENT, Color.argb(alpha / 3, 0, 0, 0), Color.argb(alpha, 0, 0, 0)),
            floatArrayOf(0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
        return bmp
    }

    private fun createScanlinesBitmap(intensity: Float): Bitmap {
        val w = 64
        val h = 240
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            color = Color.argb((intensity.coerceIn(0.2f, 1f) * 85).toInt(), 0, 0, 0)
        }
        var y = 0f
        while (y < h) {
            canvas.drawRect(0f, y, w.toFloat(), y + 1.5f, paint)
            y += 4f
        }
        return bmp
    }

    private fun createLensGlowBitmap(intensity: Float): Bitmap {
        val w = 320
        val h = 180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val alpha = (intensity.coerceIn(0.2f, 1f) * 125).toInt()
        val grad = RadialGradient(
            w * 0.22f,
            h * 0.18f,
            w * 0.55f,
            intArrayOf(Color.argb(alpha, 255, 184, 77), Color.argb(alpha / 3, 255, 130, 50), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
        return bmp
    }
}
