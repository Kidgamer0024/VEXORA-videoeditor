package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.Project
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class MacroActionType(
    val label: String,
    val description: String,
    val conflictGroup: String? = null
) {
    FIT_VIDEO_END(
        label = "Fit Video End",
        description = "Snap project duration to the end of the farthest clip"
    ),
    RESET_CLIP_TRANSFORMS(
        label = "Reset Transforms",
        description = "Reset scale, rotation, and position on all timeline clips"
    ),
    ENABLE_PROXIES(
        label = "Enable Proxies",
        description = "Turn on proxy playback for smoother timeline scrubbing",
        conflictGroup = "proxies"
    ),
    DISABLE_PROXIES(
        label = "Disable Proxies",
        description = "Turn off proxy playback to view full-resolution frames",
        conflictGroup = "proxies"
    ),
    ENABLE_MAGNETIC_SNAP(
        label = "Enable Snap",
        description = "Turn on magnetic snapping on the timeline",
        conflictGroup = "snap"
    ),
    DISABLE_MAGNETIC_SNAP(
        label = "Disable Snap",
        description = "Turn off magnetic snapping for free-form placement",
        conflictGroup = "snap"
    ),
    ENABLE_HW_ACCEL(
        label = "Enable GPU Accel",
        description = "Use hardware-accelerated decoding and rendering",
        conflictGroup = "hw_accel"
    ),
    DISABLE_HW_ACCEL(
        label = "Disable GPU Accel",
        description = "Use software decoding fallback",
        conflictGroup = "hw_accel"
    ),
    RESET_STUDIO_DEFAULTS(
        label = "Reset Defaults",
        description = "Restore default studio settings and preview scale"
    )
}

enum class MacroCondition(val label: String) {
    ALWAYS("Always run"),
    IF_DURATION_MISMATCH("If video end differs from clips"),
    IF_HIGH_MEMORY_PRESSURE("If memory pressure is High/Critical"),
    IF_HAS_INTEGRITY_ISSUES("If timeline has integrity warnings")
}

data class MacroStep(
    val id: String = UUID.randomUUID().toString(),
    val action: MacroActionType,
    val condition: MacroCondition = MacroCondition.ALWAYS
)

data class MacroVersionSnapshot(
    val version: Int,
    val savedAtMs: Long,
    val name: String,
    val steps: List<MacroStep>
)

data class WorkflowMacro(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val steps: List<MacroStep>,
    val version: Int = 1,
    val history: List<MacroVersionSnapshot> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class MacroIssueSeverity { WARNING, ERROR }

data class MacroValidationIssue(
    val severity: MacroIssueSeverity,
    val code: String,
    val message: String,
    val stepId: String? = null
)

data class MacroExecutionContext(
    val hasDurationMismatch: Boolean,
    val memoryPressure: MemoryPressure,
    val integrityIssueCount: Int,
    val overlapCount: Int,
    val clipCount: Int
) {
    companion object {
        fun fromProject(project: Project, availableRamMb: Int = 2048): MacroExecutionContext {
            val farthest = project.farthestClipEndMs()
            val mismatch = farthest > 0L && (project.isDurationCustom && project.durationMs != farthest)
            val mem = ProjectIntegrityEngine.estimateMemoryAndCache(project, availableRamMb)
            val issues = ProjectIntegrityEngine.auditProjectIntegrity(project)
            val overlaps = ProjectIntegrityEngine.detectTimelineOverlaps(project)
            return MacroExecutionContext(
                hasDurationMismatch = mismatch,
                memoryPressure = mem.pressure,
                integrityIssueCount = issues.size,
                overlapCount = overlaps.size,
                clipCount = project.tracks.sumOf { it.clips.size }
            )
        }
    }
}

enum class DryRunStepStatus(val label: String) {
    WILL_RUN("Will run"),
    SKIPPED_CONDITION("Skipped (condition false)"),
    BLOCKED_ERROR("Blocked")
}

data class MacroDryRunStepResult(
    val stepId: String,
    val index: Int,
    val action: MacroActionType,
    val condition: MacroCondition,
    val status: DryRunStepStatus,
    val detail: String
)

data class MacroDryRunReport(
    val macroName: String,
    val steps: List<MacroDryRunStepResult>,
    val issues: List<MacroValidationIssue>,
    val plannedRunCount: Int,
    val skippedCount: Int
) {
    val hasBlockingErrors: Boolean
        get() = issues.any { it.severity == MacroIssueSeverity.ERROR }
}

enum class MacroStepRunOutcome { SUCCEEDED, SKIPPED, FAILED }

data class MacroStepExecutionRecord(
    val action: MacroActionType,
    val outcome: MacroStepRunOutcome,
    val message: String
)

data class MacroExecutionLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val macroId: String,
    val macroName: String,
    val macroVersion: Int,
    val timestampMs: Long,
    val succeededCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val recovered: Boolean,
    val summary: String,
    val stepRecords: List<MacroStepExecutionRecord> = emptyList()
)

