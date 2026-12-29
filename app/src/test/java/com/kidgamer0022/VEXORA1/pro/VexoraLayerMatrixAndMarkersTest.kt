package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.data.ProjectRepository
import com.kidgamer0022.VEXORA1.pro.engine.BatchControlEngine
import com.kidgamer0022.VEXORA1.pro.engine.BatchOperation
import com.kidgamer0022.VEXORA1.pro.engine.BatchScope
import com.kidgamer0022.VEXORA1.pro.engine.MarkerNoteKind
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkersEngine
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.EffectType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraLayerMatrixAndMarkersTest {

    private fun sampleProject(): Project = Project(
        id = "p_matrix",
        title = "Matrix Cut",
        durationMs = 10_000L,
        tracks = listOf(
            Track(
                id = "t_vid",
                name = "Main Video",
                type = TrackType.MAIN_VIDEO,
                clips = listOf(
                    ClipItem(
                        id = "c1",
                        title = "Shot 1",
                        startTimeMs = 0L,
                        durationMs = 5_000L,
                        effects = listOf(VideoEffect(id = "fx1", type = EffectType.GLOW))
                    )
                )
            ),
            Track(
                id = "t_aud",
                name = "Music",
                type = TrackType.AUDIO,
                clips = listOf(
                    ClipItem(id = "c2", title = "Beat", startTimeMs = 0L, durationMs = 10_000L)
                )
            )
        )
    )

    @Test
    fun batchControlEngineLocksHidesDisablesAndDuplicatesTracksAndEffects() {
        val project = sampleProject()

        val locked = BatchControlEngine.applyBatchOperation(project, BatchScope.VIDEO_TRACKS, BatchOperation.LOCK)
        assertEquals(1, locked.affectedCount)
        assertTrue(locked.project.tracks[0].isLocked)
        assertFalse(locked.project.tracks[1].isLocked)

        val hidden = BatchControlEngine.applyBatchOperation(locked.project, BatchScope.ALL_TRACKS, BatchOperation.HIDE)
        assertEquals(2, hidden.affectedCount)
        assertTrue(hidden.project.tracks.all { !it.isVisible })

        val fxDisabled = BatchControlEngine.applyBatchOperation(hidden.project, BatchScope.ALL_EFFECTS, BatchOperation.DISABLE)
        assertEquals(1, fxDisabled.affectedCount)
        assertFalse(fxDisabled.project.tracks[0].clips[0].effects[0].isEnabled)

        val (dupProject, dupTrack) = BatchControlEngine.duplicateTrack(project, "t_vid")
        assertNotNull(dupTrack)
        assertEquals(3, dupProject.tracks.size)
        assertEquals("Main Video Copy", dupTrack!!.name)
        assertNotEquals("t_vid", dupTrack.id)
        assertNotEquals("c1", dupTrack.clips.first().id)
        assertNotEquals("fx1", dupTrack.clips.first().effects.first().id)

        val summary = BatchControlEngine.summarize(hidden.project)
        assertEquals(2, summary.totalTracks)
        assertEquals(1, summary.lockedTracks)
        assertEquals(2, summary.hiddenTracks)
    }

    @Test
    fun repositoryBatchOperationsSupportUndo() {
        val repo = ProjectRepository()
        val initialTracks = repo.currentProject.value.tracks.size

        val dup = repo.duplicateTrack(repo.currentProject.value.tracks.first().id)
        assertNotNull(dup)
        assertEquals(initialTracks + 1, repo.currentProject.value.tracks.size)

        val locked = repo.applyBatchControlOperation(BatchScope.ALL_TRACKS, BatchOperation.LOCK)
        assertTrue(locked.affectedCount > 0)
        assertTrue(repo.currentProject.value.tracks.all { it.isLocked })

        repo.undo()
        assertFalse(repo.currentProject.value.tracks.all { it.isLocked })
    }

    @Test
    fun reviewMarkersSupportCrudLockProtectionFilteringAndVerifiedExport() {
        var items = ReviewMarkersEngine.addMarker(
            items = emptyList(),
            kind = MarkerNoteKind.CHAPTER,
            title = "Main Reveal",
            note = "Big drop here",
            timeMs = 45_000L
        )
        items = ReviewMarkersEngine.addMarker(
            items = items,
            kind = MarkerNoteKind.REVIEW_NOTE,
            title = "Check color",
            note = "Highlights look warm",
            timeMs = 12_000L
        )
        assertEquals(2, items.size)
        assertEquals(12_000L, items.first().timeMs)

        // Lock protects against rename & delete
        val chapterId = items.first { it.kind == MarkerNoteKind.CHAPTER }.id
        items = ReviewMarkersEngine.toggleLock(items, chapterId)
        val attemptedEdit = ReviewMarkersEngine.renameOrEdit(items, chapterId, "Hacked Title")
        assertEquals("Main Reveal", attemptedEdit.first { it.id == chapterId }.title)
        val (_, deletedWhileLocked) = ReviewMarkersEngine.deleteMarker(items, chapterId)
        assertFalse(deletedWhileLocked)

        // Unlock, duplicate, hide & filter
        items = ReviewMarkersEngine.toggleLock(items, chapterId)
        items = ReviewMarkersEngine.duplicateMarker(items, chapterId, offsetMs = 5_000L)
        assertEquals(3, items.size)

        val filtered = ReviewMarkersEngine.filterMarkers(items, kindFilter = MarkerNoteKind.REVIEW_NOTE, query = "warm")
        assertEquals(1, filtered.size)

        // YouTube chapters & checklist export
        val chaptersText = ReviewMarkersEngine.exportChaptersText(items)
        assertTrue(chaptersText.contains("00:00 Intro"))
        assertTrue(chaptersText.contains("00:45 Main Reveal"))

        val checklist = ReviewMarkersEngine.exportNotesChecklist(items)
        assertTrue(checklist.contains("00:12 [Review] Check color — Highlights look warm"))

        // CRC32-verified JSON export & tamper detection
        val json = ReviewMarkersEngine.encodeVerifiedJson(items, "p_matrix")
        val decoded = ReviewMarkersEngine.decodeVerifiedJson(json)
        assertNotNull(decoded)
        assertEquals(3, decoded!!.size)
        assertNull(ReviewMarkersEngine.decodeVerifiedJson(json.replace("Main Reveal", "Tampered")))
    }
}
