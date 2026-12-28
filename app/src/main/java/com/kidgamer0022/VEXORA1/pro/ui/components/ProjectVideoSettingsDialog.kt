package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.app.ActivityManager
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.kidgamer0022.VEXORA1.pro.R
import com.kidgamer0022.VEXORA1.pro.engine.CanvasSnapHelper
import com.kidgamer0022.VEXORA1.pro.engine.ProjectGraphEngine
import com.kidgamer0022.VEXORA1.pro.model.AspectRatio
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectVideoSettingsDialog(
    project: Project,
    onApply: (ExportResolution, FrameRate, AspectRatio, Long?) -> Unit,
    onUpdateDuration: ((Long, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var selectedResolution by remember(project.id) { mutableStateOf(project.resolution) }
    var selectedFrameRate by remember(project.id) { mutableStateOf(project.frameRate) }
    var selectedAspectRatio by remember(project.id) { mutableStateOf(project.aspectRatio) }
    var selectedBgColorHex by remember(project.id) { mutableStateOf(project.previewBgColorHex) }

    val farthestClipEndMs = remember(project.tracks) { project.farthestClipEndMs() }
    var isCustomEnd by remember(project.id, project.isDurationCustom) { mutableStateOf(project.isDurationCustom) }
    var draftDurationMs by remember(project.id, project.durationMs) { mutableStateOf(project.durationMs) }
    var durationInputText by remember(project.id, project.durationMs) {
        mutableStateOf(formatEditableEndText(project.durationMs))
    }

    fun applyDraftDuration(newMs: Long, custom: Boolean) {
        val clamped = newMs.coerceIn(1_000L, 86_400_000L)
        draftDurationMs = clamped
        isCustomEnd = custom
        durationInputText = formatEditableEndText(clamped)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(uiConfig.cardShape)
                .testTag("project_video_settings_dialog"),
            color = palette.surface,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.video_settings_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.video_settings_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("video_settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Video Settings",
                            tint = palette.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                if (onUpdateDuration != null) {
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_settings_end_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Video End & Length",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accentPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isCustomEnd) {
                                        "Custom • ${formatDurationWithTenths(draftDurationMs)}"
                                    } else {
                                        "Auto (Farthest Clip) • ${formatDurationWithTenths(draftDurationMs)}"
                                    },
                                    color = palette.accentSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("video_settings_end_status")
                                )
                            }

                            Text(
                                text = if (farthestClipEndMs > 0L) {
                                    "Farthest clip ends at ${formatDurationWithTenths(farthestClipEndMs)}. Edit freely or snap back anytime."
                                } else {
                                    "No clips on timeline yet (default 00:10.0)."
                                },
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )

                            androidx.compose.material3.OutlinedTextField(
                                value = durationInputText,
                                onValueChange = { raw ->
                                    durationInputText = raw.take(16)
                                    parseEditableEndToMs(raw)?.let { parsedMs ->
                                        draftDurationMs = parsedMs
                                        isCustomEnd = true
                                    }
                                },
                                singleLine = true,
                                label = { Text("End Time (sec or MM:SS)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_settings_end_input")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(-5_000L to "-5s", -1_000L to "-1s", 1_000L to "+1s", 5_000L to "+5s").forEach { (delta, label) ->
                                    OutlinedButton(
                                        onClick = { applyDraftDuration(draftDurationMs + delta, custom = true) },
                                        shape = uiConfig.chipShape,
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(48.dp)
                                            .testTag("video_settings_step_${label.replace("+", "plus_").replace("-", "minus_")}")
                                    ) {
                                        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Surface(
                                    color = if (!isCustomEnd) palette.accentContainer else palette.surface,
                                    shape = uiConfig.chipShape,
                                    border = BorderStroke(
                                        1.dp,
                                        if (!isCustomEnd) palette.accentPrimary else palette.accentSecondary
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(uiConfig.chipShape)
                                        .clickable {
                                            applyDraftDuration(project.resolvedAutoDurationMs(), custom = false)
                                        }
                                        .testTag("video_settings_fit_end_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (farthestClipEndMs > 0L) {
                                                "Fit to Farthest Clip (${formatDurationWithTenths(farthestClipEndMs)})"
                                            } else {
                                                "Auto-Fit End"
                                            },
                                            color = if (!isCustomEnd) palette.onAccentContainer else palette.accentSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.video_settings_resolution),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportResolution.entries.forEach { res ->
                        val selected = selectedResolution == res
                        Surface(
                            color = if (selected) palette.accentContainer else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) palette.accentPrimary else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { selectedResolution = res }
                                .testTag("video_settings_res_${res.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = res.label,
                                    color = if (selected) palette.onAccentContainer else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${res.width}×${res.height}",
                                    color = palette.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.video_settings_frame_rate),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrameRate.entries.forEach { fps ->
                        val selected = selectedFrameRate == fps
                        Surface(
                            color = if (selected) palette.accentContainer else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) palette.accentPrimary else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { selectedFrameRate = fps }
                                .testTag("video_settings_fps_${fps.fps}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${fps.fps} FPS",
                                    color = if (selected) palette.onAccentContainer else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = fps.label.substringAfter("(").substringBefore(")"),
                                    color = palette.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.video_settings_aspect_ratio),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatio.entries.forEach { ratio ->
                        val selected = selectedAspectRatio == ratio
                        Surface(
                            color = if (selected) palette.accentContainer else palette.surfaceVariant,
                            shape = uiConfig.chipShape,
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) palette.accentPrimary else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(uiConfig.chipShape)
                                .clickable { selectedAspectRatio = ratio }
                                .testTag("video_settings_ratio_${ratio.ratioText.replace(":", "_")}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = ratio.ratioText,
                                    color = if (selected) palette.onAccentContainer else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ratio.useCase.substringBefore(" /"),
                                    color = palette.textMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.video_settings_background),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CanvasSnapHelper.PRESET_BACKGROUND_COLORS.forEach { (label, hex) ->
                        val selected = selectedBgColorHex == hex
                        Surface(
                            color = if (selected) palette.accentContainer else palette.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) palette.accentPrimary else palette.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedBgColorHex = hex }
                                .testTag("video_settings_bg_${label.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (hex != null) Color(hex) else palette.border)
                                        .border(1.dp, palette.border, CircleShape)
                                )
                                Text(
                                    text = label,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                val ctx = LocalContext.current
                val activeFxCount = remember(project) {
                    project.tracks.flatMap { it.clips }.sumOf { c -> c.effects.count { it.isEnabled } }
                }
                val memInfo = remember(ctx) {
                    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
                }
                val adaptiveProfile = remember(selectedResolution, selectedFrameRate, activeFxCount, memInfo) {
                    ProjectGraphEngine.recommendAdaptivePreview(
                        resolution = selectedResolution,
                        frameRate = selectedFrameRate,
                        activeEffectCount = activeFxCount,
                        availableRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1024L),
                        isLowMemory = memInfo.lowMemory
                    )
                }
                Surface(
                    color = palette.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adaptive_preview_advisor_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Adaptive Preview: ${adaptiveProfile.label}",
                            color = palette.accentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${adaptiveProfile.rationale} Cache: ${adaptiveProfile.cacheBudgetMb} MB.",
                            color = palette.textSecondary,
                            fontSize = 10.sp
                        )
                        if (adaptiveProfile.recommendedResolution != selectedResolution ||
                            adaptiveProfile.recommendedFps != selectedFrameRate
                        ) {
                            OutlinedButton(
                                onClick = {
                                    selectedResolution = adaptiveProfile.recommendedResolution
                                    selectedFrameRate = adaptiveProfile.recommendedFps
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_adaptive_profile_button")
                            ) {
                                Text(
                                    text = "Apply ${adaptiveProfile.recommendedResolution.label} • ${adaptiveProfile.recommendedFps.fps} FPS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, palette.border),
                        shape = uiConfig.buttonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_settings_cancel_button")
                    ) {
                        Text("Cancel", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val parsedTypedMs = parseEditableEndToMs(durationInputText)
                            val finalDurMs = (parsedTypedMs ?: draftDurationMs).coerceIn(1_000L, 86_400_000L)
                            onApply(
                                selectedResolution,
                                selectedFrameRate,
                                selectedAspectRatio,
                                selectedBgColorHex
                            )
                            onUpdateDuration?.invoke(finalDurMs, isCustomEnd)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = uiConfig.buttonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_settings_apply_button")
                    ) {
                        Text(
                            text = stringResource(R.string.video_settings_apply),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

internal fun formatDurationWithTenths(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalTenths = (safeMs + 50L) / 100L
    val mins = totalTenths / 600L
    val secs = (totalTenths % 600L) / 10L
    val tenths = totalTenths % 10L
    return String.format(java.util.Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

internal fun formatEditableEndText(ms: Long): String {
    val safeMs = ms.coerceAtLeast(1_000L)
    return if (safeMs % 1000L == 0L) {
        String.format(java.util.Locale.US, "%.0f", safeMs / 1000.0)
    } else {
        String.format(java.util.Locale.US, "%.1f", safeMs / 1000.0)
    }
}

internal fun parseEditableEndToMs(raw: String): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.contains(':')) {
        val parts = trimmed.split(':')
        if (parts.size == 2) {
            val mins = parts[0].trim().toDoubleOrNull() ?: return null
            val secs = parts[1].trim().toDoubleOrNull() ?: return null
            if (mins < 0.0 || secs < 0.0) return null
            return ((mins * 60.0 + secs) * 1000.0).toLong().coerceIn(1_000L, 86_400_000L)
        }
        return null
    }
    val secs = trimmed.toDoubleOrNull() ?: return null
    if (secs <= 0.0) return null
    return (secs * 1000.0).toLong().coerceIn(1_000L, 86_400_000L)
}
