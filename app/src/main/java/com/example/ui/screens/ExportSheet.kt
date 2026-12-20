package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ExportFormat
import com.example.model.ExportQuality
import com.example.model.ExportResolution
import com.example.model.ExportStatus
import com.example.ui.components.SectionHeaderLabel
import com.example.ui.components.StudioChip
import com.example.ui.components.formatFileSize
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.viewmodel.EditorUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onSelectQuality: (ExportQuality) -> Unit,
    onSelectFps: (Int) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onImportVideo: () -> Unit,
    onShareExported: (Uri, String) -> Unit,
    onPlayExported: (Uri, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isExporting = state.exportStatus is ExportStatus.Exporting

    ModalBottomSheet(
        onDismissRequest = { if (!isExporting) onDismiss() },
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        AnimatedContent(
            targetState = state.exportStatus,
            label = "export_sheet_content",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) { status ->
            when (status) {
                is ExportStatus.Exporting -> {
                    ExportProgressContent(
                        status = status,
                        state = state,
                        onCancel = onCancelExport,
                    )
                }
                is ExportStatus.Success -> {
                    ExportSuccessContent(
                        status = status,
                        onPlay = { onPlayExported(status.shareUri, state.exportSettings.format.mimeType) },
                        onShare = { onShareExported(status.shareUri, state.exportSettings.format.mimeType) },
                        onDone = onDismiss,
                    )
                }
                is ExportStatus.Error -> {
                    ExportErrorContent(
                        message = status.message,
                        needsVideo = !state.video.isRealVideo,
                        onImportVideo = {
                            onDismiss()
                            onImportVideo()
                        },
                        onRetry = onStartExport,
                        onClose = onDismiss,
                    )
                }
                ExportStatus.Idle -> {
                    ExportConfigContent(
                        state = state,
                        onSelectResolution = onSelectResolution,
                        onSelectFormat = onSelectFormat,
                        onSelectQuality = onSelectQuality,
                        onSelectFps = onSelectFps,
                        onToggleWatermark = onToggleWatermark,
                        onStartExport = onStartExport,
                        onImportVideo = {
                            onDismiss()
                            onImportVideo()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportConfigContent(
    state: EditorUiState,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFormat: (ExportFormat) -> Unit,
    onSelectQuality: (ExportQuality) -> Unit,
    onSelectFps: (Int) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onStartExport: () -> Unit,
    onImportVideo: () -> Unit,
) {
    val export = state.exportSettings
    val trimmedMs = (state.trimEndMs - state.trimStartMs).coerceAtLeast(1_000L)
    val estMb = export.estimatedSizeMb(trimmedMs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Export Video",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${export.resolution.label} · ${export.fps} FPS · ${export.format.extension.uppercase()} · ~${"%.1f".format(estMb)} MB",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = StudioAmber,
                )
            }
            Surface(
                color = StudioCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = export.resolution.badge,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = StudioCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Resolution Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeaderLabel("Resolution")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExportResolution.entries.forEach { res ->
                    val selected = export.resolution == res
                    Surface(
                        onClick = { onSelectResolution(res) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) StudioAmber.copy(alpha = 0.18f) else StudioSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) StudioAmber else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("export_res_${res.label}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = res.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = res.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Format Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeaderLabel("Format & Codec")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { fmt ->
                            val selected = export.format == fmt
                            Surface(
                                onClick = { onSelectFormat(fmt) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) StudioCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .testTag("export_format_${fmt.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = fmt.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) StudioCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = fmt.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // FPS & Quality
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SectionHeaderLabel("Frame Rate")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(24, 30, 60).forEach { fps ->
                        StudioChip(
                            label = "$fps",
                            selected = export.fps == fps,
                            onClick = { onSelectFps(fps) },
                            accentColor = StudioAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SectionHeaderLabel("Bitrate")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExportQuality.entries.forEach { q ->
                        StudioChip(
                            label = q.label,
                            selected = export.quality == q,
                            onClick = { onSelectQuality(q) },
                            accentColor = StudioCyan,
                        )
                    }
                }
            }
        }

        // Branding & App Logo Summary Switch
        Surface(
            color = StudioSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (state.watermark.enabled) StudioAmber.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = if (state.watermark.enabled) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = "App Logo & Watermark",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (state.watermark.enabled) {
                                "\"${state.watermark.brandText.ifBlank { "CineForge" }}\" · ${state.watermark.position.label}"
                            } else {
                                "Watermark disabled for this export"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = state.watermark.enabled,
                    onCheckedChange = onToggleWatermark,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioObsidian,
                        checkedTrackColor = StudioAmber,
                    ),
                )
            }
        }

        // Primary Export CTA
        if (!state.video.isRealVideo) {
            Button(
                onClick = onImportVideo,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioAmber,
                    contentColor = StudioObsidian,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("export_import_first_button"),
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Import Video to Export",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        } else {
            Button(
                onClick = onStartExport,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioAmber,
                    contentColor = StudioObsidian,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_export_button"),
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export ${export.resolution.label} ${export.format.extension.uppercase()}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun ExportProgressContent(
    status: ExportStatus.Exporting,
    state: EditorUiState,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "${status.progress}%",
            style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily),
            color = StudioAmber,
        )
        Text(
            text = status.stageLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LinearProgressIndicator(
            progress = { status.progress / 100f },
            color = StudioAmber,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
        Text(
            text = "Rendering ${state.exportSettings.resolution.label} · ${state.exportSettings.format.label} · Voice ${(state.audio.voiceVolume * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cancel_export_button"),
        ) {
            Text("Cancel Export")
        }
    }
}

@Composable
private fun ExportSuccessContent(
    status: ExportStatus.Success,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(StudioEmerald.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = StudioEmerald,
                modifier = Modifier.size(36.dp),
            )
        }
        Text(
            text = "Video Exported!",
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "${status.resolutionLabel} · ${status.formatLabel} · ${formatFileSize(status.fileSizeBytes)}",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
            color = StudioEmerald,
        )
        Text(
            text = "Saved to ${status.outputPath}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onPlay,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioObsidian),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play")
            }
            Button(
                onClick = onShare,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share")
            }
        }
        OutlinedButton(
            onClick = onDone,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Done")
        }
    }
}

@Composable
private fun ExportErrorContent(
    message: String,
    needsVideo: Boolean,
    onImportVideo: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(StudioCoral.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioCoral, modifier = Modifier.size(32.dp))
        }
        Text(
            text = if (needsVideo) "No Video Imported" else "Export Interrupted",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = if (needsVideo) onImportVideo else onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(if (needsVideo) "Import Video" else "Try Again")
        }
        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Close")
        }
    }
}
