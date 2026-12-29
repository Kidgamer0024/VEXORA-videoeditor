package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.data.ProjectRepository
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.DeliveryQaAndSubtitleEngine
import com.kidgamer0022.VEXORA1.pro.engine.FeatureCatalogRegistry
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetCategory
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetRecord
import com.kidgamer0022.VEXORA1.pro.engine.ProjectMetadataRecord
import com.kidgamer0022.VEXORA1.pro.engine.QaCheckStatus
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkerItem
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinClipOp
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinFilter
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinPreset
import com.kidgamer0022.VEXORA1.pro.engine.TimelineStoryboardAndRetimeEngine
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.TextConfig
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraStoryboardAndDeliveryTest {

    private fun sampleTimeline(): Project {
        val tVideo = Track(
            id = "track_v",
            name = "Main Video",
            type = TrackType.MAIN_VIDEO,
            clips = listOf(
                ClipItem(
                    id = "v1",
                    trackId = "track_v",
                    title = "Hook Shot",
                    type = ClipType.VIDEO_SAMPLE,
                    startTimeMs = 1_000L,
                    durationMs = 2_000L,
                    effects = listOf(VideoEffect(type = EffectType.GLOW, isEnabled = true)),
                    tags = listOf("intro", "broll")
                ),
                ClipItem(
                    id = "v2",
                    trackId = "track_v",
                    title = "Main Reveal",
                    type = ClipType.VIDEO_SAMPLE,
                    startTimeMs = 5_000L,
                    durationMs = 3_000L,
                    isPinned = false,
                    tags = listOf("hero")
                ),
                ClipItem(
                    id = "v3",
                    trackId = "track_v",
                    title = "Locked Outro",
                    type = ClipType.VIDEO_SAMPLE,
                    startTimeMs = 9_000L,
                    durationMs = 1_500L,
                    isLocked = true
                )
            )
        )
        val tText = Track(
            id = "track_t",
            name = "Titles",
            type = TrackType.TEXT_STICKER,
            clips = listOf(
                ClipItem(
                    id = "sub1",
                    trackId = "track_t",
                    title = "Caption 1",
                    type = ClipType.TEXT,
                    startTimeMs = 500L,
                    durationMs = 2_000L,
                    textConfig = TextConfig(text = "Welcome to VEXORA")
                ),
                ClipItem(
                    id = "sub2",
                    trackId = "track_t",
                    title = "Caption 2",
                    type = ClipType.TEXT,
                    startTimeMs = 2_000L, // overlaps sub1 intentionally
                    durationMs = 400L,   // short & fast CPS intentionally
                    textConfig = TextConfig(text = "This caption has way too many words for four hundred milliseconds")
                )
            )
        )
        return Project(
            id = "proj_storyboard_test",
            title = "Launch Spot",
            durationMs = 10_500L,
            tracks = listOf(tVideo, tText)
        )
    }

    @Test
    fun smartBinsFilterRippleCloseGapsAndReorderWork() {
        val proj = sampleTimeline()

        // Filter by HAS_EFFECTS -> only v1
        val fxMatches = TimelineStoryboardAndRetimeEngine.filterStoryboardClips(
            proj,
            SmartBinFilter(preset = SmartBinPreset.HAS_EFFECTS)
        )
        assertEquals(listOf("v1"), fxMatches.map { it.clip.id })

        // Filter by query + preset
        val introMatches = TimelineStoryboardAndRetimeEngine.filterStoryboardClips(
            proj,
            SmartBinFilter(query = "reveal", preset = SmartBinPreset.ENABLED)
        )
        assertEquals(listOf("v2"), introMatches.map { it.clip.id })

        // Close gaps packs v1 -> 0ms, v2 -> 2000ms, v3 -> 5000ms
        val closed = TimelineStoryboardAndRetimeEngine.closeTrackGaps(proj, trackId = "track_v", gapMs = 0L)
        assertEquals(3, closed.affectedCount)
        val packedClips = closed.project.tracks.first { it.id == "track_v" }.clips
        assertEquals(0L, packedClips[0].startTimeMs)
        assertEquals(2_000L, packedClips[1].startTimeMs)
        assertEquals(5_000L, packedClips[2].startTimeMs)

        // Ripple trim v1 (+1000ms -> 3000ms) pushes unlocked v2 and v3 forward by +1000ms
        val trimmed = TimelineStoryboardAndRetimeEngine.rippleTrimClipDuration(closed.project, "v1", 3_000L)
        assertEquals(1, trimmed.affectedCount)
        val afterTrim = trimmed.project.tracks.first { it.id == "track_v" }.clips
        assertEquals(3_000L, afterTrim.first { it.id == "v1" }.durationMs)
        assertEquals(3_000L, afterTrim.first { it.id == "v2" }.startTimeMs)
        assertEquals(6_000L, afterTrim.first { it.id == "v3" }.startTimeMs)

        // Reorder v2 before v1
        val reordered = TimelineStoryboardAndRetimeEngine.reorderClipInTrack(trimmed.project, "v2", -1)
        assertEquals(1, reordered.affectedCount)
        val orderIds = reordered.project.tracks.first { it.id == "track_v" }.clips.sortedBy { it.startTimeMs }.map { it.id }
        assertEquals(listOf("v2", "v1", "v3"), orderIds)
    }

    @Test
    fun batchRetimingAndLockProtectionRespectClipFlags() {
        val proj = sampleTimeline()
        // Batch retime v1 (unlocked, 2000ms @ 1x -> 2.0x = 1000ms) and v3 (locked -> skipped)
        val retimed = TimelineStoryboardAndRetimeEngine.applyBatchRetiming(
            proj,
            clipIds = setOf("v1", "v3"),
            targetSpeed = 2.0f
        )
        assertEquals(1, retimed.affectedCount)
        assertEquals(1_000L, retimed.project.findClip("v1")!!.durationMs)
        assertEquals(2.0f, retimed.project.findClip("v1")!!.speed)
        assertEquals(1_500L, retimed.project.findClip("v3")!!.durationMs)

        // Batch delete skips locked v3, deletes unlocked v2
        val deleted = TimelineStoryboardAndRetimeEngine.applyBatchClipOp(
            retimed.project,
            clipIds = setOf("v2", "v3"),
            op = SmartBinClipOp.DELETE
        )
        assertEquals(1, deleted.affectedCount)
        assertNull(deleted.project.findClip("v2"))
        assertNotNull(deleted.project.findClip("v3"))
    }

    @Test
    fun subtitleSrtVttRoundTripAuditShiftAndPortablePackageWork() {
        val proj = sampleTimeline()
        val cues = DeliveryQaAndSubtitleEngine.extractSubtitleCues(proj)
        assertEquals(2, cues.size)
        assertTrue(cues[0].hasOverlapWarning)
        assertTrue(cues[1].hasSpeedWarning)
        assertTrue(cues[1].hasLineLengthWarning)

        val srt = DeliveryQaAndSubtitleEngine.exportSrt(cues)
        assertTrue(srt.contains("00:00:00,500 --> 00:00:02,500"))
        assertTrue(srt.contains("Welcome to VEXORA"))

        val vtt = DeliveryQaAndSubtitleEngine.exportWebVtt(cues)
        assertTrue(vtt.startsWith("WEBVTT"))
        assertTrue(vtt.contains("00:00:00.500 --> 00:00:02.500"))

        val parsed = DeliveryQaAndSubtitleEngine.parseSrtToCues("\uFEFF$srt")
        assertEquals(2, parsed.size)
        assertEquals(500L, parsed[0].startMs)
        assertEquals("Welcome to VEXORA", parsed[0].text)

        // Shift subtitles forward by 1000ms
        val (shiftedProj, movedCount) = DeliveryQaAndSubtitleEngine.shiftAllSubtitles(proj, 1_000L)
        assertEquals(2, movedCount)
        assertEquals(1_500L, shiftedProj.findClip("sub1")!!.startTimeMs)

        // Delivery QA fails when an asset is missing, passes asset check when linked
        val qaMissing = DeliveryQaAndSubtitleEngine.runDeliveryQa(
            project = shiftedProj,
            scannedAssets = listOf(
                ProjectAssetRecord(
                    uri = "file:///missing.mp4",
                    displayName = "missing.mp4",
                    category = ProjectAssetCategory.VIDEO,
                    clipIds = listOf("v1"),
                    clipNames = listOf("Hook Shot"),
                    isMissing = true
                )
            )
        )
        assertEquals(QaCheckStatus.FAIL, qaMissing.checks.first { it.id == "qa_assets_linked" }.status)
        assertTrue(qaMissing.readinessScore < 100)

        // Portable Package CRC32 verification & tamper detection
        val pkgJson = DeliveryQaAndSubtitleEngine.buildPortablePackageJson(
            project = shiftedProj,
            metadata = ProjectMetadataRecord(author = "Jordan"),
            markers = listOf(ReviewMarkerItem(title = "Intro", timeMs = 0L))
        )
        val validPkg = DeliveryQaAndSubtitleEngine.validatePortablePackageJson(pkgJson)
        assertTrue(validPkg.isValid)
        assertEquals(1, validPkg.markerCount)
        assertEquals(2, validPkg.subtitleCueCount)
        assertNotNull(validPkg.project)

        val tamperedPkg = DeliveryQaAndSubtitleEngine.validatePortablePackageJson(
            pkgJson.replace("Launch Spot", "Hacked Spot")
        )
        assertFalse(tamperedPkg.isValid)
    }

    @Test
    fun repositoryUndoWorksForGapClosingAndSrtImportAndCatalogMapsRealActions() {
        val repo = ProjectRepository(projectDao = null, seedSampleProjects = false)
        val initial = sampleTimeline()
        repo.updateCurrentProject(initial, "Load Sample")

        val closed = repo.closeTrackGaps(trackId = "track_v")
        assertEquals(3, closed.affectedCount)
        assertEquals(0L, repo.currentProject.value.findClip("v1")!!.startTimeMs)

        assertTrue(repo.actionStack.canUndo.value)
        repo.undo()
        assertEquals(1_000L, repo.currentProject.value.findClip("v1")!!.startTimeMs)

        val imported = repo.importSrtSubtitles(
            """
            1
            00:00:04,000 --> 00:00:06,200
            Fresh Imported Line
            """.trimIndent()
        )
        assertEquals(1, imported)
        assertTrue(repo.currentProject.value.tracks.flatMap { it.clips }.any { it.textConfig?.text == "Fresh Imported Line" })

        // Verify every pillar in FeatureCatalogRegistry resolves to real CommandPaletteEngine executable actions
        val executableIds = CommandPaletteEngine.catalog
            .filter { it.isExecutableAction }
            .map { it.id }
            .toSet()

        FeatureCatalogRegistry.pillars.forEach { pillar ->
            assertTrue(
                "Missing primary action ${pillar.primaryActionId} for ${pillar.id}",
                pillar.primaryActionId in executableIds
            )
            pillar.secondaryActionId?.let { sec ->
                assertTrue(
                    "Missing secondary action $sec for ${pillar.id}",
                    sec in executableIds
                )
            }
        }

        val srtSearch = FeatureCatalogRegistry.searchPillars("subtitle")
        assertTrue(srtSearch.any { it.id == "pillar_subtitles_delivery_qa" })
    }
}
