package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectMetadataRecord
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchEngine
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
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
class VexoraBranchesProfilesTest {

    private fun baseProject(): Project = Project(
        id = "proj_branch_test",
        title = "Main Edit",
        resolution = ExportResolution.FHD_1080P,
        frameRate = FrameRate.FPS_60,
        durationMs = 10_000L,
        tracks = listOf(
            Track(
                id = "t1",
                name = "Video 1",
                type = TrackType.MAIN_VIDEO,
                clips = listOf(ClipItem(id = "c1", title = "Intro", startTimeMs = 0L, durationMs = 10_000L))
            )
        )
    )

    @Test
    fun branchCreateDiffMergeAndLockProtectionWork() {
        val v1 = baseProject()
        val extraTrack = Track(
            id = "t_broll",
            name = "B-Roll",
            type = TrackType.OVERLAY,
            clips = listOf(ClipItem(id = "c2", title = "Cutaway", startTimeMs = 10_000L, durationMs = 4_000L))
        )
        val branchSource = v1.copy(
            tracks = v1.tracks + extraTrack,
            durationMs = 14_000L,
            isDurationCustom = true,
            resolution = ExportResolution.UHD_4K
        )

        val (branches, created) = ProjectProfileAndBranchEngine.createBranch(emptyList(), branchSource, "Alt 4K Cut")
        assertEquals(1, branches.size)

        val diff = ProjectProfileAndBranchEngine.computeDiff(v1, created)
        assertNotNull(diff)
        assertEquals(1, diff!!.trackDelta)
        assertEquals(1, diff.clipDelta)
        assertEquals(4_000L, diff.durationDeltaMs)
        assertTrue(diff.specChanged)

        // Merge missing track back non-destructively
        val merged = ProjectProfileAndBranchEngine.mergeMissingFromBranch(v1, created)
        assertNotNull(merged)
        assertEquals(1, merged!!.second)
        assertEquals(2, merged.first.tracks.size)

        // Lock protects branch from delete & rename
        val locked = ProjectProfileAndBranchEngine.toggleBranchLock(branches, created.id)
        val (_, deletedWhileLocked) = ProjectProfileAndBranchEngine.deleteBranch(locked, created.id)
        assertFalse(deletedWhileLocked)

        val roundTripped = ProjectProfileAndBranchEngine.decodeBranchesJson(
            ProjectProfileAndBranchEngine.encodeBranchesJson(locked)
        )
        assertEquals(1, roundTripped.size)
        assertEquals("Alt 4K Cut", roundTripped.first().name)
    }

    @Test
    fun recoveryCheckpointDetectsCorruptionAndRestoresCleanly() {
        val proj = baseProject()
        val cp = ProjectProfileAndBranchEngine.buildRecoveryCheckpoint(proj, reason = "Auto")
        val json = ProjectProfileAndBranchEngine.encodeCheckpointJson(cp)
        val decoded = ProjectProfileAndBranchEngine.decodeCheckpointJson(json)
        assertNotNull(decoded)

        val restored = ProjectProfileAndBranchEngine.restoreFromCheckpoint(decoded!!)
        assertNotNull(restored)
        assertEquals(proj.id, restored!!.id)

        val tampered = decoded.copy(payloadJson = decoded.payloadJson.replace("Main Edit", "Corrupted"))
        assertNull(ProjectProfileAndBranchEngine.restoreFromCheckpoint(tampered))
    }

    @Test
    fun profilesMetadataAndCommandRegistryRoundTrip() {
        val builtIns = ProjectProfileAndBranchEngine.builtInProfiles()
        assertTrue(builtIns.size >= 4)
        val custom = builtIns.first().copy(id = "custom_1", name = "My Custom Spec", isBuiltIn = false)
        val decodedProfiles = ProjectProfileAndBranchEngine.decodeCustomProfilesJson(
            ProjectProfileAndBranchEngine.encodeProfilesJson(builtIns + custom)
        )
        assertEquals(1, decodedProfiles.size)
        assertEquals("My Custom Spec", decodedProfiles.first().name)

        val meta = ProjectMetadataRecord(
            author = "Alex",
            client = "Studio X",
            copyrightNotice = "© 2026 Studio X",
            tags = ProjectProfileAndBranchEngine.parseTags("launch, trailer, launch, 4k"),
            notes = "Final polish pass"
        )
        assertEquals(listOf("launch", "trailer", "4k"), meta.tags)
        val decodedMeta = ProjectProfileAndBranchEngine.decodeMetadataJson(
            ProjectProfileAndBranchEngine.encodeMetadataJson(meta)
        )
        assertEquals(meta.author, decodedMeta.author)
        assertTrue(decodedMeta.formatSummary("Main Edit").contains("Studio X"))

        val ids = CommandPaletteEngine.catalog.map { it.id }.toSet()
        assertTrue(CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX in ids)
        assertTrue(CommandPaletteEngine.ACTION_OPEN_MARKERS in ids)
        assertTrue(CommandPaletteEngine.ACTION_OPEN_BRANCHES_PROFILES in ids)
        assertTrue(CommandPaletteEngine.ACTION_SAVE_CHECKPOINT in ids)
    }
}
