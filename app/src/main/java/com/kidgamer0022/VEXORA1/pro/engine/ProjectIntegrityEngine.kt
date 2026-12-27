package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.VideoEffect
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.CRC32
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

enum class MemoryPressure(val label: String) {
    LOW("Low"),
    MODERATE("Moderate"),
    HIGH("High"),
    CRITICAL("Critical")
}

data class MemoryCacheEstimate(
    val decodedFrameBufferMb: Float,
    val effectTextureCacheMb: Float,
    val audioMixBufferMb: Float,
    val totalEstimatedMb: Float,
    val recommendedCacheCapMb: Int,
    val pressure: MemoryPressure,
    val advisory: String
)

enum class IntegritySeverity(val label: String) {
    INFO("Info"),
    WARNING("Warning"),
    ERROR("Error")
}

data class IntegrityIssue(
    val code: String,
    val severity: IntegritySeverity,
    val message: String,
    val fixHint: String,
    val clipId: String? = null,
    val trackId: String? = null
)

data class TimelineOverlapConflict(
    val trackId: String,
    val trackName: String,
    val firstClipId: String,
    val firstClipTitle: String,
    val secondClipId: String,
    val secondClipTitle: String,
    val overlapMs: Long
)

enum class ClipSortMode(val label: String) {
    START_TIME("Start Time"),
    DURATION_DESC("Longest First"),
    TITLE_ASC("Title A–Z"),
    TYPE("Clip Type"),
    EFFECT_COUNT_DESC("Most Effects")
}

data class BackupValidationReport(
    val isValid: Boolean,
    val schemaVersion: Int,
    val projectId: String?,
    val projectTitle: String?,
    val clipCount: Int,
    val trackCount: Int,
    val timestampMs: Long,
    val expectedCrc32Hex: String?,
    val actualCrc32Hex: String?,
    val project: Project? = null,
    val issues: List<String> = emptyList()
)

data class SeededEffectParams(
    val seed: Long,
    val intensity: Float,
    val speed: Float,
    val paramA: Float,
    val paramB: Float
)

/**
 * Pure-Kotlin engine providing deterministic project integrity auditing,
 * timeline overlap detection, smart clip sorting, memory/cache budget estimation,
 * CRC32-verified portable backup export/validation, and seeded effect randomization.
 */
object ProjectIntegrityEngine {

    const val BACKUP_FORMAT_TAG = "vexora.project.backup"
    const val BACKUP_SCHEMA_VERSION = 1

    fun estimateMemoryAndCache(
        project: Project,
        availableRamMb: Int = 2048
    ): MemoryCacheEstimate {
        val safeRam = availableRamMb.coerceAtLeast(256).toFloat()
        val width = project.resolution.width.toFloat()
        val height = project.resolution.height.toFloat()
        val bytesPerFrameMb = (width * height * 4f) / (1024f * 1024f)

        val allClips = project.tracks.flatMap { it.clips }
        val activeEffectCount = allClips.sumOf { clip -> clip.effects.count { it.isEnabled } }
        val videoLayerCount = allClips.count {
            it.isEnabled && (
                it.type == ClipType.VIDEO_SAMPLE ||
                    it.type == ClipType.MODEL_3D ||
                    it.type == ClipType.NESTED_COMP ||
                    it.type == ClipType.ADJUSTMENT
                )
        }.coerceAtLeast(1)
        val audioClipCount = allClips.count { it.type == ClipType.AUDIO && it.isEnabled }
        val maskCount = allClips.sumOf { it.masks.size }
        val keyframeCount = allClips.sumOf { clip -> clip.keyframeTracks.values.sumOf { it.keyframes.size } }

        // Ring buffer of 4–10 decoded frames depending on frame rate & layer count
        val ringFrames = when {
            project.frameRate.fps >= 120 -> 10f
            project.frameRate.fps >= 60 -> 6f
            else -> 4f
        }
        val frameBufferMb = bytesPerFrameMb * ringFrames * (1f + (videoLayerCount - 1).coerceAtMost(4) * 0.25f)

        // Shader/texture cache scaled by active FX, masks, and frame size
        val fxCacheMb = (activeEffectCount * 6.5f) + (maskCount * 4.0f) + (bytesPerFrameMb * 2f) + (keyframeCount * 0.02f)

        // Audio PCM float stereo mix buffer (48kHz * 4 bytes * 2 ch ≈ 0.366 MB/sec)
        val maxDurationSec = (project.durationMs / 1000f).coerceIn(1f, 3600f)
        val audioWindowSec = maxDurationSec.coerceAtMost(30f)
        val audioMixMb = (audioClipCount.coerceAtLeast(1) * audioWindowSec * 0.366f).coerceAtMost(192f)

        val totalMb = frameBufferMb + fxCacheMb + audioMixMb
        val utilization = totalMb / safeRam
        val pressure = when {
            utilization < 0.18f -> MemoryPressure.LOW
            utilization < 0.35f -> MemoryPressure.MODERATE
            utilization < 0.55f -> MemoryPressure.HIGH
            else -> MemoryPressure.CRITICAL
        }

        val recommendedCapMb = (safeRam * 0.30f).roundToInt().coerceIn(128, 2048)
        val advisory = when (pressure) {
            MemoryPressure.LOW -> "Headroom looks healthy for real-time playback."
            MemoryPressure.MODERATE -> "Enable proxy preview if stacking more effects."
            MemoryPressure.HIGH -> "High memory footprint — lower preview scale or disable unused FX."
            MemoryPressure.CRITICAL -> "Critical budget — drop preview resolution and clear cached layers."
        }

        return MemoryCacheEstimate(
            decodedFrameBufferMb = round1(frameBufferMb),
            effectTextureCacheMb = round1(fxCacheMb),
            audioMixBufferMb = round1(audioMixMb),
            totalEstimatedMb = round1(totalMb),
            recommendedCacheCapMb = recommendedCapMb,
            pressure = pressure,
            advisory = advisory
        )
    }

