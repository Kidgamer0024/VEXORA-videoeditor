package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class SmartBinPreset(val label: String) {
    ALL("All Clips"),
    ENABLED("Enabled"),
    BYPASSED("Bypassed"),
    LOCKED("Locked"),
    PINNED("Pinned"),
    HAS_EFFECTS("With Effects"),
    HAS_KEYFRAMES("Animated"),
    HAS_MASKS("Masked"),
    TEXT_TITLES("Titles / Captions"),
    AUDIO_ONLY("Audio"),
    SHORT_CLIPS("Short (< 2s)"),
    MISSING_MEDIA("Offline / Unlinked")
}

enum class SmartBinClipOp(val label: String) {
    ENABLE("Enable"),
    DISABLE("Disable"),
    LOCK("Lock"),
    UNLOCK("Unlock"),
    PIN("Pin"),
    UNPIN("Unpin"),
    DELETE("Delete")
}

data class SmartBinFilter(
    val query: String = "",
    val preset: SmartBinPreset = SmartBinPreset.ALL,
    val clipType: ClipType? = null,
    val trackType: TrackType? = null,
    val tagFilter: String = "",
    val folderFilter: String = ""
)

data class StoryboardClipEntry(
    val clip: ClipItem,
    val trackId: String,
    val trackName: String,
    val trackType: TrackType,
    val trackLocked: Boolean,
    val orderIndex: Int,
    val gapBeforeMs: Long
)

data class TimelineMutationOutcome(
    val project: Project,
    val affectedCount: Int,
    val summary: String
)

/**
 * Pure-Kotlin engine for Storyboard Sequencing, Smart Bins & Saved Filters,
 * Ripple Gap Closing, Ripple Trim/Extend, and Batch Clip Retiming / Selection Ops.
 */
object TimelineStoryboardAndRetimeEngine {

    fun filterStoryboardClips(
        project: Project,
        filter: SmartBinFilter,
        missingMediaUris: Set<String> = emptySet()
    ): List<StoryboardClipEntry> {
        val q = filter.query.trim().lowercase(Locale.US)
        val tagQ = filter.tagFilter.trim().lowercase(Locale.US)
        val folderQ = filter.folderFilter.trim().lowercase(Locale.US)
        val entries = mutableListOf<StoryboardClipEntry>()

        for (track in project.tracks) {
            if (filter.trackType != null && track.type != filter.trackType) continue
            val sortedTrackClips = track.clips.sortedWith(compareBy<ClipItem> { it.startTimeMs }.thenBy { it.id })
            var cursorEndMs = 0L
            sortedTrackClips.forEachIndexed { idx, clip ->
                val gapBefore = (clip.startTimeMs - cursorEndMs).coerceAtLeast(0L)
                if (clip.endTimeMs > cursorEndMs) cursorEndMs = clip.endTimeMs

                if (!matchesFilter(clip, filter, q, tagQ, folderQ, missingMediaUris)) return@forEachIndexed
                entries.add(
                    StoryboardClipEntry(
                        clip = clip,
                        trackId = track.id,
                        trackName = track.name.ifBlank { track.type.label },
                        trackType = track.type,
                        trackLocked = track.isLocked,
                        orderIndex = idx + 1,
                        gapBeforeMs = gapBefore
                    )
                )
            }
        }
        return entries.sortedWith(compareBy<StoryboardClipEntry> { it.clip.startTimeMs }.thenBy { it.trackName }.thenBy { it.orderIndex })
    }

    private fun matchesFilter(
        clip: ClipItem,
        filter: SmartBinFilter,
        queryLower: String,
        tagLower: String,
        folderLower: String,
        missingMediaUris: Set<String>
    ): Boolean {
        if (filter.clipType != null && clip.type != filter.clipType) return false
        if (tagLower.isNotEmpty() && clip.tags.none { it.lowercase(Locale.US).contains(tagLower) }) return false
        if (folderLower.isNotEmpty() && !(clip.folderName ?: "").lowercase(Locale.US).contains(folderLower)) return false

        val presetMatch = when (filter.preset) {
            SmartBinPreset.ALL -> true
            SmartBinPreset.ENABLED -> clip.isEnabled
            SmartBinPreset.BYPASSED -> !clip.isEnabled
            SmartBinPreset.LOCKED -> clip.isLocked
            SmartBinPreset.PINNED -> clip.isPinned
            SmartBinPreset.HAS_EFFECTS -> clip.effects.any { it.isEnabled }
            SmartBinPreset.HAS_KEYFRAMES -> clip.keyframeTracks.values.any { it.keyframes.isNotEmpty() } ||
                clip.elementParamKeyframes.values.any { it.isNotEmpty() }
            SmartBinPreset.HAS_MASKS -> clip.masks.isNotEmpty()
            SmartBinPreset.TEXT_TITLES -> clip.type == ClipType.TEXT
            SmartBinPreset.AUDIO_ONLY -> clip.type == ClipType.AUDIO
            SmartBinPreset.SHORT_CLIPS -> clip.durationMs in 1L..1999L
            SmartBinPreset.MISSING_MEDIA -> !clip.mediaUri.isNullOrBlank() && clip.mediaUri in missingMediaUris
        }
        if (!presetMatch) return false

        if (queryLower.isEmpty()) return true
        val haystack = buildString {
            append(clip.title.lowercase(Locale.US))
            append(' ')
            append(clip.type.label.lowercase(Locale.US))
            append(' ')
            append((clip.folderName ?: "").lowercase(Locale.US))
            append(' ')
            append(clip.notes.lowercase(Locale.US))
            append(' ')
            append(clip.tags.joinToString(" ").lowercase(Locale.US))
            clip.textConfig?.text?.let {
                append(' ')
                append(it.lowercase(Locale.US))
            }
        }
        return queryLower.split(Regex("\\s+")).filter { it.isNotEmpty() }.all { token ->
            haystack.contains(token)
        }
    }

