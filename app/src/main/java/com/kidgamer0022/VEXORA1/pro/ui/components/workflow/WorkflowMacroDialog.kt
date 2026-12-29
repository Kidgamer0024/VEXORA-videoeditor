package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.data.StudioSettingsManager
import com.kidgamer0022.VEXORA1.pro.engine.DryRunStepStatus
import com.kidgamer0022.VEXORA1.pro.engine.MacroActionType
import com.kidgamer0022.VEXORA1.pro.engine.MacroCondition
import com.kidgamer0022.VEXORA1.pro.engine.MacroDryRunReport
import com.kidgamer0022.VEXORA1.pro.engine.MacroExecutionContext
import com.kidgamer0022.VEXORA1.pro.engine.MacroIssueSeverity
import com.kidgamer0022.VEXORA1.pro.engine.MacroStep
import com.kidgamer0022.VEXORA1.pro.engine.WorkflowMacro
import com.kidgamer0022.VEXORA1.pro.engine.WorkflowMacroEngine
import com.kidgamer0022.VEXORA1.pro.engine.WorkflowMacroStore
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.ThemeManager
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MacroDialogTab(val label: String) {
    BUILD("Build"),
    HISTORY("History"),
    LOG("Log")
}

/**
 * Interactive workflow macro studio supporting conditional branches, live validation,
 * conflict detection, dry-run preview, version rollback, and persistent execution logs.
 */
