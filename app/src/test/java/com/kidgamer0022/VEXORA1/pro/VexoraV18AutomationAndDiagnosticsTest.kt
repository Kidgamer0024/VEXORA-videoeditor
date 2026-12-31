package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.CommandPreferencesStore
import com.kidgamer0022.VEXORA1.pro.engine.CommandSuggestionContext
import com.kidgamer0022.VEXORA1.pro.engine.DiagnosticBundleEngine
import com.kidgamer0022.VEXORA1.pro.engine.DiagnosticEnvironment
import com.kidgamer0022.VEXORA1.pro.engine.DryRunStepStatus
import com.kidgamer0022.VEXORA1.pro.engine.MacroActionType
import com.kidgamer0022.VEXORA1.pro.engine.MacroCondition
import com.kidgamer0022.VEXORA1.pro.engine.MacroExecutionContext
import com.kidgamer0022.VEXORA1.pro.engine.MacroStep
import com.kidgamer0022.VEXORA1.pro.engine.MemoryPressure
import com.kidgamer0022.VEXORA1.pro.engine.WorkflowMacro
import com.kidgamer0022.VEXORA1.pro.engine.WorkflowMacroEngine
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraV18AutomationAndDiagnosticsTest {

    @Test
    fun appVersionMatchesV18304Release() {
        assertEquals("1.8304", BuildConfig.VERSION_NAME)
        assertEquals(13, BuildConfig.VERSION_CODE)
    }

    @Test
    fun commandAliasesBoostSearchAndRoundTripJson() {
        val base = emptyMap<String, List<String>>()
        val withAlias = CommandPaletteEngine.addAlias(
            base,
            CommandPaletteEngine.ACTION_FIT_VIDEO_END,
            "trimtail"
        )
        val encoded = CommandPreferencesStore.encodeAliasesJson(withAlias)
        val decoded = CommandPreferencesStore.decodeAliasesJson(encoded)
        assertEquals(listOf("trimtail"), decoded[CommandPaletteEngine.ACTION_FIT_VIDEO_END])

        val matches = CommandPaletteEngine.searchCommands(
            query = "trimtail",
            customAliases = decoded
        )
        assertTrue(matches.isNotEmpty())
        assertEquals(CommandPaletteEngine.ACTION_FIT_VIDEO_END, matches.first().id)

        val removed = CommandPaletteEngine.removeAlias(
            decoded,
            CommandPaletteEngine.ACTION_FIT_VIDEO_END,
            "trimtail"
        )
        assertTrue(removed.isEmpty())
    }

    @Test
    fun contextualSuggestionsPrioritizeRelevantActions() {
        val ctx = CommandSuggestionContext(
            hasDurationMismatch = true,
            memoryPressure = MemoryPressure.HIGH,
            useProxiesEnabled = false,
            integrityIssueCount = 2,
            overlapCount = 1,
            canUndo = true,
            clipCount = 4
        )
        val suggestions = CommandPaletteEngine.suggestContextualCommands(ctx, limit = 3)
        val ids = suggestions.map { it.action.id }
        assertEquals(
            listOf(
                CommandPaletteEngine.ACTION_FIT_VIDEO_END,
                CommandPaletteEngine.ACTION_TOGGLE_PROXIES,
                CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS
            ),
            ids
        )
    }

    @Test
    fun macroValidationDetectsEmptyConflictsAndMidChainReset() {
        val emptyMacro = WorkflowMacro(id = "m0", name = " ", steps = emptyList())
        val emptyCodes = WorkflowMacroEngine.validateMacro(emptyMacro).map { it.code }.toSet()
        assertTrue(emptyCodes.contains("MACRO_EMPTY_NAME"))
        assertTrue(emptyCodes.contains("MACRO_NO_STEPS"))

        val conflictingMacro = WorkflowMacro(
            id = "m1",
            name = "Conflict Test",
            steps = listOf(
                MacroStep(id = "s1", action = MacroActionType.ENABLE_PROXIES),
                MacroStep(id = "s2", action = MacroActionType.DISABLE_PROXIES),
                MacroStep(id = "s3", action = MacroActionType.RESET_STUDIO_DEFAULTS),
                MacroStep(id = "s4", action = MacroActionType.ENABLE_MAGNETIC_SNAP)
            )
        )
        val conflictCodes = WorkflowMacroEngine.validateMacro(conflictingMacro).map { it.code }.toSet()
        assertTrue(conflictCodes.contains("MACRO_CONFLICT_PROXIES"))
        assertTrue(conflictCodes.contains("MACRO_RESET_MID_CHAIN"))
    }

    @Test
    fun macroDryRunEvaluatesConditionalBranches() {
        val macro = WorkflowMacro(
            id = "m_cond",
            name = "Conditional Prep",
            steps = listOf(
                MacroStep(id = "c1", action = MacroActionType.FIT_VIDEO_END, condition = MacroCondition.IF_DURATION_MISMATCH),
                MacroStep(id = "c2", action = MacroActionType.ENABLE_PROXIES, condition = MacroCondition.IF_HIGH_MEMORY_PRESSURE),
                MacroStep(id = "c3", action = MacroActionType.ENABLE_MAGNETIC_SNAP, condition = MacroCondition.ALWAYS)
            )
        )
        val ctx = MacroExecutionContext(
            hasDurationMismatch = true,
            memoryPressure = MemoryPressure.LOW,
            integrityIssueCount = 0,
            overlapCount = 0,
            clipCount = 2
        )
        val report = WorkflowMacroEngine.dryRun(macro, ctx)
        assertFalse(report.hasBlockingErrors)
        assertEquals(2, report.plannedRunCount)
        assertEquals(1, report.skippedCount)
        assertEquals(DryRunStepStatus.WILL_RUN, report.steps[0].status)
        assertEquals(DryRunStepStatus.SKIPPED_CONDITION, report.steps[1].status)
        assertEquals(DryRunStepStatus.WILL_RUN, report.steps[2].status)
    }

    @Test
    fun macroExecutionRecoversSafelyAndHistoryRestoresPriorVersion() {
        val v1 = WorkflowMacro(
            id = "m_hist",
            name = "Cleanup",
            steps = listOf(MacroStep(id = "h1", action = MacroActionType.FIT_VIDEO_END)),
            version = 1,
            updatedAtMs = 1_000L
        )
        val v2 = WorkflowMacroEngine.updateMacroWithHistory(
            existing = v1,
            newName = "Cleanup Pro",
            newSteps = listOf(
                MacroStep(id = "h1", action = MacroActionType.FIT_VIDEO_END),
                MacroStep(id = "h2", action = MacroActionType.ENABLE_PROXIES),
                MacroStep(id = "h3", action = MacroActionType.ENABLE_MAGNETIC_SNAP)
            ),
            nowMs = 2_000L
        )
        assertEquals(2, v2.version)
        assertEquals(1, v2.history.size)

        val restored = WorkflowMacroEngine.restoreMacroVersion(v2, targetVersion = 1, nowMs = 3_000L)
        assertEquals(3, restored.version)
        assertEquals("Cleanup", restored.name)
        assertEquals(1, restored.steps.size)

        val executed = mutableListOf<MacroActionType>()
        val ctx = MacroExecutionContext(
            hasDurationMismatch = true,
            memoryPressure = MemoryPressure.HIGH,
            integrityIssueCount = 0,
            overlapCount = 0,
            clipCount = 3
        )
        val logEntry = WorkflowMacroEngine.executeMacro(
            macro = v2,
            context = ctx,
            handlers = mapOf(
                MacroActionType.FIT_VIDEO_END to { executed.add(MacroActionType.FIT_VIDEO_END) },
                MacroActionType.ENABLE_PROXIES to { error("boom") },
                MacroActionType.ENABLE_MAGNETIC_SNAP to { executed.add(MacroActionType.ENABLE_MAGNETIC_SNAP) }
            ),
            stopOnError = true,
            nowMs = 4_000L
        )
        assertEquals(listOf(MacroActionType.FIT_VIDEO_END), executed)
        assertEquals(1, logEntry.succeededCount)
        assertEquals(1, logEntry.failedCount)
        assertTrue(logEntry.recovered)
        assertTrue(logEntry.summary.contains("stopped safely"))

        val roundTrippedMacros = WorkflowMacroEngine.decodeMacrosJson(WorkflowMacroEngine.encodeMacrosJson(listOf(restored)))
        assertEquals(1, roundTrippedMacros.size)
        assertEquals(restored.name, roundTrippedMacros.first().name)
        assertEquals(restored.history.size, roundTrippedMacros.first().history.size)

        val roundTrippedLog = WorkflowMacroEngine.decodeLogJson(WorkflowMacroEngine.encodeLogJson(listOf(logEntry)))
        assertEquals(1, roundTrippedLog.size)
        assertEquals(logEntry.summary, roundTrippedLog.first().summary)
    }

    @Test
    fun diagnosticBundleGeneratesReadableReportAndDetectsTampering() {
        val project = Project(
            id = "proj_diag",
            title = "Trailer Cut",
            resolution = ExportResolution.FHD_1080P,
            frameRate = FrameRate.FPS_60,
            durationMs = 15_000L,
            isDurationCustom = true,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Main",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(ClipItem(id = "c1", title = "Shot 1", startTimeMs = 0L, durationMs = 12_000L))
                )
            )
        )
        val env = DiagnosticEnvironment(
            appVersionName = "1.8",
            appVersionCode = 6,
            androidSdkInt = 36,
            deviceLabel = "Pixel Test",
            availableRamMb = 4096,
            cpuCores = 8,
            previewScale = "HALF",
            useProxies = true,
            hardwareAccel = true,
            magneticSnap = true
        )
        val bundle = DiagnosticBundleEngine.buildBundle(project, env, timestampMs = 1_700_000_000_000L)
        val report = bundle.formatReadableReport()
        assertTrue(report.contains("v1.8"))
        assertTrue(report.contains("Trailer Cut"))
        assertTrue(report.contains("1920x1080"))

        val json = bundle.toVerifiedJson()
        assertTrue(DiagnosticBundleEngine.verifyBundleJson(json))
        assertFalse(DiagnosticBundleEngine.verifyBundleJson(json.replace("Trailer Cut", "Tampered Cut")))
    }
}