    fun detectTimelineOverlaps(project: Project): List<TimelineOverlapConflict> {
        val conflicts = mutableListOf<TimelineOverlapConflict>()
        project.tracks.forEach { track ->
            val sorted = track.clips
                .filter { it.durationMs > 0L }
                .sortedWith(compareBy<ClipItem> { it.startTimeMs }.thenBy { it.id })
            for (i in 0 until sorted.size - 1) {
                val current = sorted[i]
                val currentEnd = current.startTimeMs + current.durationMs
                for (j in i + 1 until sorted.size) {
                    val next = sorted[j]
                    if (next.startTimeMs >= currentEnd) break
                    val overlap = currentEnd - next.startTimeMs
                    if (overlap > 0L) {
                        conflicts.add(
                            TimelineOverlapConflict(
                                trackId = track.id,
                                trackName = track.name,
                                firstClipId = current.id,
                                firstClipTitle = current.title.ifBlank { "Untitled" },
                                secondClipId = next.id,
                                secondClipTitle = next.title.ifBlank { "Untitled" },
                                overlapMs = overlap
                            )
                        )
                    }
                }
            }
        }
        return conflicts
    }

    fun auditProjectIntegrity(project: Project): List<IntegrityIssue> {
        val issues = mutableListOf<IntegrityIssue>()
        val seenClipIds = mutableSetOf<String>()

        if (project.durationMs <= 0L) {
            issues.add(
                IntegrityIssue(
                    code = "PROJECT_INVALID_DURATION",
                    severity = IntegritySeverity.ERROR,
                    message = "Project duration is ${project.durationMs} ms.",
                    fixHint = "Set project duration to at least 1000 ms in Video Settings."
                )
            )
        }

        project.tracks.forEach { track ->
            track.clips.forEach { clip ->
                if (!seenClipIds.add(clip.id)) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_DUPLICATE_ID",
                            severity = IntegritySeverity.ERROR,
                            message = "Duplicate clip ID '${clip.id}' found on track '${track.name}'.",
                            fixHint = "Duplicate or re-import the clip to assign a unique ID.",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                if (clip.startTimeMs < 0L) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_NEGATIVE_START",
                            severity = IntegritySeverity.ERROR,
                            message = "'${clip.title}' starts before 0 ms (${clip.startTimeMs} ms).",
                            fixHint = "Move the clip forward onto or after 00:00.",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                if (clip.durationMs <= 0L) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_INVALID_DURATION",
                            severity = IntegritySeverity.ERROR,
                            message = "'${clip.title}' has non-positive duration (${clip.durationMs} ms).",
                            fixHint = "Trim the clip out-point or delete the empty segment.",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                if (!clip.speed.isFinite() || clip.speed <= 0f || clip.speed > 16f) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_INVALID_SPEED",
                            severity = IntegritySeverity.WARNING,
                            message = "'${clip.title}' has unusual playback speed (${clip.speed}x).",
                            fixHint = "Reset clip speed to 1.0x or a valid range (0.1x–16x).",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                if (!clip.volume.isFinite() || clip.volume < 0f || clip.volume > 4f) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_INVALID_VOLUME",
                            severity = IntegritySeverity.WARNING,
                            message = "'${clip.title}' has out-of-range volume (${clip.volume}).",
                            fixHint = "Normalize volume between 0.0 and 2.0.",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                val mediaRequired = clip.type == ClipType.VIDEO_SAMPLE || clip.type == ClipType.AUDIO
                if (mediaRequired && clip.mediaUri.isNullOrBlank() && clip.assetResId == null) {
                    issues.add(
                        IntegrityIssue(
                            code = "CLIP_MISSING_MEDIA_REF",
                            severity = IntegritySeverity.WARNING,
                            message = "'${clip.title}' has no linked media URI.",
                            fixHint = "Relink the clip source file from Asset Manager.",
                            clipId = clip.id,
                            trackId = track.id
                        )
                    )
                }

                clip.keyframeTracks.forEach { (prop, kfTrack) ->
                    val outOfBounds = kfTrack.keyframes.count { it.timeMs < 0L || (clip.durationMs > 0L && it.timeMs > clip.durationMs) }
                    if (outOfBounds > 0) {
                        issues.add(
                            IntegrityIssue(
                                code = "KEYFRAME_OUT_OF_BOUNDS",
                                severity = IntegritySeverity.INFO,
                                message = "'${clip.title}' has $outOfBounds keyframe(s) outside clip bounds on ${prop.name}.",
                                fixHint = "Open Keyframe Graph and pull stray keyframes inside clip duration.",
                                clipId = clip.id,
                                trackId = track.id
                            )
                        )
                    }
                }
            }
        }

        detectTimelineOverlaps(project).forEach { conflict ->
            issues.add(
                IntegrityIssue(
                    code = "TIMELINE_OVERLAP",
                    severity = IntegritySeverity.WARNING,
                    message = "Overlap on '${conflict.trackName}': '${conflict.firstClipTitle}' & '${conflict.secondClipTitle}' (${conflict.overlapMs} ms).",
                    fixHint = "Slide one clip or move it to an overlay track.",
                    clipId = conflict.secondClipId,
                    trackId = conflict.trackId
                )
            )
        }

        return issues.sortedByDescending { it.severity.ordinal }
    }