/**
 * Pure-Kotlin automation engine for Category 280 workflow macros:
 * step validation, conflict detection, version history & rollback,
 * conditional branches, dry-run preview, failure recovery, and execution logging.
 */
object WorkflowMacroEngine {

    const val MAX_HISTORY_SNAPSHOTS = 6
    const val MAX_LOG_ENTRIES = 25

    fun builtInStarterMacros(nowMs: Long = System.currentTimeMillis()): List<WorkflowMacro> = listOf(
        WorkflowMacro(
            id = "macro_smooth_heavy_edit",
            name = "Smooth Heavy Edit",
            description = "Turns on proxies and GPU acceleration when memory pressure climbs.",
            steps = listOf(
                MacroStep(id = "s_smooth_1", action = MacroActionType.ENABLE_PROXIES, condition = MacroCondition.IF_HIGH_MEMORY_PRESSURE),
                MacroStep(id = "s_smooth_2", action = MacroActionType.ENABLE_HW_ACCEL, condition = MacroCondition.ALWAYS),
                MacroStep(id = "s_smooth_3", action = MacroActionType.ENABLE_MAGNETIC_SNAP, condition = MacroCondition.ALWAYS)
            ),
            version = 1,
            updatedAtMs = nowMs
        ),
        WorkflowMacro(
            id = "macro_cleanup_fit_end",
            name = "Cleanup & Fit Video End",
            description = "Snaps duration to the farthest clip and keeps timeline snapping enabled.",
            steps = listOf(
                MacroStep(id = "s_clean_1", action = MacroActionType.FIT_VIDEO_END, condition = MacroCondition.IF_DURATION_MISMATCH),
                MacroStep(id = "s_clean_2", action = MacroActionType.ENABLE_MAGNETIC_SNAP, condition = MacroCondition.ALWAYS)
            ),
            version = 1,
            updatedAtMs = nowMs
        )
    )

