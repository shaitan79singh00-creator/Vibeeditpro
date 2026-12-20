package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.WatermarkSettings
import com.example.model.WatermarkStyle
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Generates crisp, alpha-blended watermark bitmaps combining the CineForge app emblem (or user's
 * custom uploaded logo) and custom brand text for burning into exported videos via Media3.
 */
object WatermarkBitmapFactory {

    fun createWatermarkBitmap(
        context: Context,
        settings: WatermarkSettings,
        targetVideoHeight: Int,
    ): Bitmap {
        val baseScale = (targetVideoHeight / 1080f).coerceIn(0.45f, 2.2f) * settings.scale.coerceIn(0.5f, 1.8f)

        val typeface = try {
            ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }

        val showLogo = settings.includeAppLogo || settings.style == WatermarkStyle.LOGO_ONLY
        val text = if (settings.style == WatermarkStyle.LOGO_ONLY) {
            ""
        } else {
            settings.brandText.trim().ifEmpty { "CineForge" }
        }

        val logoBitmap = if (showLogo) loadLogoBitmap(context, settings.customLogoUri, (58f * baseScale).roundToInt()) else null

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textSize = 30f * baseScale
            color = when (settings.style) {
                WatermarkStyle.GLASS_LIGHT -> Color.rgb(18, 22, 30)
                else -> Color.rgb(245, 248, 252)
            }
            if (settings.style == WatermarkStyle.TEXT_ONLY) {
                setShadowLayer(6f * baseScale, 0f, 2f * baseScale, Color.argb(180, 0, 0, 0))
            }
        }

        val padH = if (settings.style == WatermarkStyle.TEXT_ONLY) 12f * baseScale else 22f * baseScale
        val padV = if (settings.style == WatermarkStyle.TEXT_ONLY) 10f * baseScale else 14f * baseScale
        val gap = if (logoBitmap != null && text.isNotEmpty()) 14f * baseScale else 0f

        val textWidth = if (text.isNotEmpty()) textPaint.measureText(text) else 0f
        val textHeight = if (text.isNotEmpty()) (textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent) else 0f
        val logoW = logoBitmap?.width?.toFloat() ?: 0f
        val logoH = logoBitmap?.height?.toFloat() ?: 0f

        val contentW = logoW + gap + textWidth
        val contentH = max(logoH, textHeight)

        val totalW = (contentW + padH * 2f).roundToInt().coerceAtLeast(16)
        val totalH = (contentH + padV * 2f).roundToInt().coerceAtLeast(16)

        val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val alphaInt = (settings.opacity.coerceIn(0.15f, 1.0f) * 255f).roundToInt()

        val layerPaint = Paint().apply { alpha = alphaInt }
        val saveCount = canvas.saveLayer(0f, 0f, totalW.toFloat(), totalH.toFloat(), layerPaint)

        val pillRect = RectF(2f * baseScale, 2f * baseScale, totalW - 2f * baseScale, totalH - 2f * baseScale)
        val radius = pillRect.height() / 2f

        when (settings.style) {
            WatermarkStyle.DARK_BADGE -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(205, 14, 16, 21)
                }
                canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * baseScale
                    color = Color.argb(140, 245, 166, 35)
                }
                canvas.drawRoundRect(pillRect, radius, radius, borderPaint)
            }
            WatermarkStyle.GLASS_LIGHT -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, 240, 244, 250)
                }
                canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f * baseScale
                    color = Color.argb(120, 255, 255, 255)
                }
                canvas.drawRoundRect(pillRect, radius, radius, borderPaint)
            }
            WatermarkStyle.LOGO_ONLY -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(140, 14, 16, 21)
                }
                canvas.drawCircle(totalW / 2f, totalH / 2f, minOf(totalW, totalH) / 2f - 2f, bgPaint)
            }
            WatermarkStyle.TEXT_ONLY -> {
                // Clean floating watermark without background pill
            }
        }

        var cursorX = padH
        if (logoBitmap != null) {
            val logoTop = (totalH - logoBitmap.height) / 2f
            canvas.drawBitmap(logoBitmap, cursorX, logoTop, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            cursorX += logoBitmap.width + gap
            logoBitmap.recycle()
        }

        if (text.isNotEmpty()) {
            val fm = textPaint.fontMetrics
            val baseline = (totalH / 2f) - ((fm.descent + fm.ascent) / 2f)
            canvas.drawText(text, cursorX, baseline, textPaint)
        }

        canvas.restoreToCount(saveCount)
        return out
    }

    private fun loadLogoBitmap(context: Context, customUri: Uri?, sizePx: Int): Bitmap {
        val target = sizePx.coerceIn(24, 240)
        val raw = if (customUri != null) {
            try {
                context.contentResolver.openInputStream(customUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        } ?: try {
            BitmapFactory.decodeResource(context.resources, R.drawable.cineforge_launcher_icon_1797722309562)
        } catch (_: Exception) {
            null
        }

        if (raw == null) {
            return createFallbackEmblem(target)
        }

        val scaled = Bitmap.createScaledBitmap(raw, target, target, true)
        val circular = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(circular)
        val path = Path().apply {
            addCircle(target / 2f, target / 2f, target / 2f, Path.Direction.CW)
        }
        canvas.clipPath(path)
        canvas.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (scaled !== raw) scaled.recycle()
        return circular
    }

    private fun createFallbackEmblem(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 166, 35) }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bg)
        val play = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 16, 21) }
        val p = Path().apply {
            moveTo(size * 0.38f, size * 0.28f)
            lineTo(size * 0.74f, size * 0.5f)
            lineTo(size * 0.38f, size * 0.72f)
            close()
        }
        canvas.drawPath(p, play)
        return bmp
    }

    fun createSolidTintOverlay(width: Int, height: Int, color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(16), height.coerceAtLeast(16), Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        return bmp
    }
}
