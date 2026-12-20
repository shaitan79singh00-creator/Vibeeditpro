package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AspectRatioPreset
import com.example.model.FilterCategory
import com.example.model.FilterPreset
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.WatermarkPosition
import com.example.model.WatermarkStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceElevated
import com.example.viewmodel.EditorUiState
import kotlin.math.roundToInt

@Composable
fun EditToolPanel(
    state: EditorUiState,
    onTrimChanged: (Long, Long) -> Unit,
    onSeek: (Long) -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onAspectRatioChanged: (AspectRatioPreset) -> Unit,
    onRotate90: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        InteractiveTrimTimeline(
            durationMs = state.video.durationMs,
            trimStartMs = state.trimStartMs,
            trimEndMs = state.trimEndMs,
            currentPositionMs = state.currentPositionMs,
            onTrimChanged = onTrimChanged,
            onSeek = onSeek,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeaderLabel("Playback Speed")
            val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                speeds.forEach { speed ->
                    val label = if (speed == 1.0f) "1.0x" else "${speed}x"
                    StudioChip(
                        label = label,
                        selected = kotlin.math.abs(state.playbackSpeed - speed) < 0.01f,
                        onClick = { onSpeedChanged(speed) },
                        testTag = "speed_chip_${label}",
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeaderLabel("Aspect Ratio")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AspectRatioPreset.entries.forEach { preset ->
                    StudioChip(
                        label = preset.label,
                        selected = state.aspectRatio == preset,
                        onClick = { onAspectRatioChanged(preset) },
                        accentColor = StudioCyan,
                        testTag = "aspect_chip_${preset.name.lowercase()}",
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalButton(
                onClick = onRotate90,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rotate_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = stringResource(R.string.cd_rotate),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rotate ${state.rotationDegrees}°")
            }
            OutlinedButton(
                onClick = onResetAll,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reset_all_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_reset))
            }
        }
    }
}

@Composable
fun AudioToolPanel(
    state: EditorUiState,
    onVoiceVolumeChanged: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onVoiceBoostChanged: (Float) -> Unit,
    onFadeInChanged: (Float) -> Unit,
    onFadeOutChanged: (Float) -> Unit,
    onPickBgMusic: () -> Unit,
    onClearBgMusic: () -> Unit,
    onBgMusicVolumeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = state.audio
    val voicePercent = (audio.voiceVolume * 100f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VoiceMeterBanner(
            gainPercent = (audio.effectiveVoiceGain * 100f).roundToInt(),
            dbLabel = audio.volumeDbLabel(),
            isMuted = audio.isMuted,
        )

        StudioSliderRow(
            label = "Voice & Video Volume",
            valueText = if (audio.isMuted) "MUTED" else "$voicePercent%",
            value = if (audio.isMuted) 0f else audio.voiceVolume,
            valueRange = 0f..2.0f,
            onValueChange = onVoiceVolumeChanged,
            accentColor = if (audio.isMuted) StudioCoral else StudioCyan,
            testTag = "voice_volume_slider",
        )

        // Quick volume presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onToggleMute,
                shape = RoundedCornerShape(10.dp),
                color = if (audio.isMuted) StudioCoral.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (audio.isMuted) StudioCoral else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("mute_toggle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (audio.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = stringResource(R.string.cd_mute_toggle),
                        tint = if (audio.isMuted) StudioCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (audio.isMuted) "Unmute" else "Mute",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (audio.isMuted) StudioCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            listOf(0.5f to "50%", 1.0f to "100%", 1.5f to "150%", 2.0f to "200%").forEach { (vol, lbl) ->
                StudioChip(
                    label = lbl,
                    selected = !audio.isMuted && kotlin.math.abs(audio.voiceVolume - vol) < 0.04f,
                    onClick = { onVoiceVolumeChanged(vol) },
                    accentColor = if (vol > 1.2f) StudioAmber else StudioCyan,
                    testTag = "volume_preset_$lbl",
                )
            }
        }

        StudioSliderRow(
            label = "Voice Clarity Boost",
            valueText = "+${(audio.voiceBoost * 45f).roundToInt()}%",
            value = audio.voiceBoost,
            valueRange = 0f..1f,
            onValueChange = onVoiceBoostChanged,
            accentColor = StudioAmber,
            testTag = "voice_boost_slider",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StudioSliderRow(
                label = "Fade In",
                valueText = "${"%.1f".format(audio.fadeInSec)}s",
                value = audio.fadeInSec,
                valueRange = 0f..3f,
                onValueChange = onFadeInChanged,
                accentColor = StudioCyan,
                modifier = Modifier.weight(1f),
            )
            StudioSliderRow(
                label = "Fade Out",
                valueText = "${"%.1f".format(audio.fadeOutSec)}s",
                value = audio.fadeOutSec,
                valueRange = 0f..3f,
                onValueChange = onFadeOutChanged,
                accentColor = StudioCyan,
                modifier = Modifier.weight(1f),
            )
        }

        // Background Music Track Picker
        Surface(
            color = StudioSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = StudioAmber,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = audio.bgMusicName ?: "Background Music",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (audio.bgMusicUri != null) "Custom track loaded" else "Optional soundtrack mixer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (audio.bgMusicUri != null) {
                        IconButton(onClick = onClearBgMusic) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove music",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onPickBgMusic,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_music_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Text(if (audio.bgMusicUri == null) "Add" else "Change")
                    }
                }
                if (audio.bgMusicUri != null) {
                    StudioSliderRow(
                        label = "Music Volume",
                        valueText = "${(audio.bgMusicVolume * 100f).roundToInt()}%",
                        value = audio.bgMusicVolume,
                        valueRange = 0f..1.5f,
                        onValueChange = onBgMusicVolumeChanged,
                        accentColor = StudioAmber,
                    )
                }
            }
        }
    }
}

