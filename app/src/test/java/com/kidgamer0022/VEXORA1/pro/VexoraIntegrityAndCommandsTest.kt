package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.engine.ClipSortMode
import com.kidgamer0022.VEXORA1.pro.engine.CommandCategory
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.MemoryPressure
import com.kidgamer0022.VEXORA1.pro.engine.ProjectIntegrityEngine
import com.kidgamer0022.VEXORA1.pro.model.AnimatableProperty
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Keyframe
import com.kidgamer0022.VEXORA1.pro.model.KeyframeTrack
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraIntegrityAndCommandsTest {

    @Test
    fun memoryEstimateScalesPressureWithResolutionAndLayers() {
        val lightProject = Project(
            id = "p_light",
            title = "Light Edit",
            resolution = ExportResolution.HD_720P,
            frameRate = FrameRate.FPS_30,
            durationMs = 5_000L,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Main",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(ClipItem(id = "c1", title = "Intro", startTimeMs = 0L, durationMs = 5_000L))
                )
            )
        )
        val heavyProject = Project(
            id = "p_heavy",
            title = "Heavy 8K Edit",
            resolution = ExportResolution.UHD_8K,
            frameRate = FrameRate.FPS_120,
            durationMs = 20_000L,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Main",
                    type = TrackType.MAIN_VIDEO,
                    clips = List(4) { i ->
                        ClipItem(
                            id = "c$i",
                            title = "Shot $i",
                            startTimeMs = i * 5_000L,
                            durationMs = 5_000L,
                            effects = List(6) { j -> VideoEffect(id = "fx_${i}_$j", type = EffectType.GLOW) }
                        )
                    }
                )
            )
        )

        val lightEst = ProjectIntegrityEngine.estimateMemoryAndCache(lightProject, availableRamMb = 4096)
        val heavyEst = ProjectIntegrityEngine.estimateMemoryAndCache(heavyProject, availableRamMb = 2048)

        assertEquals(MemoryPressure.LOW, lightEst.pressure)
        assertEquals(MemoryPressure.CRITICAL, heavyEst.pressure)
        assertTrue(heavyEst.totalEstimatedMb > lightEst.totalEstimatedMb)
        assertTrue(heavyEst.effectTextureCacheMb > lightEst.effectTextureCacheMb)
    }

    @Test
    fun integrityAuditDetectsDuplicatesOverlapsAndInvalidFields() {
        val broken = Project(
            id = "p_broken",
            title = "Broken",
            durationMs = 10_000L,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Video 1",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(
                        ClipItem(
                            id = "dup",
                            title = "Clip A",
                            type = ClipType.VIDEO_SAMPLE,
                            startTimeMs = 0L,
                            durationMs = 4_000L,
                            speed = 0f,
                            volume = 6f,
                            keyframeTracks = mapOf(
                                AnimatableProperty.OPACITY to KeyframeTrack(
                                    property = AnimatableProperty.OPACITY,
                                    keyframes = listOf(Keyframe(timeMs = 5_500L, value = 0.5f))
                                )
                            )
                        ),
                        ClipItem(
                            id = "dup",
                            title = "Clip B",
                            type = ClipType.VIDEO_SAMPLE,
                            startTimeMs = 2_000L,
                            durationMs = 3_000L
                        ),
                        ClipItem(
                            id = "bad_dur",
                            title = "Empty",
                            type = ClipType.TEXT,
                            startTimeMs = -200L,
                            durationMs = 0L
                        )
                    )
                )
            )
        )

        val overlaps = ProjectIntegrityEngine.detectTimelineOverlaps(broken)
        assertEquals(1, overlaps.size)
        assertEquals(2_000L, overlaps.first().overlapMs)

        val codes = ProjectIntegrityEngine.auditProjectIntegrity(broken).map { it.code }.toSet()
        assertTrue(codes.contains("CLIP_DUPLICATE_ID"))
        assertTrue(codes.contains("CLIP_NEGATIVE_START"))
        assertTrue(codes.contains("CLIP_INVALID_DURATION"))
        assertTrue(codes.contains("CLIP_INVALID_SPEED"))
        assertTrue(codes.contains("CLIP_INVALID_VOLUME"))
        assertTrue(codes.contains("CLIP_MISSING_MEDIA_REF"))
        assertTrue(codes.contains("KEYFRAME_OUT_OF_BOUNDS"))
        assertTrue(codes.contains("TIMELINE_OVERLAP"))
    }

    @Test
    fun smartSortOrdersClipsAcrossAllModes() {
        val clips = listOf(
            ClipItem(
                id = "c1",
                title = "Zulu",
                type = ClipType.TEXT,
                startTimeMs = 3_000L,
                durationMs = 1_000L,
                effects = listOf(VideoEffect(id = "e1", type = EffectType.GLOW))
            ),
            ClipItem(
                id = "c2",
                title = "Alpha",
                type = ClipType.AUDIO,
                startTimeMs = 1_000L,
                durationMs = 5_000L
            ),
            ClipItem(
                id = "c3",
                title = "Bravo",
                type = ClipType.VIDEO_SAMPLE,
                startTimeMs = 2_000L,
                durationMs = 3_000L,
                effects = listOf(
                    VideoEffect(id = "e2", type = EffectType.GLOW),
                    VideoEffect(id = "e3", type = EffectType.GLOW)
                )
            )
        )

        assertEquals(listOf("c2", "c3", "c1"), ProjectIntegrityEngine.smartSortClips(clips, ClipSortMode.START_TIME).map { it.id })
        assertEquals(listOf("c2", "c3", "c1"), ProjectIntegrityEngine.smartSortClips(clips, ClipSortMode.DURATION_DESC).map { it.id })
        assertEquals(listOf("c2", "c3", "c1"), ProjectIntegrityEngine.smartSortClips(clips, ClipSortMode.TITLE_ASC).map { it.id })
        assertEquals(listOf("c3", "c1", "c2"), ProjectIntegrityEngine.smartSortClips(clips, ClipSortMode.EFFECT_COUNT_DESC).map { it.id })
        assertEquals(listOf("c2", "c1", "c3"), ProjectIntegrityEngine.smartSortClips(clips, ClipSortMode.TYPE).map { it.id })
    }

    @Test
    fun backupExportRoundTripAndCrcTamperDetection() {
        val project = Project(
            id = "proj_backup_1",
            title = "Studio Cut",
            durationMs = 8_000L,
            tracks = listOf(
                Track(
                    id = "trk_1",
                    name = "Main Video",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(
                        ClipItem(id = "clip_1", title = "Opener", startTimeMs = 0L, durationMs = 4_000L),
                        ClipItem(id = "clip_2", title = "Closer", startTimeMs = 4_000L, durationMs = 4_000L)
                    )
                )
            )
        )

        val json = ProjectIntegrityEngine.exportVerifiedBackupJson(project, timestampMs = 1_700_000_000_000L)
        val validReport = ProjectIntegrityEngine.validateAndParseBackupJson(json)
        assertTrue(validReport.isValid)
        assertEquals("proj_backup_1", validReport.projectId)
        assertEquals("Studio Cut", validReport.projectTitle)
        assertEquals(2, validReport.clipCount)
        assertEquals(1, validReport.trackCount)
        assertEquals(validReport.expectedCrc32Hex, validReport.actualCrc32Hex)
        assertNotNull(validReport.project)

        val tampered = json.replace("Studio Cut", "Hacked Cut")
        val tamperedReport = ProjectIntegrityEngine.validateAndParseBackupJson(tampered)
        assertFalse(tamperedReport.isValid)
        assertNotEquals(tamperedReport.expectedCrc32Hex, tamperedReport.actualCrc32Hex)
        assertTrue(tamperedReport.issues.any { it.contains("Checksum mismatch", ignoreCase = true) })

        val badJson = ProjectIntegrityEngine.validateAndParseBackupJson("{not valid json")
        assertFalse(badJson.isValid)
        assertTrue(badJson.issues.isNotEmpty())
    }

    @Test
    fun deterministicSeededRandomizationIsRepeatable() {
        val fx = VideoEffect(id = "fx_seed_test", type = EffectType.GLOW)
        val firstRun = ProjectIntegrityEngine.randomizeEffectDeterministic(fx, seed = 2026L)
        val secondRun = ProjectIntegrityEngine.randomizeEffectDeterministic(fx, seed = 2026L)
        val differentSeed = ProjectIntegrityEngine.randomizeEffectDeterministic(fx, seed = 2027L)

        assertEquals(firstRun.intensity, secondRun.intensity, 1e-6f)
        assertEquals(firstRun.speed, secondRun.speed, 1e-6f)
        assertEquals(firstRun.paramA, secondRun.paramA, 1e-6f)
        assertEquals(firstRun.paramB, secondRun.paramB, 1e-6f)

        val differs = firstRun.intensity != differentSeed.intensity ||
            firstRun.speed != differentSeed.speed ||
            firstRun.paramA != differentSeed.paramA ||
            firstRun.paramB != differentSeed.paramB
        assertTrue(differs)
    }

    @Test
    fun commandPaletteSearchFiltersAndBoostsRecents() {
        val available = setOf(
            CommandPaletteEngine.ACTION_VIDEO_SETTINGS,
            CommandPaletteEngine.ACTION_THEME_PICKER,
            CommandPaletteEngine.ACTION_TOGGLE_PROXIES,
            CommandPaletteEngine.ACTION_UNDO
        )

        val proxyMatches = CommandPaletteEngine.searchCommands(
            query = "proxy",
            availableActionIds = available
        )
        assertTrue(proxyMatches.isNotEmpty())
        assertEquals(CommandPaletteEngine.ACTION_TOGGLE_PROXIES, proxyMatches.first().id)

        val shortcutsOnly = CommandPaletteEngine.searchCommands(
            query = "",
            category = CommandCategory.SHORTCUTS,
            availableActionIds = available
        )
        assertTrue(shortcutsOnly.all { !it.isExecutableAction && it.category == CommandCategory.SHORTCUTS })

        val recents = CommandPaletteEngine.recordRecent(listOf(CommandPaletteEngine.ACTION_UNDO), CommandPaletteEngine.ACTION_THEME_PICKER)
        assertEquals(CommandPaletteEngine.ACTION_THEME_PICKER, recents.first())

        val boosted = CommandPaletteEngine.searchCommands(
            query = "",
            recentIds = recents,
            availableActionIds = available
        )
        assertEquals(CommandPaletteEngine.ACTION_THEME_PICKER, boosted.first().id)
    }
}