    fun validateMacro(macro: WorkflowMacro): List<MacroValidationIssue> {
        val issues = mutableListOf<MacroValidationIssue>()
        if (macro.name.isBlank()) {
            issues.add(
                MacroValidationIssue(
                    severity = MacroIssueSeverity.ERROR,
                    code = "MACRO_EMPTY_NAME",
                    message = "Macro name cannot be empty."
                )
            )
        }
        if (macro.steps.isEmpty()) {
            issues.add(
                MacroValidationIssue(
                    severity = MacroIssueSeverity.ERROR,
                    code = "MACRO_NO_STEPS",
                    message = "Add at least one step before running this macro."
                )
            )
            return issues
        }

        val seenIds = mutableSetOf<String>()
        val actionsByGroup = mutableMapOf<String, MutableList<MacroStep>>()
        val seenActionCondition = mutableSetOf<Pair<MacroActionType, MacroCondition>>()

        macro.steps.forEach { step ->
            if (!seenIds.add(step.id)) {
                issues.add(
                    MacroValidationIssue(
                        severity = MacroIssueSeverity.ERROR,
                        code = "MACRO_DUPLICATE_STEP_ID",
                        message = "Duplicate step ID detected for '${step.action.label}'.",
                        stepId = step.id
                    )
                )
            }
            if (!seenActionCondition.add(step.action to step.condition)) {
                issues.add(
                    MacroValidationIssue(
                        severity = MacroIssueSeverity.WARNING,
                        code = "MACRO_DUPLICATE_STEP",
                        message = "Duplicate step '${step.action.label}' with the same condition.",
                        stepId = step.id
                    )
                )
            }
            step.action.conflictGroup?.let { group ->
                actionsByGroup.getOrPut(group) { mutableListOf() }.add(step)
            }
        }

        actionsByGroup.forEach { (group, stepsInGroup) ->
            val distinctActions = stepsInGroup.map { it.action }.distinct()
            if (distinctActions.size > 1) {
                val labels = distinctActions.joinToString(" & ") { it.label }
                issues.add(
                    MacroValidationIssue(
                        severity = MacroIssueSeverity.WARNING,
                        code = "MACRO_CONFLICT_${group.uppercase()}",
                        message = "Conflicting steps in same macro: $labels.",
                        stepId = stepsInGroup.last().id
                    )
                )
            }
        }

        val resetIndex = macro.steps.indexOfFirst { it.action == MacroActionType.RESET_STUDIO_DEFAULTS }
        if (resetIndex >= 0 && resetIndex < macro.steps.lastIndex) {
            issues.add(
                MacroValidationIssue(
                    severity = MacroIssueSeverity.WARNING,
                    code = "MACRO_RESET_MID_CHAIN",
                    message = "Reset Defaults runs before later steps and may undo earlier settings.",
                    stepId = macro.steps[resetIndex].id
                )
            )
        }

        return issues
    }

    fun evaluateCondition(condition: MacroCondition, context: MacroExecutionContext): Boolean =
        when (condition) {
            MacroCondition.ALWAYS -> true
            MacroCondition.IF_DURATION_MISMATCH -> context.hasDurationMismatch
            MacroCondition.IF_HIGH_MEMORY_PRESSURE ->
                context.memoryPressure == MemoryPressure.HIGH || context.memoryPressure == MemoryPressure.CRITICAL
            MacroCondition.IF_HAS_INTEGRITY_ISSUES ->
                context.integrityIssueCount > 0 || context.overlapCount > 0
        }

    fun dryRun(macro: WorkflowMacro, context: MacroExecutionContext): MacroDryRunReport {
        val issues = validateMacro(macro)
        val hasError = issues.any { it.severity == MacroIssueSeverity.ERROR }
        val stepResults = macro.steps.mapIndexed { idx, step ->
            val shouldRun = evaluateCondition(step.condition, context)
            val status = when {
                hasError -> DryRunStepStatus.BLOCKED_ERROR
                shouldRun -> DryRunStepStatus.WILL_RUN
                else -> DryRunStepStatus.SKIPPED_CONDITION
            }
            val detail = when (status) {
                DryRunStepStatus.WILL_RUN -> step.action.description
                DryRunStepStatus.SKIPPED_CONDITION -> "Condition not met: ${step.condition.label}"
                DryRunStepStatus.BLOCKED_ERROR -> "Resolve macro validation errors first"
            }
            MacroDryRunStepResult(
                stepId = step.id,
                index = idx + 1,
                action = step.action,
                condition = step.condition,
                status = status,
                detail = detail
            )
        }
        return MacroDryRunReport(
            macroName = macro.name,
            steps = stepResults,
            issues = issues,
            plannedRunCount = stepResults.count { it.status == DryRunStepStatus.WILL_RUN },
            skippedCount = stepResults.count { it.status == DryRunStepStatus.SKIPPED_CONDITION }
        )
    }