@Composable
fun FiltersToolPanel(
    state: EditorUiState,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    onBrightnessChanged: (Float) -> Unit,
    onContrastChanged: (Float) -> Unit,
    onSaturationChanged: (Float) -> Unit,
    onWarmthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(FilterCategory.ALL) }
    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == FilterCategory.ALL) {
            FilterPreset.entries
        } else {
            listOf(FilterPreset.ORIGINAL) + FilterPreset.entries.filter { it.category == selectedCategory }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterCategory.entries.forEach { cat ->
                StudioChip(
                    label = cat.label,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    accentColor = StudioAmber,
                    testTag = "filter_cat_${cat.name.lowercase()}",
                )
            }
        }

        // 16 graded filter thumbnails
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filteredPresets, key = { it.name }) { preset ->
                FilterThumbnailCard(
                    preset = preset,
                    selected = state.color.filterPreset == preset,
                    videoThumbnail = state.previewThumbnail,
                    onClick = { onSelectFilter(preset) },
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StudioSliderRow(
                label = "Filter Strength · ${state.color.filterPreset.displayName}",
                valueText = "${(state.color.filterIntensity * 100f).roundToInt()}%",
                value = state.color.filterIntensity,
                valueRange = 0f..1f,
                onValueChange = onIntensityChanged,
                accentColor = StudioAmber,
                testTag = "filter_intensity_slider",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSliderRow(
                    label = "Brightness",
                    valueText = "${(state.color.brightness * 100f).roundToInt()}",
                    value = state.color.brightness,
                    valueRange = -1f..1f,
                    onValueChange = onBrightnessChanged,
                    accentColor = StudioCyan,
                    modifier = Modifier.weight(1f),
                )
                StudioSliderRow(
                    label = "Contrast",
                    valueText = "${"%.2f".format(state.color.contrast)}x",
                    value = state.color.contrast,
                    valueRange = 0.5f..1.8f,
                    onValueChange = onContrastChanged,
                    accentColor = StudioCyan,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSliderRow(
                    label = "Saturation",
                    valueText = "${(state.color.saturation * 100f).roundToInt()}%",
                    value = state.color.saturation,
                    valueRange = 0f..2f,
                    onValueChange = onSaturationChanged,
                    accentColor = StudioAmber,
                    modifier = Modifier.weight(1f),
                )
                StudioSliderRow(
                    label = "Warmth",
                    valueText = "${(state.color.warmth * 100f).roundToInt()}",
                    value = state.color.warmth,
                    valueRange = -1f..1f,
                    onValueChange = onWarmthChanged,
                    accentColor = StudioAmber,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun EffectsToolPanel(
    state: EditorUiState,
    onSelectEffect: (VideoEffectType) -> Unit,
    onEffectIntensityChanged: (Float) -> Unit,
    onSelectTransition: (TransitionType) -> Unit,
    onTransitionDurationChanged: (Float) -> Unit,
    onToggleIntro: () -> Unit,
    onToggleOutro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fx = state.effects
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Visual Effects
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                SectionHeaderLabel("Visual Effects")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(VideoEffectType.entries, key = { it.name }) { effect ->
                    val selected = fx.effect == effect
                    Surface(
                        onClick = { onSelectEffect(effect) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) StudioAmber.copy(alpha = 0.18f) else StudioSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) StudioAmber else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(96.dp)
                            .height(64.dp)
                            .testTag("effect_card_${effect.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = if (effect == VideoEffectType.NONE) Icons.Rounded.BlurOn else Icons.Rounded.MovieFilter,
                                contentDescription = null,
                                tint = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = effect.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (fx.effect != VideoEffectType.NONE) {
                StudioSliderRow(
                    label = "Effect Intensity · ${fx.effect.subtitle}",
                    valueText = "${(fx.effectIntensity * 100f).roundToInt()}%",
                    value = fx.effectIntensity,
                    valueRange = 0.1f..1f,
                    onValueChange = onEffectIntensityChanged,
                    accentColor = StudioAmber,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // Transitions
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                SectionHeaderLabel("Transition Effects")
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(TransitionType.entries, key = { it.name }) { transition ->
                    val selected = fx.transition == transition
                    Surface(
                        onClick = { onSelectTransition(transition) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) StudioCyan.copy(alpha = 0.18f) else StudioSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(108.dp)
                            .height(64.dp)
                            .testTag("transition_card_${transition.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = transition.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) StudioCyan else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = transition.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            if (fx.transition != TransitionType.NONE) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioSliderRow(
                        label = "Transition Duration",
                        valueText = "${"%.1f".format(fx.transitionDurationSec)}s",
                        value = fx.transitionDurationSec,
                        valueRange = 0.3f..3.0f,
                        onValueChange = onTransitionDurationChanged,
                        accentColor = StudioCyan,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioChip(
                            label = if (fx.applyTransitionIntro) "Intro: ON" else "Intro: OFF",
                            selected = fx.applyTransitionIntro,
                            onClick = onToggleIntro,
                            accentColor = StudioCyan,
                            modifier = Modifier.weight(1f),
                        )
                        StudioChip(
                            label = if (fx.applyTransitionOutro) "Outro: ON" else "Outro: OFF",
                            selected = fx.applyTransitionOutro,
                            onClick = onToggleOutro,
                            accentColor = StudioCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BrandToolPanel(
    state: EditorUiState,
    onWatermarkEnabledChanged: (Boolean) -> Unit,
    onIncludeAppLogoChanged: (Boolean) -> Unit,
    onPickCustomLogo: () -> Unit,
    onResetLogo: () -> Unit,
    onBrandTextChanged: (String) -> Unit,
    onPositionChanged: (WatermarkPosition) -> Unit,
    onStyleChanged: (WatermarkStyle) -> Unit,
    onOpacityChanged: (Float) -> Unit,
    onScaleChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wm = state.watermark
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Master Toggle Banner
        Surface(
            color = StudioSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (wm.enabled) StudioAmber.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = if (wm.enabled) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = "Export Logo & Watermark",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (wm.enabled) "Burned permanently on export" else "Clean export without watermark",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = wm.enabled,
                    onCheckedChange = onWatermarkEnabledChanged,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioObsidian,
                        checkedTrackColor = StudioAmber,
                    ),
                    modifier = Modifier.testTag("watermark_enabled_switch"),
                )
            }
        }

        if (wm.enabled) {
            // Brand text input
            OutlinedTextField(
                value = wm.brandText,
                onValueChange = onBrandTextChanged,
                label = { Text("Custom Brand / Channel Name") },
                placeholder = { Text(stringResource(R.string.default_watermark_text)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioAmber,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor = StudioAmber,
                    cursorColor = StudioAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watermark_text_input"),
            )

            // Logo picker buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onPickCustomLogo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_custom_logo_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = StudioAmber.copy(alpha = 0.16f),
                        contentColor = StudioAmber,
                    ),
                ) {
                    Icon(
                        Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.cd_import_logo),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (wm.customLogoUri == null) "Upload Logo" else "Change Logo")
                }
                if (wm.customLogoUri != null) {
                    OutlinedButton(
                        onClick = onResetLogo,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("App Logo")
                    }
                } else {
                    StudioChip(
                        label = if (wm.includeAppLogo) "Logo: ON" else "Logo: OFF",
                        selected = wm.includeAppLogo,
                        onClick = { onIncludeAppLogoChanged(!wm.includeAppLogo) },
                        accentColor = StudioCyan,
                    )
                }
            }

            // Style pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeaderLabel("Badge Style")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WatermarkStyle.entries.forEach { style ->
                        StudioChip(
                            label = style.label,
                            selected = wm.style == style,
                            onClick = { onStyleChanged(style) },
                            accentColor = StudioAmber,
                        )
                    }
                }
            }

            // Position grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeaderLabel("Placement")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WatermarkPosition.entries.forEach { pos ->
                        StudioChip(
                            label = pos.label,
                            selected = wm.position == pos,
                            onClick = { onPositionChanged(pos) },
                            accentColor = StudioCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioSliderRow(
                    label = "Opacity",
                    valueText = "${(wm.opacity * 100f).roundToInt()}%",
                    value = wm.opacity,
                    valueRange = 0.15f..1.0f,
                    onValueChange = onOpacityChanged,
                    accentColor = StudioAmber,
                    modifier = Modifier.weight(1f),
                )
                StudioSliderRow(
                    label = "Size",
                    valueText = "${(wm.scale * 100f).roundToInt()}%",
                    value = wm.scale,
                    valueRange = 0.5f..1.8f,
                    onValueChange = onScaleChanged,
                    accentColor = StudioCyan,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
