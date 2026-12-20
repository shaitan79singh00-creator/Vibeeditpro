package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.FilterPreset
import com.example.model.WatermarkSettings
import com.example.model.WatermarkStyle
import com.example.model.formatTimeMs
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StudioBrandLogo(
    sizeDp: Int = 36,
    showWordmark: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.cineforge_launcher_icon_1797722309562),
            contentDescription = stringResource(R.string.cd_app_logo),
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
                .border(1.dp, StudioAmber.copy(alpha = 0.45f), RoundedCornerShape((sizeDp * 0.28f).dp)),
            contentScale = ContentScale.Crop,
        )
        if (showWordmark) {
            Column {
                Text(
                    text = "CineForge",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "STUDIO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        letterSpacing = 1.6.sp,
                    ),
                    color = StudioAmber,
                )
            }
        }
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        )
    }
}

@Composable
fun LiveWatermarkOverlay(
    settings: WatermarkSettings,
    modifier: Modifier = Modifier,
) {
    if (!settings.enabled) return

    val showLogo = settings.includeAppLogo || settings.style == WatermarkStyle.LOGO_ONLY
    val text = if (settings.style == WatermarkStyle.LOGO_ONLY) "" else settings.brandText.ifBlank { "CineForge" }
    val scale = settings.scale.coerceIn(0.5f, 1.8f)

    val bgColor = when (settings.style) {
        WatermarkStyle.DARK_BADGE -> StudioObsidian.copy(alpha = 0.80f)
        WatermarkStyle.GLASS_LIGHT -> Color(0xFFF0F4FA).copy(alpha = 0.86f)
        WatermarkStyle.LOGO_ONLY -> StudioObsidian.copy(alpha = 0.62f)
        WatermarkStyle.TEXT_ONLY -> Color.Transparent
    }
    val textColor = when (settings.style) {
        WatermarkStyle.GLASS_LIGHT -> Color(0xFF12161E)
        else -> StudioTextPrimary
    }
    val border = when (settings.style) {
        WatermarkStyle.DARK_BADGE -> BorderStroke(1.dp, StudioAmber.copy(alpha = 0.55f))
        WatermarkStyle.GLASS_LIGHT -> BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
        else -> null
    }

    Box(
        modifier = modifier
            .alpha(settings.opacity.coerceIn(0.15f, 1.0f))
            .clip(if (settings.style == WatermarkStyle.LOGO_ONLY) CircleShape else RoundedCornerShape(999.dp))
            .background(bgColor)
            .then(
                if (border != null) {
                    Modifier.border(
                        border,
                        if (settings.style == WatermarkStyle.LOGO_ONLY) CircleShape else RoundedCornerShape(999.dp),
                    )
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = if (settings.style == WatermarkStyle.TEXT_ONLY) 6.dp else (10 * scale).dp,
                vertical = (5 * scale).dp,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6 * scale).dp),
        ) {
            if (showLogo) {
                if (settings.customLogoUri != null) {
                    AsyncImage(
                        model = settings.customLogoUri,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size((20 * scale).dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.cineforge_launcher_icon_1797722309562),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size((20 * scale).dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            if (text.isNotEmpty()) {
                Text(
                    text = text,
                    color = textColor,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontSize = (11.5f * scale).coerceIn(8f, 19f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun FilterThumbnailCard(
    preset: FilterPreset,
    selected: Boolean,
    videoThumbnail: android.graphics.Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorMatrix = remember(preset) { ColorFilter.colorMatrix(ColorMatrix(preset.matrix)) }
    val borderColor = if (selected) StudioAmber else Color.Transparent

    Column(
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("filter_card_${preset.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.0f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) borderColor else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(10.dp),
                ),
        ) {
            if (videoThumbnail != null) {
                Image(
                    bitmap = videoThumbnail.asImageBitmap(),
                    contentDescription = preset.displayName,
                    colorFilter = colorMatrix,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.sample_filter_preview_1797722308315),
                    contentDescription = preset.displayName,
                    colorFilter = colorMatrix,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .background(StudioAmber, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = StudioObsidian,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = preset.displayName,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun InteractiveTrimTimeline(
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    currentPositionMs: Long,
    onTrimChanged: (Long, Long) -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.coerceAtLeast(1_000L).toFloat()
    var widthPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val handleWidthDp = 16.dp
    val handleWidthPx = with(density) { handleWidthDp.toPx() }

    val startFrac = (trimStartMs / safeDuration).coerceIn(0f, 1f)
    val endFrac = (trimEndMs / safeDuration).coerceIn(startFrac + 0.04f, 1f)
    val playFrac = (currentPositionMs / safeDuration).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "IN ${formatTimeMs(trimStartMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = StudioAmber,
            )
            Text(
                text = "CLIP ${formatTimeMs((trimEndMs - trimStartMs).coerceAtLeast(0L))}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = StudioTextPrimary,
            )
            Text(
                text = "OUT ${formatTimeMs(trimEndMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = StudioAmber,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) },
        ) {
            // Audio waveform bars + timeline track background
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(durationMs) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                            onSeek((frac * safeDuration).toLong())
                        }
                    },
            ) {
                val barCount = 44
                val barGap = size.width / barCount
                for (i in 0 until barCount) {
                    val x = i * barGap + barGap * 0.25f
                    val frac = i.toFloat() / barCount
                    val inRange = frac in startFrac..endFrac
                    val amp = 0.28f + 0.58f * abs(sin(i * 0.72 + 1.1).toFloat())
                    val barH = size.height * 0.56f * amp
                    drawRoundRect(
                        color = if (inRange) StudioCyan.copy(alpha = 0.52f) else StudioTextSecondary.copy(alpha = 0.14f),
                        topLeft = Offset(x, (size.height - barH) / 2f),
                        size = Size(barGap * 0.45f, barH),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }

                // Dim trimmed-out areas
                drawRect(
                    color = Color.Black.copy(alpha = 0.58f),
                    topLeft = Offset.Zero,
                    size = Size(size.width * startFrac, size.height),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.58f),
                    topLeft = Offset(size.width * endFrac, 0f),
                    size = Size(size.width * (1f - endFrac), size.height),
                )

                // Active selection amber frame
                drawRect(
                    color = StudioAmber,
                    topLeft = Offset(size.width * startFrac, 1.5f),
                    size = Size((size.width * (endFrac - startFrac)).coerceAtLeast(4f), size.height - 3f),
                    style = Stroke(width = 4f),
                )

                // Playhead needle
                val playX = (size.width * playFrac).coerceIn(2f, size.width - 2f)
                drawLine(
                    color = Color.White,
                    start = Offset(playX, 0f),
                    end = Offset(playX, size.height),
                    strokeWidth = 3.5f,
                )
            }

            // Left Trim Handle (48dp touch area)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (startFrac * widthPx - handleWidthPx * 0.5f).roundToInt(),
                            y = 0,
                        )
                    }
                    .width(48.dp)
                    .fillMaxHeight()
                    .pointerInput(durationMs, trimStartMs, trimEndMs) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            val deltaMs = (dragAmount / widthPx) * safeDuration
                            val newStart = (trimStartMs + deltaMs).toLong()
                                .coerceIn(0L, (trimEndMs - 500L).coerceAtLeast(0L))
                            onTrimChanged(newStart, trimEndMs)
                        }
                    }
                    .testTag("trim_start_handle"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .background(StudioAmber, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(22.dp)
                            .background(StudioObsidian, RoundedCornerShape(2.dp)),
                    )
                }
            }

            // Right Trim Handle (48dp touch area)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (endFrac * widthPx - 48.dp.toPx() + handleWidthPx * 0.5f).roundToInt(),
                            y = 0,
                        )
                    }
                    .width(48.dp)
                    .fillMaxHeight()
                    .pointerInput(durationMs, trimStartMs, trimEndMs) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            val deltaMs = (dragAmount / widthPx) * safeDuration
                            val newEnd = (trimEndMs + deltaMs).toLong()
                                .coerceIn(trimStartMs + 500L, durationMs)
                            onTrimChanged(trimStartMs, newEnd)
                        }
                    }
                    .testTag("trim_end_handle"),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .background(StudioAmber, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(22.dp)
                            .background(StudioObsidian, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceMeterBanner(
    gainPercent: Int,
    dbLabel: String,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeBars = if (isMuted) 0 else (gainPercent / 200f * 14f).roundToInt().coerceIn(0, 14)
    val accent = when {
        isMuted -> StudioTextSecondary
        gainPercent > 130 -> Color(0xFFFF7A45)
        else -> StudioCyan
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until 14) {
                    val lit = i < activeBars
                    val barColor = when {
                        !lit -> MaterialTheme.colorScheme.surfaceContainerHighest
                        i >= 11 -> Color(0xFFFF5C5C)
                        i >= 8 -> StudioAmber
                        else -> StudioCyan
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (i % 2 == 0) 14.dp else 10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(barColor),
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isMuted) "MUTED" else "$gainPercent%",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = accent,
                )
                Text(
                    text = dbLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun StudioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = StudioAmber,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .height(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SectionHeaderLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MonoFontFamily,
            letterSpacing = 1.2.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1f) "${"%.1f".format(mb)} MB" else "${(bytes / 1024f).roundToInt().coerceAtLeast(1)} KB"
}
