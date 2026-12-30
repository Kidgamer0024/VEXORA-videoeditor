package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import java.util.UUID

enum class BatchScope(val label: String) {
    ALL_TRACKS("All Tracks"),
    VIDEO_TRACKS("Video"),
    AUDIO_TRACKS("Audio"),
    TEXT_OVERLAY_TRACKS("Text / Overlay"),
    ALL_CLIPS("All Clips"),
    ALL_EFFECTS("All Effects")
}

enum class BatchOperation(val label: String) {
    ENABLE("Enable"),
    DISABLE("Disable"),
    LOCK("Lock"),
    UNLOCK("Unlock"),
    HIDE("Hide"),
    SHOW("Show")
}

data class BatchApplyResult(
    val project: Project,
    val affectedCount: Int,
    val summary: String
)

data class LayerMatrixSummary(
    val totalTracks: Int,
    val lockedTracks: Int,
    val hiddenTracks: Int,
    val totalClips: Int,
    val disabledClips: Int,
    val totalEffects: Int,
    val disabledEffects: Int
)

/**
 * Pure-Kotlin batch engine providing undo-friendly Enable/Disable, Lock/Unlock,
 * Hide/Show, and Duplicate operations across tracks, clips, and effects.
 */
object BatchControlEngine {

    fun summarize(project: Project): LayerMatrixSummary {
        val tracks = project.tracks
        val clips = tracks.flatMap { it.clips }
        val effects = clips.flatMap { it.effects }
        return LayerMatrixSummary(
            totalTracks = tracks.size,
            lockedTracks = tracks.count { it.isLocked },
            hiddenTracks = tracks.count { !it.isVisible },
            totalClips = clips.size,
            disabledClips = clips.count { !it.isEnabled },
            totalEffects = effects.size,
            disabledEffects = effects.count { !it.isEnabled }
        )
    }

    fun applyBatchOperation(
        project: Project,
        scope: BatchScope,
        operation: BatchOperation
    ): BatchApplyResult {
        var affected = 0
        val updatedTracks = when (scope) {
            BatchScope.ALL_TRACKS,
            BatchScope.VIDEO_TRACKS,
            BatchScope.AUDIO_TRACKS,
            BatchScope.TEXT_OVERLAY_TRACKS -> {
                project.tracks.map { track ->
                    if (!matchesTrackScope(track.type, scope)) {
                        track
                    } else {
                        val (nextTrack, changed) = applyToTrack(track, operation)
                        if (changed > 0) affected += changed
                        nextTrack
                    }
                }
            }
            BatchScope.ALL_CLIPS -> {
                project.tracks.map { track ->
                    val nextClips = track.clips.map { clip ->
                        val (nextClip, changed) = applyToClip(clip, operation)
                        if (changed) affected++
                        nextClip
                    }
                    track.copy(clips = nextClips)
                }
            }
            BatchScope.ALL_EFFECTS -> {
                val targetEnabled = when (operation) {
                    BatchOperation.ENABLE, BatchOperation.SHOW -> true
                    BatchOperation.DISABLE, BatchOperation.HIDE -> false
                    BatchOperation.LOCK, BatchOperation.UNLOCK -> return BatchApplyResult(
                        project = project,
                        affectedCount = 0,
                        summary = "Effects support Enable/Disable and Show/Hide"
                    )
                }
                project.tracks.map { track ->
                    val nextClips = track.clips.map { clip ->
                        val nextEffects = clip.effects.map { fx ->
                            if (fx.isEnabled != targetEnabled) {
                                affected++
                                fx.copy(isEnabled = targetEnabled)
                            } else {
                                fx
                            }
                        }
                        clip.copy(effects = nextEffects)
                    }
                    track.copy(clips = nextClips)
                }
            }
        }

        val summary = if (affected == 0) {
            "No changes needed (${operation.label} on ${scope.label})"
        } else {
            "${operation.label} applied to $affected item(s) in ${scope.label}"
        }
        return BatchApplyResult(
            project = project.copy(tracks = updatedTracks),
            affectedCount = affected,
            summary = summary
        )
    }

