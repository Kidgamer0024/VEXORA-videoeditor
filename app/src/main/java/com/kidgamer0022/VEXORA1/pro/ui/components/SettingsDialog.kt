package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.data.StudioSettingsManager
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.ThemeManager
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioStrings
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

@Composable
fun SettingsDialog(
    viewModel: EditorViewModel? = null,
    onOpenThemePicker: () -> Unit,
    onOpenVideoLibrary: (() -> Unit)? = null,
    onAddVideoToLibrary: (() -> Unit)? = null,
    onOpenVideoSettings: (() -> Unit)? = null,
    onOpenAiAssistant: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val strings = studioStrings()
    val context = LocalContext.current
    var showCommandPalette by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(uiConfig.cardShape)
                .testTag("studio_settings_dialog"),
            color = palette.surface,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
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
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = strings.settingsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.languageLabel} • ${strings.customThemes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Settings",
                            tint = palette.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                StudioSettingsContent(
                    viewModel = viewModel,
                    onOpenThemePicker = {
                        onDismiss()
                        onOpenThemePicker()
                    },
                    onOpenVideoLibrary = onOpenVideoLibrary,
                    onAddVideoToLibrary = onAddVideoToLibrary,
                    footerExtra = {
                        if (onOpenVideoSettings != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenVideoSettings()
                                },
                                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f)),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(uiConfig.scaledDp(48f))
                                    .testTag("settings_video_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Video Settings",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Video Settings (Resolution / FPS / Ratio)",
                                    color = palette.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (onOpenAiAssistant != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenAiAssistant()
                                },
                                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.6f)),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(uiConfig.scaledDp(48f))
                                    .testTag("settings_ai_assistant_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Project Assistant",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "AI Project Assistant",
                                    color = palette.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showCommandPalette = true },
                            border = BorderStroke(1.dp, palette.border),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(uiConfig.scaledDp(48f))
                                .testTag("settings_command_palette_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Commands and keyboard shortcuts",
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Commands & Shortcuts",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    StudioSettingsManager.resetToDefaults(context)
                                    ThemeManager.resetUiConfig(context)
                                    val defaults = StudioSettingsManager.settings.value
                                    viewModel?.setHardwareAccelerationEnabled(defaults.defaultHardwareAcceleration)
                                    viewModel?.setPreviewRenderScale(defaults.defaultPreviewScale)
                                    viewModel?.setMagneticSnapEnabled(defaults.defaultMagneticSnap)
                                    viewModel?.setUseProxiesEnabled(defaults.defaultUseProxies)
                                },
                                border = BorderStroke(1.dp, palette.border),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(uiConfig.scaledDp(48f))
                                    .testTag("settings_reset_defaults_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.resetDefaults, color = palette.textSecondary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentPrimary,
                                    contentColor = palette.onAccentPrimary
                                ),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(uiConfig.scaledDp(48f))
                                    .testTag("settings_done_button")
                            ) {
                                Text(strings.done, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                )
            }
        }
    }

    if (showCommandPalette) {
        val handlers = buildMap<String, () -> Unit> {
            put(CommandPaletteEngine.ACTION_THEME_PICKER) {
                onDismiss()
                onOpenThemePicker()
            }
            if (onOpenVideoSettings != null) {
                put(CommandPaletteEngine.ACTION_VIDEO_SETTINGS) {
                    onDismiss()
                    onOpenVideoSettings()
                }
            }
            if (onOpenVideoLibrary != null) {
                put(CommandPaletteEngine.ACTION_VIDEO_LIBRARY) {
                    onDismiss()
                    onOpenVideoLibrary()
                }
            }
            if (onOpenAiAssistant != null) {
                put(CommandPaletteEngine.ACTION_AI_ASSISTANT) {
                    onDismiss()
                    onOpenAiAssistant()
                }
            }
            if (viewModel != null) {
                put(CommandPaletteEngine.ACTION_UNDO) { viewModel.undo() }
                put(CommandPaletteEngine.ACTION_REDO) { viewModel.redo() }
                put(CommandPaletteEngine.ACTION_TOGGLE_PROXIES) { viewModel.toggleUseProxies() }
                put(CommandPaletteEngine.ACTION_TOGGLE_MAGNETIC_SNAP) { viewModel.toggleMagneticSnap() }
                put(CommandPaletteEngine.ACTION_TOGGLE_HW_ACCEL) { viewModel.toggleHardwareAcceleration() }
            }
            put(CommandPaletteEngine.ACTION_RESET_DEFAULTS) {
                StudioSettingsManager.resetToDefaults(context)
                ThemeManager.resetUiConfig(context)
                val defaults = StudioSettingsManager.settings.value
                viewModel?.setHardwareAccelerationEnabled(defaults.defaultHardwareAcceleration)
                viewModel?.setPreviewRenderScale(defaults.defaultPreviewScale)
                viewModel?.setMagneticSnapEnabled(defaults.defaultMagneticSnap)
                viewModel?.setUseProxiesEnabled(defaults.defaultUseProxies)
            }
        }
        CommandPaletteDialog(
            actionHandlers = handlers,
            onDismiss = { showCommandPalette = false }
        )
    }
}
