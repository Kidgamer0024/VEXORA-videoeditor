package com.kidgamer0022.VEXORA1.pro

import com.kidgamer0022.VEXORA1.pro.data.ProjectRepository
import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.engine.KeyframeEvaluator
import com.kidgamer0022.VEXORA1.pro.model.AnimatableProperty
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipMarker
import com.kidgamer0022.VEXORA1.pro.model.ClipTransition
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.EasingType
import com.kidgamer0022.VEXORA1.pro.model.Keyframe
import com.kidgamer0022.VEXORA1.pro.model.KeyframeTrack
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import com.kidgamer0022.VEXORA1.pro.model.TransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraSplitAndTrimTest {

    private fun repoWithSingleClip(clip: ClipItem): ProjectRepository {
        val repo = ProjectRepository(seedSampleProjects = false)
        val project = Project(
            id = "proj_split_trim",
            title = "Split & Trim Test",
            durationMs = (clip.endTimeMs + 1000L).coerceAtLeast(10_000L),
            tracks = listOf(
                Track(
                    id = "track_v1",
                    name = "Video",
                    type = TrackType.MAIN_VIDEO,
                    clips = listOf(clip)
                )
            )
        )
        repo.createNewProject(project)
        return repo
    }

    @Test
    fun splitClipAtPlayheadAdvancesSourceOffsetAndPreservesContinuity() {
        val clip = ClipItem(
            id = "clip_1",
            trackId = "track_v1",
            title = "Main Video",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 1000L,
            durationMs = 6000L,
            inTransition = ClipTransition(type = TransitionType.CROSS_FADE, durationMs = 500L),
            beatMarkersMs = listOf(500L, 2500L, 4500L),
            markers = listOf(
                ClipMarker(id = "m1", timeMs = 800L, name = "Intro"),
                ClipMarker(id = "m2", timeMs = 3500L, name = "Drop")
            ),
            waveformSamples = List(60) { it / 60f },
            keyframeTracks = mapOf(
                AnimatableProperty.OPACITY to KeyframeTrack(
                    AnimatableProperty.OPACITY,
                    listOf(
                        Keyframe(timeMs = 0L, value = 0f, easing = EasingType.Linear),
                        Keyframe(timeMs = 6000L, value = 1f, easing = EasingType.Linear)
                    )
                )
            )
        )
        val repo = repoWithSingleClip(clip)

        repo.splitClipAtPlayhead("clip_1", splitTimeMs = 3000L)

        val clips = repo.currentProject.value.tracks.first().clips
        assertEquals(2, clips.size)
        val left = clips[0]
        val right = clips[1]

        assertEquals(1000L, left.startTimeMs)
        assertEquals(2000L, left.durationMs)
        assertEquals(0L, left.sourceStartOffsetMs)
        assertNotNull(left.inTransition)

        assertEquals(3000L, right.startTimeMs)
        assertEquals(4000L, right.durationMs)
        assertEquals(2000L, right.sourceStartOffsetMs)
        assertNull(right.inTransition)

        // Source playback stays continuous across the split boundary instead of copying from left
        assertEquals(2000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(left, 3000L))
        assertEquals(2000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(right, 3000L))
        assertEquals(4500L, KeyframeEvaluator.mapTimelineToSourceTimeMs(right, 5500L))

        // Markers, beat markers, and waveform slice shift accurately to the right half
        assertEquals(listOf(500L), left.beatMarkersMs)
        assertEquals(listOf(500L, 2500L), right.beatMarkersMs)
        assertEquals(listOf(800L), left.markers.map { it.timeMs })
        assertEquals(listOf(1500L), right.markers.map { it.timeMs })
        assertEquals(20, left.waveformSamples.size)
        assertEquals(40, right.waveformSamples.size)

        // Keyframe curve stays continuous at the split point (t=2000ms of 6000ms -> ~0.333f)
        val rightStartOpacity = KeyframeEvaluator.evaluateClipTransform(right, 3000L).opacity
        assertEquals(1f / 3f, rightStartOpacity, 0.02f)
    }

    @Test
    fun splitClipRespectsSpeedAndReversedPlayback() {
        val fastClip = ClipItem(
            id = "clip_fast",
            trackId = "track_v1",
            title = "Fast Clip",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 4000L,
            speed = 2.0f
        )
        val fastRepo = repoWithSingleClip(fastClip)
        fastRepo.splitClipAtPlayhead("clip_fast", splitTimeMs = 1500L)
        val fastRight = fastRepo.currentProject.value.tracks.first().clips[1]
        assertEquals(3000L, fastRight.sourceStartOffsetMs)
        assertEquals(3000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(fastRight, 1500L))

        val reversedClip = ClipItem(
            id = "clip_rev",
            trackId = "track_v1",
            title = "Reversed Clip",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 5000L,
            isReversed = true
        )
        val revRepo = repoWithSingleClip(reversedClip)
        revRepo.splitClipAtPlayhead("clip_rev", splitTimeMs = 2000L)
        val revLeft = revRepo.currentProject.value.tracks.first().clips[0]
        val revRight = revRepo.currentProject.value.tracks.first().clips[1]
        // Original reversed plays 5000 -> 0; left [0..2000] plays 5000 -> 3000, right [2000..5000] plays 3000 -> 0
        assertEquals(3000L, revLeft.sourceStartOffsetMs)
        assertEquals(5000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(revLeft, 0L))
        assertEquals(3000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(revLeft, 2000L))
        assertEquals(0L, revRight.sourceStartOffsetMs)
        assertEquals(3000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(revRight, 2000L))
        assertEquals(0L, KeyframeEvaluator.mapTimelineToSourceTimeMs(revRight, 5000L))
    }

    @Test
    fun splitClipIntoPartsAssignsProgressiveSourceOffsets() {
        val clip = ClipItem(
            id = "clip_parts",
            trackId = "track_v1",
            title = "Long Clip",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 6000L
        )
        val repo = repoWithSingleClip(clip)
        repo.splitClipIntoParts("clip_parts", 3)

        val parts = repo.currentProject.value.tracks.first().clips
        assertEquals(3, parts.size)
        assertEquals(0L, parts[0].sourceStartOffsetMs)
        assertEquals(2000L, parts[1].sourceStartOffsetMs)
        assertEquals(4000L, parts[2].sourceStartOffsetMs)
    }

    @Test
    fun leftTrimAdvancesSourceOffsetInsteadOfCuttingRightSide() {
        val clip = ClipItem(
            id = "clip_trim",
            trackId = "track_v1",
            title = "Trim Target",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 0L,
            durationMs = 5000L,
            markers = listOf(ClipMarker(id = "m_mid", timeMs = 3000L, name = "Peak"))
        )
        val repo = repoWithSingleClip(clip)

        // Drag left handle from 0ms -> 2000ms while end stays fixed at 5000ms
        repo.moveClipTiming("clip_trim", newStartTimeMs = 2000L, newDurationMs = 3000L)
        val trimmed = repo.currentProject.value.findClip("clip_trim")!!
        assertEquals(2000L, trimmed.startTimeMs)
        assertEquals(3000L, trimmed.durationMs)
        assertEquals(5000L, trimmed.endTimeMs)
        assertEquals(2000L, trimmed.sourceStartOffsetMs)
        assertEquals(2000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(trimmed, 2000L))
        assertEquals(5000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(trimmed, 5000L))
        assertEquals(listOf(1000L), trimmed.markers.map { it.timeMs })

        // Drag left handle back left from 2000ms -> 500ms (non-destructive!)
        repo.moveClipTiming("clip_trim", newStartTimeMs = 500L, newDurationMs = 4500L)
        val restored = repo.currentProject.value.findClip("clip_trim")!!
        assertEquals(500L, restored.sourceStartOffsetMs)
        assertEquals(500L, KeyframeEvaluator.mapTimelineToSourceTimeMs(restored, 500L))
        assertEquals(5000L, KeyframeEvaluator.mapTimelineToSourceTimeMs(restored, 5000L))

        // Drag right handle to cut end from 5000ms -> 3500ms; sourceStartOffsetMs must not change
        repo.moveClipTiming("clip_trim", newStartTimeMs = 500L, newDurationMs = 3000L)
        val rightTrimmed = repo.currentProject.value.findClip("clip_trim")!!
        assertEquals(500L, rightTrimmed.sourceStartOffsetMs)
        assertEquals(3500L, rightTrimmed.endTimeMs)
        assertEquals(3500L, KeyframeEvaluator.mapTimelineToSourceTimeMs(rightTrimmed, 3500L))
    }

    @Test
    fun projectJsonCodecRoundTripsSourceStartOffsetMs() {
        val clip = ClipItem(
            id = "clip_json",
            trackId = "track_v1",
            title = "Trimmed Clip",
            type = ClipType.VIDEO_SAMPLE,
            startTimeMs = 2000L,
            durationMs = 3000L,
            sourceStartOffsetMs = 2450L
        )
        val project = Project(
            id = "proj_json",
            title = "Codec Test",
            durationMs = 6000L,
            tracks = listOf(Track(id = "track_v1", name = "Video", type = TrackType.MAIN_VIDEO, clips = listOf(clip)))
        )

        val decoded = ProjectJsonCodec.decode(ProjectJsonCodec.encode(project))
        assertNotNull(decoded)
        val roundTripped = decoded!!.findClip("clip_json")
        assertNotNull(roundTripped)
        assertTrue(roundTripped!!.sourceStartOffsetMs == 2450L)
    }
}
