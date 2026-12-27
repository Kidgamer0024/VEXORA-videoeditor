package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.engine.AudioAnalysisEngine
import com.kidgamer0022.VEXORA1.pro.engine.ColorScienceEngine
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionContext
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionCurveEngine
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionResult
import com.kidgamer0022.VEXORA1.pro.engine.InputColorSpace
import com.kidgamer0022.VEXORA1.pro.engine.ProjectGraphEngine
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.ColorGradingSettings
import com.kidgamer0022.VEXORA1.pro.model.ExportCodec
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.LutPreset
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VexoraV17EnginesTest {

    @Test
    fun expressionEngineEvaluatesArithmeticFunctionsAndPresets() {
        val ctx = ExpressionContext(tSeconds = 0.25, u = 0.5, durationSeconds = 2.0, fps = 30.0, baseValue = 10.0)
        val res = ExpressionCurveEngine.evaluate("2 + 3 * 4 - clamp(val, 0, 5)", ctx)
        assertTrue(res is ExpressionResult.Ok)
        assertEquals(9.0, (res as ExpressionResult.Ok).value, 1e-6)

        val sine = ExpressionCurveEngine.evaluate("sin(pi * 0.5)", ctx)
        assertEquals(1.0, (sine as ExpressionResult.Ok).value, 1e-6)

        val spring0 = ExpressionCurveEngine.evaluate("spring(0, 14, 0.65)", ctx)
        val spring1 = ExpressionCurveEngine.evaluate("spring(1, 14, 0.65)", ctx)
        assertEquals(0.0, (spring0 as ExpressionResult.Ok).value, 1e-3)
        assertTrue((spring1 as ExpressionResult.Ok).value > 0.9)

        val wiggleA = ExpressionCurveEngine.evaluate("wiggle(2.0, 0.5, 1.25)", ctx)
        val wiggleB = ExpressionCurveEngine.evaluate("wiggle(2.0, 0.5, 1.25)", ctx)
        assertEquals((wiggleA as ExpressionResult.Ok).value, (wiggleB as ExpressionResult.Ok).value, 1e-9)

        // All built-in presets must validate cleanly
        ExpressionCurveEngine.presets.forEach { preset ->
            assertNull("Preset ${preset.id} failed validation", ExpressionCurveEngine.validate(preset.expression))
        }

        val samples = ExpressionCurveEngine.sampleNormalizedCurve("smoothstep(0, 1, u)", samples = 16)
        assertEquals(16, samples.size)
        assertEquals(0.0, samples.first(), 1e-6)
        assertEquals(1.0, samples.last(), 1e-6)
    }

    @Test
    fun expressionEngineRejectsInvalidSyntaxAndDivisionByZero() {
        val divZero = ExpressionCurveEngine.evaluate("10 / (2 - 2)", ExpressionContext())
        assertTrue(divZero is ExpressionResult.Err)

        val badVar = ExpressionCurveEngine.evaluate("unknownVar + 1", ExpressionContext())
        assertTrue(badVar is ExpressionResult.Err)

        val badParen = ExpressionCurveEngine.evaluate("sin(1.0", ExpressionContext())
        assertTrue(badParen is ExpressionResult.Err)

        val empty = ExpressionCurveEngine.evaluate("   ", ExpressionContext())
        assertTrue(empty is ExpressionResult.Err)
    }

    @Test
    fun colorScienceLogCurvesCubeGenerationAndValidation() {
        InputColorSpace.entries.forEach { space ->
            val low = ColorScienceEngine.toLinear(0.1f, space)
            val mid = ColorScienceEngine.toLinear(0.5f, space)
            val high = ColorScienceEngine.toLinear(0.9f, space)
            assertTrue("Expected monotonic curve for $space", low <= mid && mid <= high)
        }

        val slogGrade = ColorScienceEngine.applyLogNormalization(ColorGradingSettings(), InputColorSpace.SLOG3)
        assertTrue(slogGrade.contrast > 1.2f)
        assertTrue(slogGrade.saturation > 1.1f)

        val delta = ColorScienceEngine.computeMatchDelta(
            current = ColorGradingSettings(exposure = -0.5f, contrast = 1.0f),
            reference = ColorGradingSettings(exposure = 0.5f, contrast = 1.2f, temperature = 15f)
        )
        assertEquals(1.0f, delta.exposureDeltaEv, 1e-4f)
        assertEquals(0.2f, delta.contrastDelta, 1e-4f)
        assertEquals(15f, delta.temperatureDelta, 1e-4f)

        val grade = ColorGradingSettings(lutPreset = LutPreset.TEAL_AND_ORANGE, exposure = 0.25f)
        val cube = ColorScienceEngine.generateCubeLut("VEXORA Test", grade, gridSize = 5)
        val report = ColorScienceEngine.validateCubeLut(cube)
        assertTrue(report.isValid)
        assertEquals(5, report.gridSize)
        assertEquals(125, report.actualEntries)

        val brokenCube = "TITLE \"Broken\"\nLUT_3D_SIZE 4\n0.0 0.0 0.0\n"
        val badReport = ColorScienceEngine.validateCubeLut(brokenCube)
        assertFalse(badReport.isValid)
        assertTrue(badReport.issues.isNotEmpty())

        assertTrue(ColorScienceEngine.estimateDynamicRangeStops(grade) > 0.5f)
    }

    @Test
    fun audioAnalysisLoudnessSpectralBalanceAndBeatGrid() {
        val empty = AudioAnalysisEngine.analyzeLoudness(emptyList())
        assertFalse(empty.clippingRisk)
        assertTrue(empty.rmsDbfs <= -60f)

        val hot = AudioAnalysisEngine.analyzeLoudness(listOf(0.5f, 0.99f, 0.4f, 0.8f))
        assertTrue(hot.clippingRisk)
        assertTrue(hot.peakDbfs > hot.rmsDbfs)
        assertTrue(hot.crestFactorDb >= 0f)

        val bassy = AudioAnalysisEngine.estimateSpectralBalance(lowDb = 8f, midDb = 0f, highDb = -2f)
        assertEquals("Bass-Heavy", bassy.balanceLabel)
        assertEquals(1f, bassy.lowEnergyRatio + bassy.midEnergyRatio + bassy.highEnergyRatio, 1e-4f)

        val beats = AudioAnalysisEngine.generateBeatGridMs(durationMs = 2000L, bpm = 120f, offsetMs = 0L, subdivisions = 1)
        assertEquals(listOf(0L, 500L, 1000L, 1500L, 2000L), beats)

        val onsets = AudioAnalysisEngine.detectEnergyOnsetsMs(
            samples = listOf(0.05f, 0.05f, 0.8f, 0.1f, 0.1f, 0.85f, 0.1f),
            durationMs = 1200L,
            sensitivity = 0.5f
        )
        assertNotNull(onsets)
        assertTrue(onsets.size >= 2)
    }

    @Test
    fun projectGraphDependencyDiffAdaptivePreviewAndCodecAdvice() {
        val fx = VideoEffect(id = "fx1", type = EffectType.GLOW, isEnabled = true)
        val c1 = ClipItem(id = "c1", trackId = "t1", title = "Intro", type = ClipType.VIDEO_SAMPLE, startTimeMs = 0L, durationMs = 2000L, mediaUri = "content://shared/a.mp4", effects = listOf(fx, fx.copy(id = "fx2")))
        val c2 = ClipItem(id = "c2", trackId = "t1", title = "Repeat", type = ClipType.VIDEO_SAMPLE, startTimeMs = 2000L, durationMs = 2000L, mediaUri = "content://shared/a.mp4")
        val base = Project(
            id = "p1",
            title = "V1",
            durationMs = 4000L,
            tracks = listOf(
                Track(id = "t1", name = "Main", type = TrackType.MAIN_VIDEO, clips = listOf(c1, c2)),
                Track(id = "t2", name = "Empty", type = TrackType.OVERLAY, clips = emptyList())
            )
        )

        val deps = ProjectGraphEngine.buildDependencyGraph(base)
        assertEquals(1, deps.totalUniqueAssets)
        assertEquals(1, deps.sharedAssetCount)
        assertEquals(1, deps.emptyTrackCount)
        assertEquals("Intro", deps.hotspotClipTitle)
        assertEquals(2, deps.hotspotEffectCount)

        val c3 = ClipItem(id = "c3", trackId = "t1", title = "Outro", type = ClipType.TEXT, startTimeMs = 4000L, durationMs = 1000L)
        val updated = base.copy(
            resolution = ExportResolution.UHD_4K,
            durationMs = 5000L,
            tracks = listOf(
                base.tracks[0].copy(clips = listOf(c1.copy(title = "Intro Cut"), c3)),
                base.tracks[1]
            )
        )
        val diff = ProjectGraphEngine.diffProjects(base, updated)
        assertEquals(1, diff.addedClips)
        assertEquals(1, diff.removedClips)
        assertEquals(1, diff.modifiedClips)
        assertTrue(diff.formatChanged)
        assertEquals(1000L, diff.durationDeltaMs)

        val safeProfile = ProjectGraphEngine.recommendAdaptivePreview(
            resolution = ExportResolution.UHD_8K,
            frameRate = FrameRate.FPS_60,
            activeEffectCount = 10,
            availableRamMb = 1800L,
            isLowMemory = true
        )
        assertEquals(ExportResolution.HD_720P, safeProfile.recommendedResolution)

        val hevc = ProjectGraphEngine.adviseCodecEfficiency(ExportCodec.H265, 25f, ExportResolution.UHD_4K)
        assertTrue(hevc.estimatedReductionPct > 0)
    }
}
