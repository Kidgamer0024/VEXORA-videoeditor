package com.kidgamer0022.VEXORA1.pro.model

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class WarningSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class ProjectDiagnosticWarning(
    val id: String,
    val title: String,
    val detail: String,
    val severity: WarningSeverity,
    val clipId: String? = null
)

data class DuplicateClipGroup(
    val key: String,
    val displayLabel: String,
    val clipIds: List<String>
)

data class ExportPerformanceEstimate(
    val estimatedSeconds: Int,
    val loadLabel: String,
    val estimatedSizeMb: Float,
    val activeEffectCount: Int
)

object ProjectDiagnostics {

    fun findDuplicateClips(project: Project): List<DuplicateClipGroup> {
        val allClips = project.tracks.flatMap { it.clips }
        val grouped = linkedMapOf<String, MutableList<ClipItem>>()
        allClips.forEach { clip ->
            val key = if (!clip.mediaUri.isNullOrBlank()) {
                "uri:${clip.mediaUri.trim().lowercase()}"
            } else {
                "meta:${clip.type.name}:${clip.title.trim().lowercase()}:${clip.durationMs}"
            }
            grouped.getOrPut(key) { mutableListOf() }.add(clip)
        }
        return grouped.entries
            .filter { it.value.size > 1 }
            .map { (key, clips) ->
                DuplicateClipGroup(
                    key = key,
                    displayLabel = clips.first().title.ifBlank { "Untitled Clip" },
                    clipIds = clips.map { it.id }
                )
            }
    }

    fun estimateEffectsLoadLabel(effects: List<VideoEffect>): String {
        val enabled = effects.filter { it.isEnabled }
        if (enabled.isEmpty()) return "Idle"
        val score = enabled.sumOf { fx ->
            when (fx.effectiveKernel) {
                EffectKernel.DEPTH_3D_EXTRUDE,
                EffectKernel.COPY_BACKGROUND,
                EffectKernel.KALEIDOSCOPE,
                EffectKernel.NEON_EDGES,
                EffectKernel.GLITCH_BLOCK -> 3
                EffectKernel.MOTION_BLUR,
                EffectKernel.CHROMATIC_ABERRATION,
                EffectKernel.GAUSSIAN_BLUR,
                EffectKernel.RADIAL_BLUR -> 2
                else -> 1
            }
        }
        return when {
            score <= 2 -> "Low"
            score <= 6 -> "Moderate"
            else -> "High"
        }
    }

    fun estimateExportPerformance(
        project: Project,
        resolution: ExportResolution,
        frameRate: FrameRate,
        bitrateMbps: Float
    ): ExportPerformanceEstimate {
        val durationSec = (project.durationMs / 1000f).coerceAtLeast(1f)
        val totalPixels = resolution.width.toLong() * resolution.height.toLong()
        val pixelFactor = (totalPixels.toFloat() / (1920f * 1080f)).coerceAtLeast(0.4f)
        val fpsFactor = (frameRate.fps / 30f).coerceAtLeast(0.5f)
        val enabledClips = project.tracks.flatMap { it.clips }.filter { it.isEnabled }
        val activeEffectCount = enabledClips.sumOf { clip -> clip.effects.count { it.isEnabled } }
        val fxFactor = 1f + (activeEffectCount * 0.14f).coerceAtMost(2.5f)
        val estimatedSeconds = ceil(durationSec * pixelFactor * fpsFactor * fxFactor * 0.45f).toInt().coerceAtLeast(1)
        val sizeMb = ((durationSec * bitrateMbps) / 8f).coerceAtLeast(0.1f)
        val loadScore = pixelFactor * fpsFactor * fxFactor
        val loadLabel = when {
            loadScore < 1.6f -> "Low"
            loadScore < 4.5f -> "Moderate"
            loadScore < 10f -> "High"
            else -> "Heavy"
        }
        return ExportPerformanceEstimate(
            estimatedSeconds = estimatedSeconds,
            loadLabel = loadLabel,
            estimatedSizeMb = sizeMb,
            activeEffectCount = activeEffectCount
        )
    }

    fun validateProjectWarnings(
        project: Project,
        resolution: ExportResolution = project.resolution,
        frameRate: FrameRate = project.frameRate
    ): List<ProjectDiagnosticWarning> {
        val warnings = mutableListOf<ProjectDiagnosticWarning>()
        val allClips = project.tracks.flatMap { it.clips }
        if (allClips.isEmpty()) {
            warnings += ProjectDiagnosticWarning(
                id = "empty_timeline",
                title = "Empty Timeline",
                detail = "Add at least one clip before exporting.",
                severity = WarningSeverity.CRITICAL
            )
            return warnings
        }

        val enabledClips = allClips.filter { it.isEnabled }
        if (enabledClips.isEmpty()) {
            warnings += ProjectDiagnosticWarning(
                id = "all_clips_disabled",
                title = "All Clips Bypassed",
                detail = "Every clip on the timeline is currently disabled.",
                severity = WarningSeverity.CRITICAL
            )
        }

        val audioTracks = project.tracks.filter { it.type == TrackType.AUDIO }
        val hasSoloTrack = project.tracks.any { it.isSolo }
        if (audioTracks.isNotEmpty() && audioTracks.all { it.isMuted } && !hasSoloTrack) {
            warnings += ProjectDiagnosticWarning(
                id = "all_audio_muted",
                title = "All Audio Muted",
                detail = "Audio tracks are muted; exported video will be silent.",
                severity = WarningSeverity.WARNING
            )
        }

        if (resolution == ExportResolution.UHD_8K) {
            warnings += ProjectDiagnosticWarning(
                id = "uhd_8k_load",
                title = "8K Hardware Demand",
                detail = "8K encoding requires high RAM and may fall back to 1080p on unsupported devices.",
                severity = WarningSeverity.WARNING
            )
        }

        if (frameRate.fps >= 120) {
            warnings += ProjectDiagnosticWarning(
                id = "high_fps_${frameRate.fps}",
                title = "High Frame Rate (${frameRate.fps} FPS)",
                detail = "Expect larger output files and longer encode time.",
                severity = WarningSeverity.INFO
            )
        }

        val totalEffects = enabledClips.sumOf { clip -> clip.effects.count { it.isEnabled } }
        if (totalEffects >= 8) {
            warnings += ProjectDiagnosticWarning(
                id = "heavy_fx_stack",
                title = "Heavy Effects Stack ($totalEffects FX)",
                detail = "Bypass unused effects to speed up preview and export.",
                severity = WarningSeverity.INFO
            )
        }

        val dupes = findDuplicateClips(project)
        if (dupes.isNotEmpty()) {
            val totalDupes = dupes.sumOf { max(0, it.clipIds.size - 1) }
            warnings += ProjectDiagnosticWarning(
                id = "duplicate_clips",
                title = "Duplicate Clips ($totalDupes)",
                detail = "Found ${dupes.size} repeated clip group(s) on the timeline.",
                severity = WarningSeverity.INFO
            )
        }

        val durationSec = (project.durationMs / 1000f).coerceAtLeast(1f)
        val estMb = ((durationSec * resolution.bitrateMbps) / 8f).roundToInt()
        if (estMb >= 500) {
            warnings += ProjectDiagnosticWarning(
                id = "large_file_size",
                title = "Large Output (~$estMb MB)",
                detail = "Ensure sufficient free storage before starting export.",
                severity = WarningSeverity.WARNING
            )
        }

        return warnings
    }
}