    fun smartSortClips(clips: List<ClipItem>, mode: ClipSortMode): List<ClipItem> {
        return when (mode) {
            ClipSortMode.START_TIME -> clips.sortedWith(compareBy<ClipItem> { it.startTimeMs }.thenBy { it.title.lowercase(Locale.US) })
            ClipSortMode.DURATION_DESC -> clips.sortedWith(compareByDescending<ClipItem> { it.durationMs }.thenBy { it.startTimeMs })
            ClipSortMode.TITLE_ASC -> clips.sortedWith(compareBy<ClipItem> { it.title.lowercase(Locale.US) }.thenBy { it.startTimeMs })
            ClipSortMode.TYPE -> clips.sortedWith(compareBy<ClipItem> { it.type.name }.thenBy { it.startTimeMs })
            ClipSortMode.EFFECT_COUNT_DESC -> clips.sortedWith(
                compareByDescending<ClipItem> { clip -> clip.effects.count { it.isEnabled } }
                    .thenBy { it.startTimeMs }
            )
        }
    }

    fun computeCrc32Hex(text: String): String {
        val crc = CRC32()
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        crc.update(bytes, 0, bytes.size)
        return String.format(Locale.US, "%08X", crc.value)
    }

    fun exportVerifiedBackupJson(
        project: Project,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val payload = ProjectJsonCodec.encode(project)
        val crcHex = computeCrc32Hex(payload)
        val wrapper = JSONObject().apply {
            put("format", BACKUP_FORMAT_TAG)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("timestampMs", timestampMs)
            put("projectId", project.id)
            put("projectTitle", project.title)
            put("trackCount", project.tracks.size)
            put("clipCount", project.tracks.sumOf { it.clips.size })
            put("crc32Hex", crcHex)
            put("payload", payload)
        }
        return wrapper.toString(2)
    }