    /**
     * Duplicates an entire track with fresh track and clip IDs so timeline mutations remain isolated.
     */
    fun duplicateTrack(
        project: Project,
        trackId: String,
        idGenerator: () -> String = { UUID.randomUUID().toString() }
    ): Pair<Project, Track?> {
        val index = project.tracks.indexOfFirst { it.id == trackId }
        if (index < 0) return project to null
        val source = project.tracks[index]
        val duplicatedClips = source.clips.map { clip ->
            clip.copy(
                id = "clip_${idGenerator().take(12)}",
                effects = clip.effects.map { fx -> fx.copy(id = "fx_${idGenerator().take(10)}") }
            )
        }
        val copyTrack = source.copy(
            id = "trk_${idGenerator().take(10)}",
            name = "${source.name} Copy",
            clips = duplicatedClips
        )
        val mutable = project.tracks.toMutableList()
        mutable.add(index + 1, copyTrack)
        return project.copy(tracks = mutable) to copyTrack
    }

    private fun matchesTrackScope(type: TrackType, scope: BatchScope): Boolean =
        when (scope) {
            BatchScope.ALL_TRACKS -> true
            BatchScope.VIDEO_TRACKS -> type == TrackType.MAIN_VIDEO || type == TrackType.OVERLAY
            BatchScope.AUDIO_TRACKS -> type == TrackType.AUDIO
            BatchScope.TEXT_OVERLAY_TRACKS ->
                type == TrackType.TEXT_STICKER ||
                    type == TrackType.SHAPE ||
                    type == TrackType.OVERLAY ||
                    type == TrackType.ELEMENT ||
                    type == TrackType.EFFECTS
            BatchScope.ALL_CLIPS, BatchScope.ALL_EFFECTS -> false
        }

    private fun applyToTrack(track: Track, operation: BatchOperation): Pair<Track, Int> =
        when (operation) {
            BatchOperation.LOCK -> if (!track.isLocked) track.copy(isLocked = true) to 1 else track to 0
            BatchOperation.UNLOCK -> if (track.isLocked) track.copy(isLocked = false) to 1 else track to 0
            BatchOperation.HIDE -> if (track.isVisible) track.copy(isVisible = false) to 1 else track to 0
            BatchOperation.SHOW -> if (!track.isVisible) track.copy(isVisible = true) to 1 else track to 0
            BatchOperation.ENABLE -> {
                var count = 0
                val nextClips = track.clips.map { clip ->
                    if (!clip.isEnabled) {
                        count++
                        clip.copy(isEnabled = true)
                    } else clip
                }
                val visCount = if (!track.isVisible) 1 else 0
                track.copy(isVisible = true, clips = nextClips) to (count + visCount)
            }
            BatchOperation.DISABLE -> {
                var count = 0
                val nextClips = track.clips.map { clip ->
                    if (clip.isEnabled) {
                        count++
                        clip.copy(isEnabled = false)
                    } else clip
                }
                val visCount = if (track.isVisible) 1 else 0
                track.copy(isVisible = false, clips = nextClips) to (count + visCount)
            }
        }

    private fun applyToClip(clip: ClipItem, operation: BatchOperation): Pair<ClipItem, Boolean> =
        when (operation) {
            BatchOperation.ENABLE, BatchOperation.SHOW ->
                if (!clip.isEnabled) clip.copy(isEnabled = true) to true else clip to false
            BatchOperation.DISABLE, BatchOperation.HIDE ->
                if (clip.isEnabled) clip.copy(isEnabled = false) to true else clip to false
            BatchOperation.LOCK ->
                if (!clip.isLocked) clip.copy(isLocked = true) to true else clip to false
            BatchOperation.UNLOCK ->
                if (clip.isLocked) clip.copy(isLocked = false) to true else clip to false
        }
}
