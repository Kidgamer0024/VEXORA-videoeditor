package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.model.Project
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticEnvironment(
    val appVersionName: String,
    val appVersionCode: Int,
    val androidSdkInt: Int,
    val deviceLabel: String,
    val availableRamMb: Int,
    val cpuCores: Int,
    val previewScale: String,
    val useProxies: Boolean,
    val hardwareAccel: Boolean,
    val magneticSnap: Boolean
)

data class DiagnosticBundle(
    val format: String = BUNDLE_FORMAT_TAG,
    val schemaVersion: Int = BUNDLE_SCHEMA_VERSION,
    val timestampMs: Long,
    val environment: DiagnosticEnvironment,
    val projectId: String,
    val projectTitle: String,
    val resolutionLabel: String,
    val fps: Int,
    val durationMs: Long,
    val farthestClipEndMs: Long,
    val isDurationCustom: Boolean,
    val trackCount: Int,
    val clipCount: Int,
    val activeEffectCount: Int,
    val keyframeCount: Int,
    val memoryEstimate: MemoryCacheEstimate,
    val issues: List<IntegrityIssue>,
    val overlapCount: Int
) {
    fun formatReadableReport(): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMs))
        val errorCount = issues.count { it.severity == IntegritySeverity.ERROR }
        val warningCount = issues.count { it.severity == IntegritySeverity.WARNING }
        return buildString {
            appendLine("VEXORA Diagnostics Report (v${environment.appVersionName} / #${environment.appVersionCode})")
            appendLine("Captured: $dateStr")
            appendLine()
            appendLine("Environment")
            appendLine("- Device: ${environment.deviceLabel} (API ${environment.androidSdkInt})")
            appendLine("- RAM: ${environment.availableRamMb} MB | CPU cores: ${environment.cpuCores}")
            appendLine("- Preview: ${environment.previewScale} | Proxies: ${if (environment.useProxies) "On" else "Off"} | GPU: ${if (environment.hardwareAccel) "On" else "Off"} | Snap: ${if (environment.magneticSnap) "On" else "Off"}")
            appendLine()
            appendLine("Project")
            appendLine("- Title: $projectTitle ($projectId)")
            appendLine("- Spec: $resolutionLabel @ ${fps} fps")
            appendLine("- End: ${durationMs} ms (farthest clip: ${farthestClipEndMs} ms, custom=$isDurationCustom)")
            appendLine("- Timeline: $trackCount track(s), $clipCount clip(s), $activeEffectCount active FX, $keyframeCount keyframe(s)")
            appendLine()
            appendLine("Memory Budget")
            appendLine("- Total est.: ${memoryEstimate.totalEstimatedMb} MB (${memoryEstimate.pressure.label})")
            appendLine("- Frames: ${memoryEstimate.decodedFrameBufferMb} MB | FX: ${memoryEstimate.effectTextureCacheMb} MB | Audio: ${memoryEstimate.audioMixBufferMb} MB")
            appendLine("- Advisory: ${memoryEstimate.advisory}")
            appendLine()
            appendLine("Integrity")
            appendLine("- Errors: $errorCount | Warnings: $warningCount | Overlaps: $overlapCount")
            issues.take(6).forEach { issue ->
                appendLine("  * [${issue.severity.label}] ${issue.code}: ${issue.message}")
            }
        }.trimEnd()
    }

    fun toVerifiedJson(): String {
        val payloadObj = JSONObject().apply {
            put("timestampMs", timestampMs)
            put(
                "environment",
                JSONObject().apply {
                    put("appVersionName", environment.appVersionName)
                    put("appVersionCode", environment.appVersionCode)
                    put("androidSdkInt", environment.androidSdkInt)
                    put("deviceLabel", environment.deviceLabel)
                    put("availableRamMb", environment.availableRamMb)
                    put("cpuCores", environment.cpuCores)
                    put("previewScale", environment.previewScale)
                    put("useProxies", environment.useProxies)
                    put("hardwareAccel", environment.hardwareAccel)
                    put("magneticSnap", environment.magneticSnap)
                }
            )
            put(
                "project",
                JSONObject().apply {
                    put("id", projectId)
                    put("title", projectTitle)
                    put("resolution", resolutionLabel)
                    put("fps", fps)
                    put("durationMs", durationMs)
                    put("farthestClipEndMs", farthestClipEndMs)
                    put("isDurationCustom", isDurationCustom)
                    put("trackCount", trackCount)
                    put("clipCount", clipCount)
                    put("activeEffectCount", activeEffectCount)
                    put("keyframeCount", keyframeCount)
                }
            )
            put(
                "memory",
                JSONObject().apply {
                    put("totalEstimatedMb", memoryEstimate.totalEstimatedMb.toDouble())
                    put("decodedFrameBufferMb", memoryEstimate.decodedFrameBufferMb.toDouble())
                    put("effectTextureCacheMb", memoryEstimate.effectTextureCacheMb.toDouble())
                    put("audioMixBufferMb", memoryEstimate.audioMixBufferMb.toDouble())
                    put("recommendedCacheCapMb", memoryEstimate.recommendedCacheCapMb)
                    put("pressure", memoryEstimate.pressure.name)
                    put("advisory", memoryEstimate.advisory)
                }
            )
            put("overlapCount", overlapCount)
            val issuesArr = JSONArray()
            issues.forEach { issue ->
                issuesArr.put(
                    JSONObject().apply {
                        put("code", issue.code)
                        put("severity", issue.severity.name)
                        put("message", issue.message)
                        put("fixHint", issue.fixHint)
                    }
                )
            }
            put("issues", issuesArr)
        }
        val payloadString = payloadObj.toString()
        val crcHex = ProjectIntegrityEngine.computeCrc32Hex(payloadString)
        return JSONObject().apply {
            put("format", format)
            put("schemaVersion", schemaVersion)
            put("crc32Hex", crcHex)
            put("payload", payloadString)
        }.toString(2)
    }

    companion object {
        const val BUNDLE_FORMAT_TAG = "vexora.diagnostics.bundle"
        const val BUNDLE_SCHEMA_VERSION = 1
    }
}