    fun validateAndParseBackupJson(raw: String): BackupValidationReport {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return BackupValidationReport(
                isValid = false,
                schemaVersion = 0,
                projectId = null,
                projectTitle = null,
                clipCount = 0,
                trackCount = 0,
                timestampMs = 0L,
                expectedCrc32Hex = null,
                actualCrc32Hex = null,
                issues = listOf("Backup file is empty.")
            )
        }

        val issues = mutableListOf<String>()
        return try {
            val root = JSONObject(trimmed)
            val format = root.optString("format", "")
            val schemaVersion = root.optInt("schemaVersion", 0)
            val timestampMs = root.optLong("timestampMs", 0L)
            val projectId = root.optString("projectId", "").ifBlank { null }
            val projectTitle = root.optString("projectTitle", "").ifBlank { null }
            val clipCount = max(0, root.optInt("clipCount", 0))
            val trackCount = max(0, root.optInt("trackCount", 0))
            val expectedCrc = root.optString("crc32Hex", "").uppercase(Locale.US).ifBlank { null }
            val payload = root.optString("payload", "")

            if (format != BACKUP_FORMAT_TAG) {
                issues.add("Unrecognized backup format tag '$format'.")
            }
            if (schemaVersion != BACKUP_SCHEMA_VERSION) {
                issues.add("Unsupported schema version $schemaVersion (expected $BACKUP_SCHEMA_VERSION).")
            }
            if (payload.isBlank()) {
                issues.add("Missing serialized project payload.")
            }

            val actualCrc = if (payload.isNotBlank()) computeCrc32Hex(payload) else null
            if (expectedCrc == null) {
                issues.add("Missing CRC32 integrity checksum.")
            } else if (actualCrc != expectedCrc) {
                issues.add("Checksum mismatch (expected $expectedCrc, got ${actualCrc ?: "none"}). File may be tampered or corrupted.")
            }

            val parsedProject = if (payload.isNotBlank() && actualCrc == expectedCrc) {
                ProjectJsonCodec.decode(payload).also { decoded ->
                    if (decoded == null) {
                        issues.add("Project payload could not be decoded into a valid timeline.")
                    }
                }
            } else {
                null
            }

            BackupValidationReport(
                isValid = issues.isEmpty() && parsedProject != null,
                schemaVersion = schemaVersion,
                projectId = projectId ?: parsedProject?.id,
                projectTitle = projectTitle ?: parsedProject?.title,
                clipCount = parsedProject?.tracks?.sumOf { it.clips.size } ?: clipCount,
                trackCount = parsedProject?.tracks?.size ?: trackCount,
                timestampMs = timestampMs,
                expectedCrc32Hex = expectedCrc,
                actualCrc32Hex = actualCrc,
                project = parsedProject,
                issues = issues
            )
        } catch (e: Exception) {
            BackupValidationReport(
                isValid = false,
                schemaVersion = 0,
                projectId = null,
                projectTitle = null,
                clipCount = 0,
                trackCount = 0,
                timestampMs = 0L,
                expectedCrc32Hex = null,
                actualCrc32Hex = null,
                issues = listOf("Invalid JSON structure: ${e.message ?: "parse error"}")
            )
        }
    }

    /**
     * Generates repeatable, deterministic parameter variations for an effect based on [seed]
     * combined with the effect's stable ID hash so two runs with the same seed match exactly.
     */
    fun randomizeEffectDeterministic(effect: VideoEffect, seed: Long): VideoEffect {
        val params = computeSeededEffectParams(effect.id, seed)
        return effect.copy(
            intensity = params.intensity,
            speed = params.speed,
            paramA = params.paramA,
            paramB = params.paramB
        )
    }

    fun computeSeededEffectParams(effectId: String, seed: Long): SeededEffectParams {
        val mixedSeed = seed xor (effectId.hashCode().toLong() * 0x9E3779B97F4A7C15UL.toLong())
        val rng = Random(mixedSeed)
        val intensity = (0.35f + rng.nextFloat() * 0.60f).coerceIn(0f, 1f)
        val speed = (0.4f + rng.nextFloat() * 2.0f).coerceIn(0.1f, 3f)
        val paramA = rng.nextFloat().coerceIn(0.1f, 0.95f)
        val paramB = rng.nextFloat().coerceIn(0.1f, 0.95f)
        return SeededEffectParams(
            seed = seed,
            intensity = intensity,
            speed = speed,
            paramA = paramA,
            paramB = paramB
        )
    }

    private fun round1(value: Float): Float = (value * 10f).roundToInt() / 10f
}
