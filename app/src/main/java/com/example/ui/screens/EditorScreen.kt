package com.example.ui.screens

import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.os.Build
import android.view.TextureView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.R
import com.example.engine.VolumeGainAudioProcessor
import com.example.model.AspectRatioPreset
import com.example.model.EditorTab
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.WatermarkPosition
import com.example.model.formatTimeMs
import com.example.model.toCombinedColorMatrix
import com.example.ui.components.AudioToolPanel
import com.example.ui.components.BrandToolPanel
import com.example.ui.components.EditToolPanel
import com.example.ui.components.EffectsToolPanel
import com.example.ui.components.FiltersToolPanel
import com.example.ui.components.LiveWatermarkOverlay
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioDeepBg
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.EditorUiState
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    viewModel: EditorViewModel,
    onPickVideo: () -> Unit,
    onPickBgMusic: () -> Unit,
    onPickCustomLogo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    BackHandler {
        if (state.showExportSheet) {
            viewModel.closeExportSheet()
        } else {
            viewModel.navigateHome()
        }
    }

    // Real-time ExoPlayer audio processor for live voice boost up to 200% + fades
    val liveAudioProcessor = remember { VolumeGainAudioProcessor() }

    val exoPlayer = remember(context) {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioOutputPlaybackParams)
                    .setAudioProcessors(arrayOf<AudioProcessor>(liveAudioProcessor))
                    .build()
            }
        }
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    // Optional background music preview player
    val musicPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    // Load video URI when changed
    LaunchedEffect(state.video.uri) {
        val uri = state.video.uri
        if (uri != null && state.video.isRealVideo) {
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = state.isPlaying
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    // Load background music URI when changed
    LaunchedEffect(state.audio.bgMusicUri) {
        val mUri = state.audio.bgMusicUri
        if (mUri != null) {
            musicPlayer.setMediaItem(MediaItem.fromUri(mUri))
            musicPlayer.prepare()
            musicPlayer.playWhenReady = state.isPlaying
        } else {
            musicPlayer.stop()
            musicPlayer.clearMediaItems()
        }
    }

    // Sync live audio volume, boost, fades, and playback speed
    LaunchedEffect(state.audio, state.trimStartMs, state.trimEndMs, state.playbackSpeed, state.isPlaying) {
        liveAudioProcessor.gain = if (state.audio.isMuted) 0f else state.audio.voiceVolume
        liveAudioProcessor.voiceBoost = state.audio.voiceBoost
        liveAudioProcessor.fadeInSec = state.audio.fadeInSec
        liveAudioProcessor.fadeOutSec = state.audio.fadeOutSec
        liveAudioProcessor.totalDurationMs = (state.trimEndMs - state.trimStartMs).coerceAtLeast(1_000L)

        exoPlayer.volume = if (state.audio.isMuted) 0f else 1f
        exoPlayer.setPlaybackSpeed(state.playbackSpeed)
        musicPlayer.volume = if (state.audio.isMuted) 0f else state.audio.bgMusicVolume.coerceIn(0f, 1f)
        musicPlayer.setPlaybackSpeed(state.playbackSpeed)

        if (state.video.isRealVideo) {
            exoPlayer.playWhenReady = state.isPlaying
        }
        if (state.audio.bgMusicUri != null) {
            musicPlayer.playWhenReady = state.isPlaying
        }
    }

    // Poll playhead position (also drives demo mode timeline preview!)
    LaunchedEffect(state.isPlaying, state.video.isRealVideo, state.trimStartMs, state.trimEndMs, state.playbackSpeed) {
        while (state.isPlaying) {
            if (state.video.isRealVideo) {
                val pos = exoPlayer.currentPosition
                if (pos > state.trimEndMs) {
                    exoPlayer.seekTo(state.trimStartMs)
                    if (state.audio.bgMusicUri != null) musicPlayer.seekTo(0L)
                }
                viewModel.updatePlaybackPosition(pos.coerceIn(0L, state.video.durationMs))
            } else {
                val step = (80L * state.playbackSpeed).toLong().coerceAtLeast(20L)
                val next = state.currentPositionMs + step
                val wrapped = if (next > state.trimEndMs) state.trimStartMs else next
                viewModel.updatePlaybackPosition(wrapped)
            }
            delay(80L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
            musicPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Studio Action Bar
            EditorTopBar(
                projectTitle = state.video.displayName,
                isRealVideo = state.video.isRealVideo,
                onBack = viewModel::navigateHome,
                onReplaceVideo = onPickVideo,
                onExport = viewModel::openExportSheet,
            )

            // Responsive Body: Side-by-side on wide screens/tablets, vertical on phones
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val isExpanded = maxWidth >= 840.dp
                if (isExpanded) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1.25f)
                                .fillMaxHeight()
                                .background(StudioDeepBg),
                        ) {
                            VideoPreviewCanvas(
                                state = state,
                                exoPlayer = exoPlayer,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            )
                            PlaybackTransportBar(
                                state = state,
                                onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                                onToggleMute = viewModel::toggleMute,
                                onSeek = { pos ->
                                    viewModel.updatePlaybackPosition(pos)
                                    if (state.video.isRealVideo) exoPlayer.seekTo(pos)
                                },
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(StudioSurface),
                        ) {
                            EditorTabDock(
                                activeTab = state.activeTab,
                                onSelectTab = viewModel::selectTab,
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Box(modifier = Modifier.weight(1f)) {
                                ActiveToolPanelContent(
                                    state = state,
                                    viewModel = viewModel,
                                    exoPlayer = exoPlayer,
                                    onPickBgMusic = onPickBgMusic,
                                    onPickCustomLogo = onPickCustomLogo,
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Video Preview Canvas
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxWidth()
                                .background(StudioDeepBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            VideoPreviewCanvas(
                                state = state,
                                exoPlayer = exoPlayer,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        // Play/Pause + Scrubber Strip
                        PlaybackTransportBar(
                            state = state,
                            onTogglePlay = { viewModel.setPlaying(!state.isPlaying) },
                            onToggleMute = viewModel::toggleMute,
                            onSeek = { pos ->
                                viewModel.updatePlaybackPosition(pos)
                                if (state.video.isRealVideo) exoPlayer.seekTo(pos)
                            },
                        )

                        // Active Tool Controls Drawer
                        Surface(
                            color = StudioSurface,
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxWidth(),
                        ) {
                            ActiveToolPanelContent(
                                state = state,
                                viewModel = viewModel,
                                exoPlayer = exoPlayer,
                                onPickBgMusic = onPickBgMusic,
                                onPickCustomLogo = onPickCustomLogo,
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Bottom 5-Tab Studio Dock
                        EditorTabDock(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier.navigationBarsPadding(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    projectTitle: String,
    isRealVideo: Boolean,
    onBack: () -> Unit,
    onReplaceVideo: () -> Unit,
    onExport: () -> Unit,
) {
    Surface(
        color = StudioObsidian,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("editor_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = projectTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isRealVideo) "READY TO EDIT" else "DEMO PREVIEW · TAP IMPORT",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = if (isRealVideo) StudioCyan else StudioAmber,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onReplaceVideo,
                modifier = Modifier.testTag("editor_replace_video_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = stringResource(R.string.action_import_video),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onExport,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioAmber,
                    contentColor = StudioObsidian,
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_export_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = stringResource(R.string.cd_export_video),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_export),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun VideoPreviewCanvas(
    state: EditorUiState,
    exoPlayer: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    val combinedMatrix = remember(state.color) { state.color.toCombinedColorMatrix() }
    val composeColorFilter = remember(combinedMatrix) { ColorFilter.colorMatrix(ColorMatrix(combinedMatrix)) }

    // Ambient motion clock for live Pulse / Handheld Shake effects
    val infiniteTransition = rememberInfiniteTransition(label = "fx_clock")
    val fxClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 62.83f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
        label = "fx_angle",
    )

    val fx = state.effects
    val effectScale = when (fx.effect) {
        VideoEffectType.ZOOM_PULSE -> 1f + ((sin(fxClock * 0.6f) * 0.5f + 0.5f) * (0.04f + 0.08f * fx.effectIntensity))
        VideoEffectType.SHAKE -> 1.07f
        else -> 1f
    }
    val shakeX = if (fx.effect == VideoEffectType.SHAKE) sin(fxClock * 2.1f) * (5f + 12f * fx.effectIntensity) else 0f
    val shakeY = if (fx.effect == VideoEffectType.SHAKE) cos(fxClock * 2.8f) * (3f + 8f * fx.effectIntensity) else 0f
    val mirrorScaleX = if (fx.effect == VideoEffectType.MIRROR_FLIP) -1f else 1f

    // Compute live Intro/Outro transition progress at current playhead
    val transDurMs = (fx.transitionDurationSec * 1000f).toLong().coerceAtLeast(300L)
    val relPos = (state.currentPositionMs - state.trimStartMs).coerceAtLeast(0L)
    val clipLen = (state.trimEndMs - state.trimStartMs).coerceAtLeast(transDurMs)
    val transProgress = if (fx.transition == TransitionType.NONE) {
        1f
    } else {
        var p = 1f
        if (fx.applyTransitionIntro && relPos < transDurMs) {
            p = min(p, (relPos.toFloat() / transDurMs).coerceIn(0f, 1f))
        }
        if (fx.applyTransitionOutro && clipLen > transDurMs && relPos > clipLen - transDurMs) {
            p = min(p, ((clipLen - relPos).coerceAtLeast(0L).toFloat() / transDurMs).coerceIn(0f, 1f))
        }
        p
    }
    val eased = 1f - (1f - transProgress) * (1f - transProgress)

    val transScale = when (fx.transition) {
        TransitionType.ZOOM_IN -> 0.45f + 0.55f * eased
        TransitionType.ZOOM_OUT -> 1.6f - 0.6f * eased
        TransitionType.WHIP_SPIN -> 0.65f + 0.35f * eased
        else -> 1f
    }
    val transRotate = if (fx.transition == TransitionType.WHIP_SPIN) (1f - eased) * 28f else 0f
    val transSlideX = when (fx.transition) {
        TransitionType.SLIDE_LEFT -> (1f - eased) * 420f
        TransitionType.SLIDE_RIGHT -> -(1f - eased) * 420f
        else -> 0f
    }

    val aspectRatioFloat = state.aspectRatio.ratio ?: run {
        if (state.video.width > 0 && state.video.height > 0) {
            val isSideways = state.rotationDegrees == 90 || state.rotationDegrees == 270
            val w = if (isSideways) state.video.height else state.video.width
            val h = if (isSideways) state.video.width else state.video.height
            (w.toFloat() / h.toFloat()).coerceIn(0.55f, 2.2f)
        } else {
            16f / 9f
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(aspectRatioFloat, matchHeightConstraintsFirst = false)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black),
        ) {
            // Video or Sample Frame Layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = effectScale * transScale * mirrorScaleX
                        scaleY = effectScale * transScale
                        translationX = shakeX + transSlideX
                        translationY = shakeY
                        rotationZ = state.rotationDegrees.toFloat() + transRotate
                    },
            ) {
                if (state.video.isRealVideo && state.video.uri != null) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also { tv ->
                                exoPlayer.setVideoTextureView(tv)
                            }
                        },
                        update = { tv ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val filter = ColorMatrixColorFilter(combinedMatrix)
                                tv.setRenderEffect(RenderEffect.createColorFilterEffect(filter))
                            } else {
                                val paint = Paint().apply {
                                    colorFilter = ColorMatrixColorFilter(combinedMatrix)
                                }
                                tv.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.studio_hero_banner_1797722309804),
                        contentDescription = stringResource(R.string.cd_preview_surface),
                        colorFilter = composeColorFilter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Live Effect Overlays (Vignette, VHS Lines, Grain, Lens Glow, Chromatic Edge)
            EffectOverlayLayer(
                effect = fx.effect,
                intensity = fx.effectIntensity,
                clock = fxClock,
                modifier = Modifier.fillMaxSize(),
            )

            // Live Fade Black / Flash White Transitions
            if (fx.transition == TransitionType.FADE_BLACK || fx.transition == TransitionType.FADE_WHITE) {
                val fadeAlpha = (1f - transProgress).coerceIn(0f, 1f)
                if (fadeAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                (if (fx.transition == TransitionType.FADE_WHITE) Color.White else Color.Black)
                                    .copy(alpha = fadeAlpha)
                            )
                    )
                }
            }

            // Live Watermark & App Logo Overlay!
            val wmAlignment = when (state.watermark.position) {
                WatermarkPosition.TOP_LEFT -> Alignment.TopStart
                WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
                WatermarkPosition.CENTER -> Alignment.Center
                WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
                WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
            }
            LiveWatermarkOverlay(
                settings = state.watermark,
                modifier = Modifier
                    .align(wmAlignment)
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun EffectOverlayLayer(
    effect: VideoEffectType,
    intensity: Float,
    clock: Float,
    modifier: Modifier = Modifier,
) {
    when (effect) {
        VideoEffectType.VIGNETTE -> {
            Box(
                modifier = modifier.background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.25f * intensity),
                            Color.Black.copy(alpha = 0.78f * intensity),
                        )
                    )
                )
            )
        }
        VideoEffectType.LENS_GLOW -> {
            Box(
                modifier = modifier.background(
                    Brush.radialGradient(
                        colors = listOf(
                            StudioAmber.copy(alpha = 0.36f * intensity),
                            Color(0xFFFF7A45).copy(alpha = 0.14f * intensity),
                            Color.Transparent,
                        ),
                        center = Offset(120f, 90f),
                        radius = 480f,
                    )
                )
            )
        }
        VideoEffectType.VHS_RETRO -> {
            Canvas(modifier = modifier) {
                val step = 7f
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.22f * intensity),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2f,
                    )
                    y += step
                }
            }
        }
        VideoEffectType.FILM_GRAIN -> {
            Canvas(modifier = modifier) {
                val seed = (clock * 5).toInt()
                val rand = Random(seed)
                repeat(120) {
                    val x = rand.nextFloat() * size.width
                    val y = rand.nextFloat() * size.height
                    drawCircle(
                        color = if (it % 2 == 0) Color.White.copy(alpha = 0.16f * intensity) else Color.Black.copy(alpha = 0.18f * intensity),
                        radius = 1.6f,
                        center = Offset(x, y),
                    )
                }
            }
        }
        VideoEffectType.CHROMATIC -> {
            Box(
                modifier = modifier.background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFF3366).copy(alpha = 0.20f * intensity),
                            Color.Transparent,
                            Color(0xFF00E5FF).copy(alpha = 0.20f * intensity),
                        )
                    )
                )
            )
        }
        else -> Unit
    }
}

@Composable
private fun PlaybackTransportBar(
    state: EditorUiState,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    Surface(
        color = StudioObsidian,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("play_pause_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(StudioAmber, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = StudioObsidian,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = formatTimeMs(state.currentPositionMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = StudioAmber,
            )
            Slider(
                value = state.currentPositionMs.toFloat().coerceIn(0f, state.video.durationMs.toFloat().coerceAtLeast(1f)),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..state.video.durationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = StudioAmber,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatTimeMs(state.video.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (state.audio.isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = stringResource(R.string.cd_mute_toggle),
                    tint = if (state.audio.isMuted) Color(0xFFFF5C5C) else StudioCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveToolPanelContent(
    state: EditorUiState,
    viewModel: EditorViewModel,
    exoPlayer: ExoPlayer,
    onPickBgMusic: () -> Unit,
    onPickCustomLogo: () -> Unit,
) {
    AnimatedContent(
        targetState = state.activeTab,
        label = "editor_tool_panel",
        modifier = Modifier.fillMaxSize(),
    ) { tab ->
        when (tab) {
            EditorTab.EDIT -> EditToolPanel(
                state = state,
                onTrimChanged = { s, e ->
                    viewModel.updateTrimRange(s, e)
                    if (state.video.isRealVideo) exoPlayer.seekTo(s)
                },
                onSeek = { pos ->
                    viewModel.updatePlaybackPosition(pos)
                    if (state.video.isRealVideo) exoPlayer.seekTo(pos)
                },
                onSpeedChanged = viewModel::setPlaybackSpeed,
                onAspectRatioChanged = viewModel::setAspectRatio,
                onRotate90 = viewModel::rotate90,
                onResetAll = viewModel::resetAllEdits,
            )
            EditorTab.AUDIO -> AudioToolPanel(
                state = state,
                onVoiceVolumeChanged = viewModel::setVoiceVolume,
                onToggleMute = viewModel::toggleMute,
                onVoiceBoostChanged = viewModel::setVoiceBoost,
                onFadeInChanged = viewModel::setFadeIn,
                onFadeOutChanged = viewModel::setFadeOut,
                onPickBgMusic = onPickBgMusic,
                onClearBgMusic = viewModel::clearBgMusic,
                onBgMusicVolumeChanged = viewModel::setBgMusicVolume,
            )
            EditorTab.FILTERS -> FiltersToolPanel(
                state = state,
                onSelectFilter = viewModel::selectFilter,
                onIntensityChanged = viewModel::setFilterIntensity,
                onBrightnessChanged = viewModel::setBrightness,
                onContrastChanged = viewModel::setContrast,
                onSaturationChanged = viewModel::setSaturation,
                onWarmthChanged = viewModel::setWarmth,
            )
            EditorTab.EFFECTS -> EffectsToolPanel(
                state = state,
                onSelectEffect = viewModel::selectEffect,
                onEffectIntensityChanged = viewModel::setEffectIntensity,
                onSelectTransition = viewModel::selectTransition,
                onTransitionDurationChanged = viewModel::setTransitionDuration,
                onToggleIntro = viewModel::toggleTransitionIntro,
                onToggleOutro = viewModel::toggleTransitionOutro,
            )
            EditorTab.BRAND -> BrandToolPanel(
                state = state,
                onWatermarkEnabledChanged = viewModel::setWatermarkEnabled,
                onIncludeAppLogoChanged = viewModel::setIncludeAppLogo,
                onPickCustomLogo = onPickCustomLogo,
                onResetLogo = { viewModel.setCustomLogo(null) },
                onBrandTextChanged = viewModel::setBrandText,
                onPositionChanged = viewModel::setWatermarkPosition,
                onStyleChanged = viewModel::setWatermarkStyle,
                onOpacityChanged = viewModel::setWatermarkOpacity,
                onScaleChanged = viewModel::setWatermarkScale,
            )
        }
    }
}

@Composable
private fun EditorTabDock(
    activeTab: EditorTab,
    onSelectTab: (EditorTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = StudioObsidian,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    EditorTab.EDIT -> Icons.Rounded.ContentCut
                    EditorTab.AUDIO -> Icons.Rounded.GraphicEq
                    EditorTab.FILTERS -> Icons.Rounded.Palette
                    EditorTab.EFFECTS -> Icons.Rounded.AutoAwesome
                    EditorTab.BRAND -> Icons.Rounded.Verified
                }
                val activeColor = if (tab == EditorTab.AUDIO) StudioCyan else StudioAmber

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) activeColor.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