@Composable
fun WorkflowMacroDialog(
    project: Project?,
    viewModel: EditorViewModel?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var macros by remember(context) { mutableStateOf(WorkflowMacroStore.loadMacros(context)) }
    var executionLog by remember(context) { mutableStateOf(WorkflowMacroStore.loadLog(context)) }
    var selectedMacroId by remember { mutableStateOf(macros.firstOrNull()?.id.orEmpty()) }
    var activeTab by remember { mutableStateOf(MacroDialogTab.BUILD) }
    var dryRunReport by remember { mutableStateOf<MacroDryRunReport?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }

    val selectedMacro = macros.firstOrNull { it.id == selectedMacroId } ?: macros.firstOrNull()
    var nameDraft by remember(selectedMacro?.id, selectedMacro?.version) {
        mutableStateOf(selectedMacro?.name.orEmpty())
    }
    var pendingCondition by remember { mutableStateOf(MacroCondition.ALWAYS) }

    val availableRamMb = remember(context) { readDeviceRamMb(context) }
    val macroContext = remember(project, availableRamMb) {
        if (project != null) {
            MacroExecutionContext.fromProject(project, availableRamMb)
        } else {
            MacroExecutionContext(
                hasDurationMismatch = false,
                memoryPressure = com.kidgamer0022.VEXORA1.pro.engine.MemoryPressure.LOW,
                integrityIssueCount = 0,
                overlapCount = 0,
                clipCount = 0
            )
        }
    }

    val handlers = remember(viewModel, context) {
        buildMap<MacroActionType, () -> Unit> {
            if (viewModel != null) {
                put(MacroActionType.FIT_VIDEO_END) { viewModel.fitProjectDurationToFarthestClip() }
                put(MacroActionType.RESET_CLIP_TRANSFORMS) { viewModel.batchResetClipTransforms() }
                put(MacroActionType.ENABLE_PROXIES) { viewModel.setUseProxiesEnabled(true) }
                put(MacroActionType.DISABLE_PROXIES) { viewModel.setUseProxiesEnabled(false) }
                put(MacroActionType.ENABLE_MAGNETIC_SNAP) { viewModel.setMagneticSnapEnabled(true) }
                put(MacroActionType.DISABLE_MAGNETIC_SNAP) { viewModel.setMagneticSnapEnabled(false) }
                put(MacroActionType.ENABLE_HW_ACCEL) { viewModel.setHardwareAccelerationEnabled(true) }
                put(MacroActionType.DISABLE_HW_ACCEL) { viewModel.setHardwareAccelerationEnabled(false) }
            } else {
                put(MacroActionType.ENABLE_PROXIES) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultUseProxies = true) }
                }
                put(MacroActionType.DISABLE_PROXIES) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultUseProxies = false) }
                }
                put(MacroActionType.ENABLE_MAGNETIC_SNAP) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultMagneticSnap = true) }
                }
                put(MacroActionType.DISABLE_MAGNETIC_SNAP) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultMagneticSnap = false) }
                }
                put(MacroActionType.ENABLE_HW_ACCEL) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultHardwareAcceleration = true) }
                }
                put(MacroActionType.DISABLE_HW_ACCEL) {
                    StudioSettingsManager.updateSettings(context) { it.copy(defaultHardwareAcceleration = false) }
                }
            }
            put(MacroActionType.RESET_STUDIO_DEFAULTS) {
                StudioSettingsManager.resetToDefaults(context)
                ThemeManager.resetUiConfig(context)
                val defaults = StudioSettingsManager.settings.value
                viewModel?.setHardwareAccelerationEnabled(defaults.defaultHardwareAcceleration)
                viewModel?.setPreviewRenderScale(defaults.defaultPreviewScale)
                viewModel?.setMagneticSnapEnabled(defaults.defaultMagneticSnap)
                viewModel?.setUseProxiesEnabled(defaults.defaultUseProxies)
            }
        }
    }

    fun persistMacros(next: List<WorkflowMacro>) {
        macros = next
        WorkflowMacroStore.saveMacros(context, next)
    }

    fun updateSelected(transform: (WorkflowMacro) -> WorkflowMacro) {
        val current = selectedMacro ?: return
        val updated = transform(current)
        val next = macros.map { if (it.id == current.id) updated else it }
        persistMacros(next)
        dryRunReport = null
    }

    val validationIssues = remember(selectedMacro, nameDraft) {
        selectedMacro?.let { WorkflowMacroEngine.validateMacro(it.copy(name = nameDraft)) }.orEmpty()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = uiConfig.cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(uiConfig.cardShape)
                .testTag("workflow_macro_dialog")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = "Workflow macros",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Workflow Macros",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${macros.size} saved • Conditional steps & dry-run",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("macro_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close workflow macros",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Macro selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    macros.forEach { macro ->
                        FilterChip(
                            selected = selectedMacro?.id == macro.id,
                            onClick = {
                                selectedMacroId = macro.id
                                dryRunReport = null
                                statusText = null
                            },
                            label = {
                                Text(
                                    text = "${macro.name} (v${macro.version})",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("macro_chip_${macro.id}")
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val created = WorkflowMacro(
                                name = "Macro ${macros.size + 1}",
                                steps = listOf(MacroStep(action = MacroActionType.FIT_VIDEO_END))
                            )
                            persistMacros(macros + created)
                            selectedMacroId = created.id
                            activeTab = MacroDialogTab.BUILD
                            dryRunReport = null
                            statusText = "Created '${created.name}'"
                            statusError = false
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = uiConfig.buttonShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("macro_create_new_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", fontSize = 11.sp)
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MacroDialogTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = {
                                val suffix = when (tab) {
                                    MacroDialogTab.BUILD -> selectedMacro?.steps?.size?.let { " ($it)" }.orEmpty()
                                    MacroDialogTab.HISTORY -> selectedMacro?.history?.size?.let { " ($it)" }.orEmpty()
                                    MacroDialogTab.LOG -> " (${executionLog.size})"
                                }
                                Text("${tab.label}$suffix", fontSize = 11.sp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("macro_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 370.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedMacro == null) {
                        Text(
                            text = "Create a macro to automate repeatable editing steps.",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        when (activeTab) {
                            MacroDialogTab.BUILD -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = nameDraft,
                                        onValueChange = { nameDraft = it },
                                        label = { Text("Macro Name", fontSize = 11.sp) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.accentPrimary,
                                            unfocusedBorderColor = palette.border,
                                            focusedTextColor = palette.textPrimary,
                                            unfocusedTextColor = palette.textPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("macro_name_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            updateSelected { current ->
                                                WorkflowMacroEngine.updateMacroWithHistory(
                                                    existing = current,
                                                    newName = nameDraft,
                                                    newSteps = current.steps
                                                )
                                            }
                                            statusError = false
                                            statusText = "Saved name (v${selectedMacro.version + 1})"
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("macro_save_name_btn")
                                    ) {
                                        Text("Save", fontSize = 11.sp)
                                    }
                                    if (macros.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val remaining = macros.filterNot { it.id == selectedMacro.id }
                                                persistMacros(remaining)
                                                selectedMacroId = remaining.firstOrNull()?.id.orEmpty()
                                                dryRunReport = null
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("macro_delete_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete macro",
                                                tint = palette.danger
                                            )
                                        }
                                    }
                                }

                                // Validation & conflicts
                                if (validationIssues.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (validationIssues.any { it.severity == MacroIssueSeverity.ERROR }) palette.danger
                                            else palette.accentTertiary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            validationIssues.forEach { issue ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Warning,
                                                        contentDescription = null,
                                                        tint = if (issue.severity == MacroIssueSeverity.ERROR) palette.danger else palette.accentTertiary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = issue.message,
                                                        color = palette.textPrimary,
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Current steps
                                Text(
                                    text = "Steps (${selectedMacro.steps.size})",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                selectedMacro.steps.forEachIndexed { index, step ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.cardBg,
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${index + 1}. ${step.action.label}",
                                                    color = palette.textPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = step.condition.label,
                                                    color = palette.textMuted,
                                                    fontSize = 9.sp
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    updateSelected { current ->
                                                        WorkflowMacroEngine.updateMacroWithHistory(
                                                            existing = current,
                                                            newName = nameDraft,
                                                            newSteps = current.steps.filterNot { it.id == step.id }
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("macro_remove_step_$index")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove step ${step.action.label}",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Condition picker + Add step chips
                                Text(
                                    text = "Add step condition",
                                    color = palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MacroCondition.entries.forEach { condition ->
                                        FilterChip(
                                            selected = pendingCondition == condition,
                                            onClick = { pendingCondition = condition },
                                            label = { Text(condition.label, fontSize = 10.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentContainer,
                                                selectedLabelColor = palette.onAccentContainer
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("macro_condition_${condition.name.lowercase()}")
                                        )
                                    }
                                }
                                Text(
                                    text = "Tap an action to append",
                                    color = palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MacroActionType.entries.forEach { actionType ->
                                        OutlinedButton(
                                            onClick = {
                                                updateSelected { current ->
                                                    WorkflowMacroEngine.updateMacroWithHistory(
                                                        existing = current,
                                                        newName = nameDraft,
                                                        newSteps = current.steps + MacroStep(
                                                            action = actionType,
                                                            condition = pendingCondition
                                                        )
                                                    )
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = uiConfig.buttonShape,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("macro_add_action_${actionType.name.lowercase()}")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(actionType.label, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                }

                                // Dry-run preview block
                                dryRunReport?.let { report ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.surfaceVariant,
                                        border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("macro_dry_run_report")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Dry-Run Preview: ${report.plannedRunCount} will run, ${report.skippedCount} skipped",
                                                color = palette.accentPrimary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            report.steps.forEach { step ->
                                                val color = when (step.status) {
                                                    DryRunStepStatus.WILL_RUN -> palette.success
                                                    DryRunStepStatus.SKIPPED_CONDITION -> palette.textMuted
                                                    DryRunStepStatus.BLOCKED_ERROR -> palette.danger
                                                }
                                                Text(
                                                    text = "${step.index}. ${step.action.label} — ${step.status.label}",
                                                    color = color,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            MacroDialogTab.HISTORY -> {
                                if (selectedMacro.history.isEmpty()) {
                                    Text(
                                        text = "No prior versions yet. Editing steps saves a snapshot automatically.",
                                        color = palette.textMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
                                    selectedMacro.history.forEach { snap ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.cardBg,
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(Icons.Default.History, contentDescription = null, tint = palette.accentSecondary, modifier = Modifier.size(13.dp))
                                                        Text(
                                                            text = "v${snap.version} • ${snap.name}",
                                                            color = palette.textPrimary,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    Text(
                                                        text = "${snap.steps.size} step(s) • ${fmt.format(Date(snap.savedAtMs))}",
                                                        color = palette.textMuted,
                                                        fontSize = 9.sp
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        updateSelected { current ->
                                                            WorkflowMacroEngine.restoreMacroVersion(current, snap.version)
                                                        }
                                                        activeTab = MacroDialogTab.BUILD
                                                        statusError = false
                                                        statusText = "Restored steps from v${snap.version}"
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("macro_restore_v_${snap.version}")
                                                ) {
                                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Restore", fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            MacroDialogTab.LOG -> {
                                if (executionLog.isEmpty()) {
                                    Text(
                                        text = "No macro runs recorded yet.",
                                        color = palette.textMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                } else {
                                    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
                                    executionLog.forEach { entry ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.cardBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (entry.failedCount > 0) palette.danger.copy(alpha = 0.6f) else palette.border
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = "${entry.macroName} (v${entry.macroVersion}) • ${fmt.format(Date(entry.timestampMs))}",
                                                    color = palette.textPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = entry.summary,
                                                    color = if (entry.failedCount > 0) palette.danger else palette.success,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                statusText?.let { msg ->
                    Text(
                        text = msg,
                        color = if (statusError) palette.danger else palette.success,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("macro_status_text")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Action buttons
                if (selectedMacro != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val effective = selectedMacro.copy(name = nameDraft)
                                dryRunReport = WorkflowMacroEngine.dryRun(effective, macroContext)
                                activeTab = MacroDialogTab.BUILD
                            },
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("macro_dry_run_btn")
                        ) {
                            Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Dry Run", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val effective = selectedMacro.copy(name = nameDraft)
                                val entry = WorkflowMacroEngine.executeMacro(
                                    macro = effective,
                                    context = macroContext,
                                    handlers = handlers
                                )
                                val nextLog = WorkflowMacroEngine.appendLogEntry(executionLog, entry)
                                executionLog = nextLog
                                WorkflowMacroStore.saveLog(context, nextLog)
                                statusError = entry.failedCount > 0
                                statusText = "${entry.macroName}: ${entry.summary}"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("macro_run_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Run Macro", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