    /**
     * Packs clips sequentially on the target track (or every unlocked track if [trackId] is null)
     * with an optional uniform [gapMs] spacing, updating non-custom project duration automatically.
     */
    fun closeTrackGaps(
        project: Project,
        trackId: String? = null,
        gapMs: Long = 0L
    ): TimelineMutationOutcome {
        val safeGap = gapMs.coerceIn(0L, 10_000L)
        var movedCount = 0
        val updatedTracks = project.tracks.map { track ->
            if (trackId != null && track.id != trackId) return@map track
            if (track.isLocked || track.clips.isEmpty()) return@map track

            val sorted = track.clips.sortedWith(compareBy<ClipItem> { it.startTimeMs }.thenBy { it.id })
            var cursorMs = 0L
            val packed = sorted.map { clip ->
                val targetStart = if (clip.isPinned) clip.startTimeMs else cursorMs
                val updated = if (targetStart != clip.startTimeMs) {
                    movedCount++
                    clip.copy(startTimeMs = targetStart)
                } else {
                    clip
                }
                cursorMs = maxOf(cursorMs, updated.endTimeMs + safeGap)
                updated
            }
            track.copy(clips = packed)
        }

        val resolvedDuration = if (project.isDurationCustom) {
            project.durationMs
        } else {
            val temp = project.copy(tracks = updatedTracks)
            temp.resolvedAutoDurationMs(project.durationMs)
        }
        val nextProject = project.copy(tracks = updatedTracks, durationMs = resolvedDuration)
        val summary = if (movedCount == 0) {
            "No gaps found on unlocked tracks"
        } else {
            "Closed gaps for $movedCount clip(s)"
        }
        return TimelineMutationOutcome(nextProject, movedCount, summary)
    }

    /**
     * Reorders a clip in its track's storyboard sequence cleanly and repacks clips on that track.
     */
    fun reorderClipInTrack(
        project: Project,
        clipId: String,
        deltaPositions: Int
    ): TimelineMutationOutcome {
        if (deltaPositions == 0) return TimelineMutationOutcome(project, 0, "No reorder requested")
        var reordered = false
        val updatedTracks = project.tracks.map { track ->
            val sorted = track.clips.sortedWith(compareBy<ClipItem> { it.startTimeMs }.thenBy { it.id }).toMutableList()
            val idx = sorted.indexOfFirst { it.id == clipId }
            if (idx < 0 || track.isLocked) return@map track
            val targetIdx = (idx + deltaPositions).coerceIn(0, sorted.lastIndex)
            if (targetIdx == idx) return@map track

            val item = sorted.removeAt(idx)
            sorted.add(targetIdx, item)
            var cursorMs = 0L
            val repacked = sorted.map { c ->
                val placed = c.copy(startTimeMs = cursorMs)
                cursorMs = placed.endTimeMs
                placed
            }
            reordered = true
            track.copy(clips = repacked)
        }
        val nextProject = project.copy(
            tracks = updatedTracks,
            durationMs = if (project.isDurationCustom) project.durationMs else project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        )
        return TimelineMutationOutcome(
            project = nextProject,
            affectedCount = if (reordered) 1 else 0,
            summary = if (reordered) "Reordered clip in storyboard" else "Clip already at edge or track locked"
        )
    }

