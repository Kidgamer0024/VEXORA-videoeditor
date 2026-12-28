package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.data.ProjectRepository
import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.ui.components.parseEditableEndToMs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
class VideoDurationEndTest {

    private fun newRepoWithInitialProject(project: Project): ProjectRepository {
        val repo = ProjectRepository(
            projectDao = null,
            scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob()),
            seedSampleProjects = false
        )
        repo.createNewProject(project)
        return repo
    }

    @Test
    fun autoDurationTracksFarthestClipAcrossTracksAndPastOneMinute() {
        val mainTrack = Track(
            id = "track_main",
            name = "Main Video",
            type = TrackType.MAIN_VIDEO,
            clips = listOf(
                ClipItem(
                    id = "clip_1",
                    title = "Opening",
                    type = ClipType.VIDEO_SAMPLE,
                    trackId = "track_main",
                    startTimeMs = 0L,
                    durationMs = 5_000L
                )
            )
        )
        val audioTrack = Track(
            id = "track_audio",
            name = "Audio",
            type = TrackType.AUDIO,
            clips = emptyList()
        )
        val repo = newRepoWithInitialProject(
            Project(
                id = "p_auto",
                title = "Auto End Project",
                durationMs = 60_000L, // stale 1-minute default should auto-normalize to 5s
                tracks = listOf(mainTrack, audioTrack)
            )
        )

        // Normalized immediately to farthest clip end (5s), not stuck at 60s
        assertEquals(5_000L, repo.currentProject.value.durationMs)
        assertFalse(repo.currentProject.value.isDurationCustom)

        // Add a clip ending at 95 seconds (well past 1 minute mark) on audio track
        repo.addClipToTrack(
            trackId = "track_audio",
            clip = ClipItem(
                id = "clip_long",
                title = "Long Soundtrack",
                type = ClipType.AUDIO,
                trackId = "track_audio",
                startTimeMs = 15_000L,
                durationMs = 80_000L
            )
        )
        assertEquals(95_000L, repo.currentProject.value.durationMs)

        // Move clip earlier -> project end shrinks back to new farthest end (70s)
        repo.moveClipTime("clip_long", newStartTimeMs = 5_000L)
        assertEquals(85_000L, repo.currentProject.value.durationMs)

        // Update clip speed (2x -> half duration = 40_000ms, end = 45_000ms)
        repo.updateClipSpeed("clip_long", speed = 2.0f, preserveAudioPitch = true, isReversed = false)
        assertEquals(45_000L, repo.currentProject.value.durationMs)

        // Delete farthest clip -> project end shrinks down to remaining clip end (5s)
        repo.deleteClip("clip_long")
        assertEquals(5_000L, repo.currentProject.value.durationMs)
    }

    @Test
    fun customEndIsEditableShorterOrLongerAndCanSnapBackToFarthestClip() {
        val repo = newRepoWithInitialProject(
            Project(
                id = "p_custom",
                title = "Editable End",
                durationMs = 12_000L,
                tracks = listOf(
                    Track(
                        id = "t1",
                        name = "Main",
                        type = TrackType.MAIN_VIDEO,
                        clips = listOf(
                            ClipItem(
                                id = "c1",
                                title = "Shot 1",
                                trackId = "t1",
                                startTimeMs = 0L,
                                durationMs = 12_000L
                            )
                        )
                    )
                )
            )
        )

        // Trim video end shorter than the clip (8s)
        repo.setProjectDuration(8_000L, isCustom = true)
        assertEquals(8_000L, repo.currentProject.value.durationMs)
        assertTrue(repo.currentProject.value.isDurationCustom)

        // Adding another clip ending at 25s keeps custom 8s end until user explicitly fits or updates
        repo.addClipToTrack(
            trackId = "t1",
            clip = ClipItem(
                id = "c2",
                title = "Shot 2",
                trackId = "t1",
                startTimeMs = 12_000L,
                durationMs = 13_000L
            )
        )
        assertEquals(8_000L, repo.currentProject.value.durationMs)
        assertTrue(repo.currentProject.value.isDurationCustom)

        // Extend custom end past farthest clip (75s)
        repo.setProjectDuration(75_000L, isCustom = true)
        assertEquals(75_000L, repo.currentProject.value.durationMs)
        assertTrue(repo.currentProject.value.isDurationCustom)

        // Fit back to farthest clip (25s) and resume dynamic auto-tracking
        repo.fitProjectDurationToFarthestClip()
        assertEquals(25_000L, repo.currentProject.value.durationMs)
        assertFalse(repo.currentProject.value.isDurationCustom)
    }

    @Test
    fun jsonCodecRoundTripsCustomFlagAndNormalizesLegacyOneMinuteProjects() {
        val customProject = Project(
            id = "p_json_custom",
            title = "Custom JSON",
            durationMs = 92_500L,
            isDurationCustom = true,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Main",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(ClipItem(id = "c1", title = "A", startTimeMs = 0L, durationMs = 14_000L))
                )
            )
        )
        val encodedCustom = ProjectJsonCodec.encode(customProject)
        val decodedCustom = ProjectJsonCodec.decode(encodedCustom)
        assertNotNull(decodedCustom)
        assertTrue(decodedCustom!!.isDurationCustom)
        assertEquals(92_500L, decodedCustom.durationMs)

        // Legacy saved project without isDurationCustom that had hardcoded 60_000ms auto-fits to farthest clip (18s)
        val legacyAutoProject = Project(
            id = "p_json_legacy",
            title = "Legacy 1 Min",
            durationMs = 60_000L,
            isDurationCustom = false,
            tracks = listOf(
                Track(
                    id = "t1",
                    name = "Main",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(ClipItem(id = "c1", title = "Main Clip", startTimeMs = 3_000L, durationMs = 15_000L))
                )
            )
        )
        val encodedLegacy = ProjectJsonCodec.encode(legacyAutoProject)
        val decodedLegacy = ProjectJsonCodec.decode(encodedLegacy)
        assertNotNull(decodedLegacy)
        assertFalse(decodedLegacy!!.isDurationCustom)
        assertEquals(18_000L, decodedLegacy.durationMs)
    }

    @Test
    fun parseEditableEndAcceptsSecondsAndMinutesFormats() {
        assertEquals(90_000L, parseEditableEndToMs("90"))
        assertEquals(12_500L, parseEditableEndToMs("12.5"))
        assertEquals(90_000L, parseEditableEndToMs("01:30"))
        assertEquals(135_500L, parseEditableEndToMs("2:15.5"))
        assertNull(parseEditableEndToMs(""))
        assertNull(parseEditableEndToMs("0"))
        assertNull(parseEditableEndToMs("-5"))
        assertNull(parseEditableEndToMs("abc"))
    }
}
