package com.example.model

import android.net.Uri
import androidx.compose.ui.graphics.Color
import kotlin.math.log10
import kotlin.math.max

enum class EditorTab(val label: String) {
    EDIT("Edit"),
    AUDIO("Audio"),
    FILTERS("Filters"),
    EFFECTS("FX"),
    BRAND("Brand"),
}

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Orig", null),
    LANDSCAPE("16:9", 16f / 9f),
    VERTICAL("9:16", 9f / 16f),
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
}

enum class FilterCategory(val label: String) {
    ALL("All"),
    CINEMA("Cinema"),
    VINTAGE("Retro"),
    MOOD("Mood"),
    MONO("Mono"),
}

enum class FilterPreset(
    val displayName: String,
    val category: FilterCategory,
    val badgeColor: Color,
    // 4x5 row-major Android ColorMatrix (scale 0..255 on translate column)
    val matrix: FloatArray,
) {
    ORIGINAL(
        "Original",
        FilterCategory.ALL,
        Color(0xFF6B7689),
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    CINEMA_GOLD(
        "Cinema Gold",
        FilterCategory.CINEMA,
        Color(0xFFF5A623),
        floatArrayOf(
            1.16f, 0.08f, -0.04f, 0f, 8f,
            0.03f, 1.04f, -0.02f, 0f, 2f,
            -0.06f, 0.02f, 0.86f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    TEAL_ORANGE(
        "Teal & Orange",
        FilterCategory.CINEMA,
        Color(0xFF36D1DC),
        floatArrayOf(
            1.22f, -0.06f, -0.08f, 0f, 10f,
            0.02f, 1.05f, 0.04f, 0f, 0f,
            -0.10f, 0.14f, 1.18f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    VINTAGE_FILM(
        "Vintage 35mm",
        FilterCategory.VINTAGE,
        Color(0xFFC89B6E),
        floatArrayOf(
            1.02f, 0.12f, 0.04f, 0f, 16f,
            0.05f, 0.94f, 0.04f, 0f, 12f,
            -0.02f, 0.08f, 0.78f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    NOIR_BW(
        "Noir B&W",
        FilterCategory.MONO,
        Color(0xFFCFD6E0),
        floatArrayOf(
            0.36f, 0.58f, 0.12f, 0f, -14f,
            0.36f, 0.58f, 0.12f, 0f, -14f,
            0.36f, 0.58f, 0.12f, 0f, -14f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    WARM_SUNSET(
        "Warm Sunset",
        FilterCategory.CINEMA,
        Color(0xFFFF7A45),
        floatArrayOf(
            1.24f, 0.06f, 0f, 0f, 18f,
            0.04f, 0.96f, 0f, 0f, 4f,
            -0.06f, 0f, 0.76f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    COOL_NORDIC(
        "Cool Nordic",
        FilterCategory.MOOD,
        Color(0xFF6DA6E6),
        floatArrayOf(
            0.86f, 0.02f, 0.08f, 0f, -6f,
            0.02f, 0.98f, 0.08f, 0f, 0f,
            0.06f, 0.10f, 1.22f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    CYBER_NEON(
        "Cyber Neon",
        FilterCategory.MOOD,
        Color(0xFFE048B9),
        floatArrayOf(
            1.25f, -0.10f, 0.18f, 0f, 10f,
            -0.06f, 0.92f, 0.12f, 0f, -4f,
            0.14f, 0.10f, 1.32f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    MATTE_FADE(
        "Matte Fade",
        FilterCategory.VINTAGE,
        Color(0xFF8C92A4),
        floatArrayOf(
            0.88f, 0.06f, 0.06f, 0f, 22f,
            0.04f, 0.88f, 0.06f, 0f, 22f,
            0.04f, 0.06f, 0.86f, 0f, 24f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    VIVID_POP(
        "Vivid Pop",
        FilterCategory.CINEMA,
        Color(0xFFFF5C5C),
        floatArrayOf(
            1.28f, -0.12f, -0.06f, 0f, 0f,
            -0.08f, 1.26f, -0.08f, 0f, 0f,
            -0.08f, -0.10f, 1.30f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    EMERALD_LUSH(
        "Emerald Lush",
        FilterCategory.MOOD,
        Color(0xFF2DD493),
        floatArrayOf(
            0.90f, 0.06f, -0.04f, 0f, -4f,
            0.02f, 1.18f, 0.04f, 0f, 8f,
            -0.04f, 0.08f, 0.96f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    SEPIA_CLASSIC(
        "Sepia Tape",
        FilterCategory.VINTAGE,
        Color(0xFFB58A5B),
        floatArrayOf(
            0.39f, 0.77f, 0.19f, 0f, 12f,
            0.35f, 0.69f, 0.17f, 0f, 4f,
            0.27f, 0.53f, 0.13f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    MIDNIGHT_BLUE(
        "Midnight",
        FilterCategory.MOOD,
        Color(0xFF4763E4),
        floatArrayOf(
            0.78f, 0f, 0.08f, 0f, -12f,
            0f, 0.86f, 0.12f, 0f, -8f,
            0.08f, 0.16f, 1.26f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    GOLDEN_HOUR(
        "Golden Hour",
        FilterCategory.CINEMA,
        Color(0xFFFFB74D),
        floatArrayOf(
            1.20f, 0.12f, -0.06f, 0f, 14f,
            0.06f, 1.08f, -0.02f, 0f, 6f,
            -0.06f, 0f, 0.72f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    SILVER_MONO(
        "Silver Mono",
        FilterCategory.MONO,
        Color(0xFF9EA7B8),
        floatArrayOf(
            0.28f, 0.56f, 0.16f, 0f, 8f,
            0.28f, 0.56f, 0.16f, 0f, 10f,
            0.28f, 0.56f, 0.16f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    DRAMATIC_HDR(
        "Drama HDR",
        FilterCategory.CINEMA,
        Color(0xFFD97736),
        floatArrayOf(
            1.30f, -0.06f, -0.06f, 0f, -18f,
            -0.04f, 1.26f, -0.04f, 0f, -18f,
            -0.04f, -0.04f, 1.26f, 0f, -18f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
}

enum class VideoEffectType(val displayName: String, val subtitle: String) {
    NONE("None", "Clean frame"),
    VIGNETTE("Vignette", "Dark lens edges"),
    FILM_GRAIN("Grain", "35mm texture"),
    LENS_GLOW("Glow", "Warm bloom"),
    VHS_RETRO("VHS Lines", "Scanline tint"),
    CHROMATIC("Chroma", "Edge split"),
    ZOOM_PULSE("Pulse", "Dynamic zoom"),
    SHAKE("Handheld", "Camera drift"),
    MIRROR_FLIP("Mirror", "Flip horizontal"),
}

enum class TransitionType(val displayName: String, val subtitle: String) {
    NONE("None", "Hard cut"),
    FADE_BLACK("Fade Black", "Classic dip"),
    FADE_WHITE("Flash White", "Soft flash"),
    ZOOM_IN("Zoom In", "Push reveal"),
    ZOOM_OUT("Zoom Out", "Pull reveal"),
    SLIDE_LEFT("Slide Left", "Wipe sweep"),
    SLIDE_RIGHT("Slide Right", "Reverse wipe"),
    WHIP_SPIN("Whip Spin", "Motion swirl"),
}

enum class WatermarkPosition(val label: String) {
    TOP_LEFT("Top L"),
    TOP_RIGHT("Top R"),
    CENTER("Center"),
    BOTTOM_LEFT("Bot L"),
    BOTTOM_RIGHT("Bot R"),
}

enum class WatermarkStyle(val label: String) {
    DARK_BADGE("Dark Pill"),
    GLASS_LIGHT("Frost"),
    LOGO_ONLY("Logo Only"),
    TEXT_ONLY("Minimal"),
}

enum class ExportResolution(
    val label: String,
    val badge: String,
    val targetHeight: Int,
    val bitrateMbpsFactor: Float,
) {
    SD_480("480p", "SD", 480, 0.35f),
    HD_720("720p", "HD", 720, 0.65f),
    FHD_1080("1080p", "FHD", 1080, 1.0f),
    QHD_1440("1440p", "2K", 1440, 1.75f),
    UHD_2160("2160p", "4K", 2160, 2.85f),
}

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val videoMimeType: String,
    val description: String,
) {
    MP4_H264(
        "MP4 (H.264)",
        "mp4",
        "video/mp4",
        "video/avc",
        "Universal compatibility",
    ),
    MP4_HEVC(
        "MP4 (HEVC)",
        "mp4",
        "video/mp4",
        "video/hevc",
        "Smaller size, crisp detail",
    ),
    MOV_H264(
        "MOV (H.264)",
        "mov",
        "video/quicktime",
        "video/avc",
        "QuickTime editor workflow",
    ),
    MASTER_MP4(
        "Studio MP4",
        "mp4",
        "video/mp4",
        "video/avc",
        "High-bitrate master copy",
    ),
}

enum class ExportQuality(val label: String, val multiplier: Float) {
    ECO("Eco", 0.65f),
    STANDARD("Standard", 1.0f),
    HIGH("High", 1.45f),
    ULTRA("Ultra", 2.0f),
}

data class AudioSettings(
    val voiceVolume: Float = 1.0f,         // 0.0f .. 2.0f (0% .. 200% voice boost!)
    val isMuted: Boolean = false,
    val voiceBoost: Float = 0.0f,          // 0.0f .. 1.0f vocal presence clarity
    val fadeInSec: Float = 0.0f,           // 0.0f .. 3.0f
    val fadeOutSec: Float = 0.0f,          // 0.0f .. 3.0f
    val bgMusicUri: Uri? = null,
    val bgMusicName: String? = null,
    val bgMusicVolume: Float = 0.4f,       // 0.0f .. 1.5f
) {
    val effectiveVoiceGain: Float
        get() = if (isMuted) 0f else (voiceVolume * (1f + voiceBoost * 0.45f)).coerceIn(0f, 2.5f)

    fun volumeDbLabel(): String {
        if (isMuted || effectiveVoiceGain <= 0.005f) return "-∞ dB"
        val db = 20.0 * log10(effectiveVoiceGain.toDouble())
        val sign = if (db > 0.05) "+" else ""
        return "$sign${"%.1f".format(db)} dB"
    }
}

data class ColorAdjustments(
    val filterPreset: FilterPreset = FilterPreset.ORIGINAL,
    val filterIntensity: Float = 1.0f,     // 0.0f .. 1.0f
    val brightness: Float = 0.0f,          // -1.0f .. 1.0f
    val contrast: Float = 1.0f,            // 0.5f .. 1.8f
    val saturation: Float = 1.0f,          // 0.0f .. 2.0f
    val warmth: Float = 0.0f,              // -1.0f .. 1.0f
)

data class EffectSettings(
    val effect: VideoEffectType = VideoEffectType.NONE,
    val effectIntensity: Float = 0.65f,
    val transition: TransitionType = TransitionType.NONE,
    val transitionDurationSec: Float = 1.0f,
    val applyTransitionIntro: Boolean = true,
    val applyTransitionOutro: Boolean = true,
)

data class WatermarkSettings(
    val enabled: Boolean = true,
    val includeAppLogo: Boolean = true,
    val customLogoUri: Uri? = null,
    val brandText: String = "Made with CineForge",
    val position: WatermarkPosition = WatermarkPosition.BOTTOM_RIGHT,
    val style: WatermarkStyle = WatermarkStyle.DARK_BADGE,
    val opacity: Float = 0.88f,            // 0.15f .. 1.0f
    val scale: Float = 1.0f,               // 0.5f .. 1.8f
)

data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val format: ExportFormat = ExportFormat.MP4_H264,
    val quality: ExportQuality = ExportQuality.STANDARD,
    val fps: Int = 30,
    val fileNamePrefix: String = "CineForge",
) {
    fun estimatedSizeMb(durationMs: Long): Float {
        val sec = max(1f, durationMs / 1000f)
        val baseMbps = when (format) {
            ExportFormat.MP4_HEVC -> 5.8f
            ExportFormat.MASTER_MP4 -> 13.5f
            else -> 8.5f
        }
        val fpsFactor = when (fps) {
            24 -> 0.88f
            60 -> 1.45f
            else -> 1.0f
        }
        val totalMbps = baseMbps * resolution.bitrateMbpsFactor * quality.multiplier * fpsFactor
        return (totalMbps * sec / 8f).coerceAtLeast(0.4f)
    }
}

sealed interface ExportStatus {
    data object Idle : ExportStatus
    data class Exporting(val progress: Int, val stageLabel: String) : ExportStatus
    data class Success(
        val outputPath: String,
        val shareUri: Uri,
        val fileSizeBytes: Long,
        val resolutionLabel: String,
        val formatLabel: String,
    ) : ExportStatus
    data class Error(val message: String) : ExportStatus
}

data class VideoMetadata(
    val uri: Uri? = null,
    val displayName: String = "Demo Preview",
    val durationMs: Long = 15_000L,
    val width: Int = 1920,
    val height: Int = 1080,
    val isRealVideo: Boolean = false,
)

/**
 * Combines the selected FilterPreset (blended by intensity) with manual Brightness, Contrast,
 * Saturation, and Warmth adjustments into a single 4x5 row-major Android ColorMatrix float array.
 */
fun ColorAdjustments.toCombinedColorMatrix(): FloatArray {
    val identity = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
    val t = filterIntensity.coerceIn(0f, 1f)
    val blendedFilter = FloatArray(20) { i ->
        identity[i] + (filterPreset.matrix[i] - identity[i]) * t
    }

    // Saturation matrix
    val s = saturation.coerceIn(0f, 2f)
    val invSat = 1f - s
    val rw = 0.213f * invSat
    val gw = 0.715f * invSat
    val bw = 0.072f * invSat
    val satMatrix = floatArrayOf(
        rw + s, gw, bw, 0f, 0f,
        rw, gw + s, bw, 0f, 0f,
        rw, gw, bw + s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    // Contrast & brightness & warmth matrix
    val c = contrast.coerceIn(0.4f, 2.0f)
    val offset = (-0.5f * c + 0.5f) * 255f + (brightness * 75f)
    val warmR = 1f + (warmth * 0.16f)
    val warmB = 1f - (warmth * 0.16f)
    val toneMatrix = floatArrayOf(
        c * warmR, 0f, 0f, 0f, offset + warmth * 14f,
        0f, c, 0f, 0f, offset,
        0f, 0f, c * warmB, 0f, offset - warmth * 14f,
        0f, 0f, 0f, 1f, 0f,
    )

    return multiplyColorMatrices(toneMatrix, multiplyColorMatrices(satMatrix, blendedFilter))
}

private fun multiplyColorMatrices(a: FloatArray, b: FloatArray): FloatArray {
    val result = FloatArray(20)
    for (row in 0 until 4) {
        for (col in 0 until 5) {
            var sum = 0f
            for (k in 0 until 4) {
                sum += a[row * 5 + k] * b[k * 5 + col]
            }
            if (col == 4) sum += a[row * 5 + 4]
            result[row * 5 + col] = sum
        }
    }
    return result
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = ((ms % 1000L) / 100L).coerceIn(0L, 9L)
    return "%02d:%02d.%d".format(mins, secs, tenths)
}

fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