    /**
     * Ripple-trims or extends a clip's duration and shifts subsequent unlocked clips on the same track
     * by the duration delta so adjacent cuts stay flush.
     */
    fun rippleTrimClipDuration(
        project: Project,
        clipId: String,
        newDurationMs: Long,
        minClipDurationMs: Long = 200L
    ): TimelineMutationOutcome {
        val clampedDuration = newDurationMs.coerceIn(minClipDurationMs, 3_600_000L)
        var modified = false
        var deltaApplied = 0L

        val updatedTracks = project.tracks.map { track ->
            val target = track.clips.firstOrNull { it.id == clipId } ?: return@map track
            if (track.isLocked || target.isLocked) return@map track
            val delta = clampedDuration - target.durationMs
            if (delta == 0L) return@map track

            modified = true
            deltaApplied = delta
            val nextClips = track.clips.map { clip ->
                when {
                    clip.id == clipId -> clip.copy(durationMs = clampedDuration)
                    clip.startTimeMs >= target.endTimeMs && !clip.isPinned ->
                        clip.copy(startTimeMs = (clip.startTimeMs + delta).coerceAtLeast(0L))
                    else -> clip
                }
            }
            track.copy(clips = nextClips)
        }

        val nextProject = project.copy(
            tracks = updatedTracks,
            durationMs = if (project.isDurationCustom) project.durationMs else project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        )
        val summary = if (modified) {
            val sign = if (deltaApplied >= 0) "+" else ""
            "Ripple trimmed clip (${sign}${deltaApplied}ms)"
        } else {
            "Clip locked or duration unchanged"
        }
        return TimelineMutationOutcome(nextProject, if (modified) 1 else 0, summary)
    }

    /**
     * Applies a uniform playback speed multiplier (0.25x..4.0x) to selected clips
     * while scaling their timeline duration proportionally and ignoring locked clips.
     */
    fun applyBatchRetiming(
        project: Project,
        clipIds: Set<String>,
        targetSpeed: Float
    ): TimelineMutationOutcome {
        val clampedSpeed = targetSpeed.coerceIn(0.25f, 4.0f)
        var changed = 0
        val updatedTracks = project.tracks.map { track ->
            if (track.isLocked) return@map track
            val nextClips = track.clips.map { clip ->
                if (clip.id !in clipIds || clip.isLocked) {
                    clip
                } else {
                    val ratio = clip.speed.coerceIn(0.25f, 4.0f) / clampedSpeed
                    val nextDuration = (clip.durationMs * ratio).toLong().coerceIn(200L, 3_600_000L)
                    if (abs(clip.speed - clampedSpeed) > 0.01f || nextDuration != clip.durationMs) {
                        changed++
                        clip.copy(speed = clampedSpeed, durationMs = nextDuration)
                    } else {
                        clip
                    }
                }
            }
            track.copy(clips = nextClips)
        }
        val nextProject = project.copy(
            tracks = updatedTracks,
            durationMs = if (project.isDurationCustom) project.durationMs else project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        )
        return TimelineMutationOutcome(
            project = nextProject,
            affectedCount = changed,
            summary = if (changed == 0) "No unlocked matching clips retimed" else "Retimed $changed clip(s) to ${String.format(Locale.US, "%.2fx", clampedSpeed)}"
        )
    }

    /**
     * Applies a batch state mutation (Enable, Disable, Lock, Unlock, Pin, Unpin, Delete)
     * across any Smart Bin filtered clip set.
     */
    fun applyBatchClipOp(
        project: Project,
        clipIds: Set<String>,
        op: SmartBinClipOp
    ): TimelineMutationOutcome {
        if (clipIds.isEmpty()) return TimelineMutationOutcome(project, 0, "No clips selected")
        var count = 0
        val updatedTracks = project.tracks.map { track ->
            if (op == SmartBinClipOp.DELETE) {
                if (track.isLocked) return@map track
                val remaining = track.clips.filterNot { c ->
                    val shouldRemove = c.id in clipIds && !c.isLocked && !c.isPinned
                    if (shouldRemove) count++
                    shouldRemove
                }
                track.copy(clips = remaining)
            } else {
                val nextClips = track.clips.map { clip ->
                    if (clip.id !in clipIds) return@map clip
                    when (op) {
                        SmartBinClipOp.ENABLE -> if (!clip.isEnabled) { count++; clip.copy(isEnabled = true) } else clip
                        SmartBinClipOp.DISABLE -> if (clip.isEnabled) { count++; clip.copy(isEnabled = false) } else clip
                        SmartBinClipOp.LOCK -> if (!clip.isLocked) { count++; clip.copy(isLocked = true) } else clip
                        SmartBinClipOp.UNLOCK -> if (clip.isLocked) { count++; clip.copy(isLocked = false) } else clip
                        SmartBinClipOp.PIN -> if (!clip.isPinned) { count++; clip.copy(isPinned = true) } else clip
                        SmartBinClipOp.UNPIN -> if (clip.isPinned) { count++; clip.copy(isPinned = false) } else clip
                        SmartBinClipOp.DELETE -> clip
                    }
                }
                track.copy(clips = nextClips)
            }
        }
        val nextProject = project.copy(
            tracks = updatedTracks,
            durationMs = if (project.isDurationCustom) project.durationMs else project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        )
        return TimelineMutationOutcome(
            project = nextProject,
            affectedCount = count,
            summary = if (count == 0) "No clips modified (${op.label})" else "${op.label} applied to $count clip(s)"
        )
    }
}