    /**
     * Executes a macro step-by-step using real action handlers with failure recovery.
     */
    fun executeMacro(
        macro: WorkflowMacro,
        context: MacroExecutionContext,
        handlers: Map<MacroActionType, () -> Unit>,
        stopOnError: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): MacroExecutionLogEntry {
        val validation = validateMacro(macro)
        if (validation.any { it.severity == MacroIssueSeverity.ERROR }) {
            val firstError = validation.first { it.severity == MacroIssueSeverity.ERROR }.message
            return MacroExecutionLogEntry(
                macroId = macro.id,
                macroName = macro.name,
                macroVersion = macro.version,
                timestampMs = nowMs,
                succeededCount = 0,
                skippedCount = macro.steps.size,
                failedCount = 1,
                recovered = true,
                summary = "Blocked: $firstError"
            )
        }

        val records = mutableListOf<MacroStepExecutionRecord>()
        var succeeded = 0
        var skipped = 0
        var failed = 0
        var haltedEarly = false

        for (step in macro.steps) {
            if (!evaluateCondition(step.condition, context)) {
                skipped++
                records.add(
                    MacroStepExecutionRecord(
                        action = step.action,
                        outcome = MacroStepRunOutcome.SKIPPED,
                        message = "Skipped (${step.condition.label})"
                    )
                )
                continue
            }
            val handler = handlers[step.action]
            if (handler == null) {
                skipped++
                records.add(
                    MacroStepExecutionRecord(
                        action = step.action,
                        outcome = MacroStepRunOutcome.SKIPPED,
                        message = "Action unavailable in current screen"
                    )
                )
                continue
            }
            try {
                handler()
                succeeded++
                records.add(
                    MacroStepExecutionRecord(
                        action = step.action,
                        outcome = MacroStepRunOutcome.SUCCEEDED,
                        message = "Completed"
                    )
                )
            } catch (e: Exception) {
                failed++
                records.add(
                    MacroStepExecutionRecord(
                        action = step.action,
                        outcome = MacroStepRunOutcome.FAILED,
                        message = e.message?.take(80) ?: "Step failed"
                    )
                )
                if (stopOnError) {
                    haltedEarly = true
                    break
                }
            }
        }

        val summary = buildString {
            append("$succeeded ran, $skipped skipped")
            if (failed > 0) append(", $failed failed")
            if (haltedEarly) append(" (stopped safely)")
        }

        return MacroExecutionLogEntry(
            macroId = macro.id,
            macroName = macro.name,
            macroVersion = macro.version,
            timestampMs = nowMs,
            succeededCount = succeeded,
            skippedCount = skipped,
            failedCount = failed,
            recovered = failed > 0,
            summary = summary,
            stepRecords = records
        )
    }

    /**
     * Records the current macro state into version history before applying an update.
     */
    fun updateMacroWithHistory(
        existing: WorkflowMacro,
        newName: String,
        newSteps: List<MacroStep>,
        newDescription: String = existing.description,
        nowMs: Long = System.currentTimeMillis()
    ): WorkflowMacro {
        val snapshot = MacroVersionSnapshot(
            version = existing.version,
            savedAtMs = existing.updatedAtMs,
            name = existing.name,
            steps = existing.steps
        )
        val nextHistory = (listOf(snapshot) + existing.history).take(MAX_HISTORY_SNAPSHOTS)
        return existing.copy(
            name = newName.trim().ifBlank { existing.name },
            description = newDescription.trim(),
            steps = newSteps,
            version = existing.version + 1,
            history = nextHistory,
            updatedAtMs = nowMs
        )
    }

    fun restoreMacroVersion(
        macro: WorkflowMacro,
        targetVersion: Int,
        nowMs: Long = System.currentTimeMillis()
    ): WorkflowMacro {
        val snapshot = macro.history.firstOrNull { it.version == targetVersion } ?: return macro
        return updateMacroWithHistory(
            existing = macro,
            newName = snapshot.name,
            newSteps = snapshot.steps,
            nowMs = nowMs
        )
    }

    fun appendLogEntry(
        log: List<MacroExecutionLogEntry>,
        entry: MacroExecutionLogEntry
    ): List<MacroExecutionLogEntry> = (listOf(entry) + log).take(MAX_LOG_ENTRIES)