object DiagnosticBundleEngine {

    fun buildBundle(
        project: Project,
        environment: DiagnosticEnvironment,
        timestampMs: Long = System.currentTimeMillis()
    ): DiagnosticBundle {
        val allClips = project.tracks.flatMap { it.clips }
        val mem = ProjectIntegrityEngine.estimateMemoryAndCache(project, environment.availableRamMb)
        val issues = ProjectIntegrityEngine.auditProjectIntegrity(project)
        val overlaps = ProjectIntegrityEngine.detectTimelineOverlaps(project)
        return DiagnosticBundle(
            timestampMs = timestampMs,
            environment = environment,
            projectId = project.id,
            projectTitle = project.title.ifBlank { "Untitled" },
            resolutionLabel = "${project.resolution.width}x${project.resolution.height}",
            fps = project.frameRate.fps,
            durationMs = project.durationMs,
            farthestClipEndMs = project.farthestClipEndMs(),
            isDurationCustom = project.isDurationCustom,
            trackCount = project.tracks.size,
            clipCount = allClips.size,
            activeEffectCount = allClips.sumOf { clip -> clip.effects.count { it.isEnabled } },
            keyframeCount = allClips.sumOf { clip -> clip.keyframeTracks.values.sumOf { it.keyframes.size } },
            memoryEstimate = mem,
            issues = issues,
            overlapCount = overlaps.size
        )
    }

    fun verifyBundleJson(raw: String): Boolean {
        if (raw.isBlank()) return false
        return runCatching {
            val root = JSONObject(raw)
            val format = root.optString("format", "")
            val schema = root.optInt("schemaVersion", 0)
            val expectedCrc = root.optString("crc32Hex", "").uppercase(Locale.US)
            val payload = root.optString("payload", "")
            if (format != DiagnosticBundle.BUNDLE_FORMAT_TAG || schema != DiagnosticBundle.BUNDLE_SCHEMA_VERSION) {
                return@runCatching false
            }
            if (expectedCrc.isBlank() || payload.isBlank()) return@runCatching false
            ProjectIntegrityEngine.computeCrc32Hex(payload) == expectedCrc
        }.getOrDefault(false)
    }
}
