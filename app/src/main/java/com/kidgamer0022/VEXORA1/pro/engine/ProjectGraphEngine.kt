package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.ExportCodec
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Project
import kotlin.math.abs
import kotlin.math.roundToInt

data class AssetDependencyNode(
    val uri: String,
    val referenceCount: Int,
    val clipIds: List<String>,
    val trackNames: List<String>
)

data class ProjectDependencySummary(
    val totalUniqueAssets: Int,
    val sharedAssetCount: Int,
    val totalTrackCount: Int,
    val emptyTrackCount: Int,
    val hotspotClipTitle: String?,
    val hotspotEffectCount: Int,
    val nodes: List<AssetDependencyNode>
)

data class ProjectSnapshotDiff(
    val addedClips: Int,
    val removedClips: Int,
    val modifiedClips: Int,
    val trackDelta: Int,
    val durationDeltaMs: Long,
    val formatChanged: Boolean,
    val summary: String
)

data class AdaptivePreviewProfile(
    val label: String,
    val previewScale: Float,
    val recommendedResolution: ExportResolution,
    val recommendedFps: FrameRate,
    val cacheBudgetMb: Int,
    val dropFramesWhenHeavy: Boolean,
    val rationale: String
)

data class CodecEfficiencyAdvice(
    val efficiencyLabel: String,
    val estimatedReductionPct: Int,
    val note: String
)

/**
 * Pure-Kotlin dependency graph analysis, project snapshot diffing, adaptive preview profiling,
 * and codec efficiency guidance.
 */
object ProjectGraphEngine {