    fun encodeMacrosJson(macros: List<WorkflowMacro>): String {
        val root = JSONArray()
        macros.forEach { macro ->
            root.put(
                JSONObject().apply {
                    put("id", macro.id)
                    put("name", macro.name)
                    put("description", macro.description)
                    put("version", macro.version)
                    put("updatedAtMs", macro.updatedAtMs)
                    put("steps", encodeSteps(macro.steps))
                    val histArr = JSONArray()
                    macro.history.forEach { snap ->
                        histArr.put(
                            JSONObject().apply {
                                put("version", snap.version)
                                put("savedAtMs", snap.savedAtMs)
                                put("name", snap.name)
                                put("steps", encodeSteps(snap.steps))
                            }
                        )
                    }
                    put("history", histArr)
                }
            )
        }
        return root.toString()
    }

    fun decodeMacrosJson(raw: String): List<WorkflowMacro> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                    val name = obj.optString("name", "").ifBlank { continue }
                    val description = obj.optString("description", "")
                    val version = obj.optInt("version", 1).coerceAtLeast(1)
                    val updatedAtMs = obj.optLong("updatedAtMs", 0L)
                    val steps = decodeSteps(obj.optJSONArray("steps"))
                    val histArr = obj.optJSONArray("history") ?: JSONArray()
                    val history = buildList {
                        for (j in 0 until histArr.length()) {
                            val snapObj = histArr.optJSONObject(j) ?: continue
                            add(
                                MacroVersionSnapshot(
                                    version = snapObj.optInt("version", 1).coerceAtLeast(1),
                                    savedAtMs = snapObj.optLong("savedAtMs", 0L),
                                    name = snapObj.optString("name", name),
                                    steps = decodeSteps(snapObj.optJSONArray("steps"))
                                )
                            )
                        }
                    }
                    add(
                        WorkflowMacro(
                            id = id,
                            name = name,
                            description = description,
                            steps = steps,
                            version = version,
                            history = history,
                            updatedAtMs = updatedAtMs
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeLogJson(entries: List<MacroExecutionLogEntry>): String {
        val arr = JSONArray()
        entries.take(MAX_LOG_ENTRIES).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("macroId", entry.macroId)
                    put("macroName", entry.macroName)
                    put("macroVersion", entry.macroVersion)
                    put("timestampMs", entry.timestampMs)
                    put("succeededCount", entry.succeededCount)
                    put("skippedCount", entry.skippedCount)
                    put("failedCount", entry.failedCount)
                    put("recovered", entry.recovered)
                    put("summary", entry.summary)
                }
            )
        }
        return arr.toString()
    }

    fun decodeLogJson(raw: String): List<MacroExecutionLogEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        MacroExecutionLogEntry(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            macroId = obj.optString("macroId", ""),
                            macroName = obj.optString("macroName", "Macro"),
                            macroVersion = obj.optInt("macroVersion", 1),
                            timestampMs = obj.optLong("timestampMs", 0L),
                            succeededCount = obj.optInt("succeededCount", 0),
                            skippedCount = obj.optInt("skippedCount", 0),
                            failedCount = obj.optInt("failedCount", 0),
                            recovered = obj.optBoolean("recovered", false),
                            summary = obj.optString("summary", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSteps(steps: List<MacroStep>): JSONArray {
        val arr = JSONArray()
        steps.forEach { step ->
            arr.put(
                JSONObject().apply {
                    put("id", step.id)
                    put("action", step.action.name)
                    put("condition", step.condition.name)
                }
            )
        }
        return arr
    }

    private fun decodeSteps(arr: JSONArray?): List<MacroStep> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val action = runCatching { MacroActionType.valueOf(obj.optString("action", "")) }.getOrNull() ?: continue
                val condition = runCatching { MacroCondition.valueOf(obj.optString("condition", "")) }
                    .getOrDefault(MacroCondition.ALWAYS)
                val id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                add(MacroStep(id = id, action = action, condition = condition))
            }
        }
    }
}