    fun buildDependencyGraph(project: Project): ProjectDependencySummary {
        data class MutableNode(
            val clipIds: MutableList<String> = mutableListOf(),
            val trackNames: MutableSet<String> = linkedSetOf()
        )
        val map = linkedMapOf<String, MutableNode>()
        var emptyTracks = 0
        var hotspotTitle: String? = null
        var hotspotCount = 0

        for (track in project.tracks) {
            if (track.clips.isEmpty()) emptyTracks++
            for (clip in track.clips) {
                val fxCount = clip.effects.count { it.isEnabled }
                if (fxCount > hotspotCount) {
                    hotspotCount = fxCount
                    hotspotTitle = clip.title.ifBlank { "Untitled Clip" }
                }
                val refs = buildList {
                    clip.mediaUri?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    clip.model3dConfig?.importedUri?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    clip.model3dConfig?.imageUri?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    clip.multiCamConfig?.angles?.forEach { angle ->
                        angle.mediaUri?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                }.distinct()
                refs.forEach { uri ->
                    val node = map.getOrPut(uri) { MutableNode() }
                    node.clipIds.add(clip.id)
                    node.trackNames.add(track.name.ifBlank { track.type.name })
                }
            }
        }

        val nodes = map.entries
            .map { (uri, data) ->
                AssetDependencyNode(
                    uri = uri,
                    referenceCount = data.clipIds.size,
                    clipIds = data.clipIds.toList(),
                    trackNames = data.trackNames.toList()
                )
            }
            .sortedByDescending { it.referenceCount }

        return ProjectDependencySummary(
            totalUniqueAssets = nodes.size,
            sharedAssetCount = nodes.count { it.referenceCount > 1 },
            totalTrackCount = project.tracks.size,
            emptyTrackCount = emptyTracks,
            hotspotClipTitle = hotspotTitle,
            hotspotEffectCount = hotspotCount,
            nodes = nodes
        )
    }

    fun diffProjects(base: Project, current: Project): ProjectSnapshotDiff {
        val baseClips = base.tracks.flatMap { it.clips }.associateBy { it.id }
        val curClips = current.tracks.flatMap { it.clips }.associateBy { it.id }
        val added = curClips.keys.count { it !in baseClips }
        val removed = baseClips.keys.count { it !in curClips }
        var modified = 0
        for ((id, cur) in curClips) {
            val prev = baseClips[id] ?: continue
            val changed = prev.title != cur.title ||
                prev.startTimeMs != cur.startTimeMs ||
                prev.durationMs != cur.durationMs ||
                prev.isEnabled != cur.isEnabled ||
                prev.effects.size != cur.effects.size ||
                prev.speed != cur.speed ||
                prev.volume != cur.volume
            if (changed) modified++
        }
        val trackDelta = current.tracks.size - base.tracks.size
        val durationDelta = current.durationMs - base.durationMs
        val formatChanged = base.resolution != current.resolution ||
            base.frameRate != current.frameRate ||
            base.aspectRatio != current.aspectRatio

        val parts = mutableListOf<String>()
        if (added > 0) parts += "+$added clip(s)"
        if (removed > 0) parts += "-$removed clip(s)"
        if (modified > 0) parts += "$modified edited"
        if (trackDelta != 0) parts += "${if (trackDelta > 0) "+" else ""}$trackDelta track(s)"
        if (abs(durationDelta) >= 100L) parts += "${if (durationDelta > 0) "+" else ""}${durationDelta / 1000.0}s"
        if (formatChanged) parts += "format changed"
        val summary = if (parts.isEmpty()) "No structural changes" else parts.joinToString(" • ")

        return ProjectSnapshotDiff(
            addedClips = added,
            removedClips = removed,
            modifiedClips = modified,
            trackDelta = trackDelta,
            durationDeltaMs = durationDelta,
            formatChanged = formatChanged,
            summary = summary
        )
    }

    /**
     * Recommends an adaptive preview profile from selected resolution, fps, active FX count,
     * and optional device memory info.
     */
    fun recommendAdaptivePreview(
        resolution: ExportResolution,
        frameRate: FrameRate,
        activeEffectCount: Int,
        availableRamMb: Long = 4096L,
        isLowMemory: Boolean = false
    ): AdaptivePreviewProfile {
        val pixelsM = (resolution.width.toLong() * resolution.height.toLong()) / 1_000_000f
        val loadIndex = pixelsM * (frameRate.fps / 30f) * (1f + activeEffectCount * 0.10f)
        return when {
            isLowMemory || availableRamMb < 2200L || loadIndex >= 18f -> AdaptivePreviewProfile(
                label = "Battery / Safe Proxy (0.5x)",
                previewScale = 0.5f,
                recommendedResolution = ExportResolution.HD_720P,
                recommendedFps = FrameRate.FPS_30,
                cacheBudgetMb = 128,
                dropFramesWhenHeavy = true,
                rationale = "High pixel/FX load or tight RAM — use 720p/30fps proxy playback."
            )
            loadIndex >= 6f -> AdaptivePreviewProfile(
                label = "Balanced Adaptive (0.75x)",
                previewScale = 0.75f,
                recommendedResolution = ExportResolution.FHD_1080P,
                recommendedFps = if (frameRate.fps > 60) FrameRate.FPS_60 else frameRate,
                cacheBudgetMb = 256,
                dropFramesWhenHeavy = true,
                rationale = "Smooth scrubbing with adaptive half-res bursts on heavy FX."
            )
            else -> AdaptivePreviewProfile(
                label = "Full Quality Realtime (1.0x)",
                previewScale = 1.0f,
                recommendedResolution = resolution,
                recommendedFps = frameRate,
                cacheBudgetMb = 512,
                dropFramesWhenHeavy = false,
                rationale = "Project fits comfortably within realtime preview headroom."
            )
        }
    }

    fun adviseCodecEfficiency(codec: ExportCodec, bitrateMbps: Float, resolution: ExportResolution): CodecEfficiencyAdvice {
        val recommended = resolution.bitrateMbps
        return when (codec) {
            ExportCodec.H265 -> CodecEfficiencyAdvice(
                efficiencyLabel = "High Efficiency (HEVC)",
                estimatedReductionPct = 35,
                note = "Matches ${recommended.roundToInt()} Mbps H.264 quality at ~${(recommended * 0.65f).roundToInt()} Mbps."
            )
            ExportCodec.AV1 -> CodecEfficiencyAdvice(
                efficiencyLabel = "Maximum Compression (AV1)",
                estimatedReductionPct = 45,
                note = "Best size ratio for web; slower encode on older mobile chipsets."
            )
            ExportCodec.WEBM -> CodecEfficiencyAdvice(
                efficiencyLabel = "Web Optimized (VP9)",
                estimatedReductionPct = 30,
                note = "Compact browser delivery with strong shadow retention."
            )
            ExportCodec.PRORES -> CodecEfficiencyAdvice(
                efficiencyLabel = "Intermediate Master",
                estimatedReductionPct = 0,
                note = "Large files designed for external grading and post-production."
            )
            ExportCodec.TRANSPARENT -> CodecEfficiencyAdvice(
                efficiencyLabel = "Alpha Channel Master",
                estimatedReductionPct = 0,
                note = "Preserves transparency for compositing overlays."
            )
            ExportCodec.AUDIO_ONLY -> CodecEfficiencyAdvice(
                efficiencyLabel = "Audio Stream Only",
                estimatedReductionPct = 90,
                note = "Exports AAC audio track without video frames."
            )
            ExportCodec.GIF -> CodecEfficiencyAdvice(
                efficiencyLabel = "Looping Raster GIF",
                estimatedReductionPct = 0,
                note = "Keep duration short for compact sticker/loop file sizes."
            )
            ExportCodec.H264 -> {
                val pct = if (bitrateMbps > recommended * 1.4f) 0 else 15
                CodecEfficiencyAdvice(
                    efficiencyLabel = "Universal Compatibility",
                    estimatedReductionPct = pct,
                    note = if (bitrateMbps > recommended * 1.4f) {
                        "Bitrate is well above ${recommended.roundToInt()} Mbps target; consider H.265 to shrink size."
                    } else {
                        "Plays everywhere with reliable hardware acceleration."
                    }
                )
            }
        }
    }
}
