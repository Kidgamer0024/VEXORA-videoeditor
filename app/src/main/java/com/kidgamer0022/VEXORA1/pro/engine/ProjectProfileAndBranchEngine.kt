package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.model.AspectRatio
import com.kidgamer0022.VEXORA1.pro.model.ExportResolution
import com.kidgamer0022.VEXORA1.pro.model.FrameRate
import com.kidgamer0022.VEXORA1.pro.model.Project
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class ProjectSpecProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val resolution: ExportResolution,
    val frameRate: FrameRate,
    val aspectRatio: AspectRatio,
    val useProxies: Boolean = false,
    val isBuiltIn: Boolean = false
)

data class ProjectBranchRecord(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val projectId: String,
    val createdAtMs: Long,
    val crc32Hex: String,
    val payloadJson: String,
    val trackCount: Int,
    val clipCount: Int,
    val durationMs: Long,
    val isLocked: Boolean = false
)

data class ProjectBranchDiff(
    val branchName: String,
    val trackDelta: Int,
    val clipDelta: Int,
    val effectDelta: Int,
    val durationDeltaMs: Long,
    val specChanged: Boolean,
    val summary: String
)

data class ProjectMetadataRecord(
    val author: String = "",
    val client: String = "",
    val copyrightNotice: String = "",
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val updatedAtMs: Long = 0L
) {
    fun formatSummary(projectTitle: String): String = buildString {
        appendLine("Project: $projectTitle")
        if (author.isNotBlank()) appendLine("Author: $author")
        if (client.isNotBlank()) appendLine("Client: $client")
        if (copyrightNotice.isNotBlank()) appendLine("Copyright: $copyrightNotice")
        if (tags.isNotEmpty()) appendLine("Tags: ${tags.joinToString(", ")}")
        if (notes.isNotBlank()) appendLine("Notes: $notes")
    }.trimEnd()
}

data class RecoveryCheckpoint(
    val projectId: String,
    val projectTitle: String,
    val savedAtMs: Long,
    val reason: String,
    val crc32Hex: String,
    val payloadJson: String,
    val clipCount: Int,
    val trackCount: Int
)

/**
 * Pure-Kotlin engine implementing core Categories 1-10 & 280 capabilities:
 * reusable project spec profiles, lossless project branching/diff/merge,
 * project metadata management, and CRC32-verified crash-session recovery checkpoints.
 */
object ProjectProfileAndBranchEngine {

    const val MAX_BRANCHES_PER_PROJECT = 12
    const val MAX_PROFILES = 24

    fun builtInProfiles(): List<ProjectSpecProfile> = listOf(
        ProjectSpecProfile(
            id = "profile_reels_9_16_60",
            name = "Reels / Shorts 1080p 60",
            resolution = ExportResolution.FHD_1080P,
            frameRate = FrameRate.FPS_60,
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            useProxies = false,
            isBuiltIn = true
        ),
        ProjectSpecProfile(
            id = "profile_yt_4k_30",
            name = "YouTube 4K 30",
            resolution = ExportResolution.UHD_4K,
            frameRate = FrameRate.FPS_30,
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            useProxies = true,
            isBuiltIn = true
        ),
        ProjectSpecProfile(
            id = "profile_yt_1080_60",
            name = "YouTube 1080p 60",
            resolution = ExportResolution.FHD_1080P,
            frameRate = FrameRate.FPS_60,
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            useProxies = false,
            isBuiltIn = true
        ),
        ProjectSpecProfile(
            id = "profile_cinema_24",
            name = "Cinema 16:9 24",
            resolution = ExportResolution.FHD_1080P,
            frameRate = FrameRate.FPS_24,
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            useProxies = false,
            isBuiltIn = true
        ),
        ProjectSpecProfile(
            id = "profile_draft_720p",
            name = "Low-RAM Draft 720p",
            resolution = ExportResolution.HD_720P,
            frameRate = FrameRate.FPS_30,
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            useProxies = true,
            isBuiltIn = true
        )
    )

    fun createBranch(
        branches: List<ProjectBranchRecord>,
        project: Project,
        name: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<ProjectBranchRecord>, ProjectBranchRecord> {
        val cleanName = name.trim().ifBlank { "Branch ${branches.size + 1}" }
        val payload = ProjectJsonCodec.encode(project)
        val crc = ProjectIntegrityEngine.computeCrc32Hex(payload)
        val record = ProjectBranchRecord(
            name = cleanName,
            projectId = project.id,
            createdAtMs = nowMs,
            crc32Hex = crc,
            payloadJson = payload,
            trackCount = project.tracks.size,
            clipCount = project.tracks.sumOf { it.clips.size },
            durationMs = project.durationMs
        )
        val updated = (listOf(record) + branches).take(MAX_BRANCHES_PER_PROJECT)
        return updated to record
    }

    fun decodeBranchProject(branch: ProjectBranchRecord): Project? {
        if (branch.payloadJson.isBlank()) return null
        val actualCrc = ProjectIntegrityEngine.computeCrc32Hex(branch.payloadJson)
        if (!actualCrc.equals(branch.crc32Hex, ignoreCase = true)) return null
        return ProjectJsonCodec.decode(branch.payloadJson)
    }

    fun computeDiff(current: Project, branch: ProjectBranchRecord): ProjectBranchDiff? {
        val branchProj = decodeBranchProject(branch) ?: return null
        val curClips = current.tracks.sumOf { it.clips.size }
        val brClips = branchProj.tracks.sumOf { it.clips.size }
        val curFx = current.tracks.flatMap { it.clips }.sumOf { c -> c.effects.count { it.isEnabled } }
        val brFx = branchProj.tracks.flatMap { it.clips }.sumOf { c -> c.effects.count { it.isEnabled } }
        val trackDelta = branchProj.tracks.size - current.tracks.size
        val clipDelta = brClips - curClips
        val effectDelta = brFx - curFx
        val durDelta = branchProj.durationMs - current.durationMs
        val specChanged = branchProj.resolution != current.resolution ||
            branchProj.frameRate != current.frameRate ||
            branchProj.aspectRatio != current.aspectRatio

        val parts = mutableListOf<String>()
        if (trackDelta != 0) parts.add("${signed(trackDelta)} track(s)")
        if (clipDelta != 0) parts.add("${signed(clipDelta)} clip(s)")
        if (effectDelta != 0) parts.add("${signed(effectDelta)} FX")
        if (durDelta != 0L) parts.add("${signedMs(durDelta)}")
        if (specChanged) parts.add("spec differs")
        val summary = if (parts.isEmpty()) "Matches current project" else parts.joinToString(" • ")

        return ProjectBranchDiff(
            branchName = branch.name,
            trackDelta = trackDelta,
            clipDelta = clipDelta,
            effectDelta = effectDelta,
            durationDeltaMs = durDelta,
            specChanged = specChanged,
            summary = summary
        )
    }

    /**
     * Non-destructively merges tracks from [branch] whose IDs are not already present in [current],
     * plus any missing timeline markers, keeping current edits intact.
     */
    fun mergeMissingFromBranch(current: Project, branch: ProjectBranchRecord): Pair<Project, Int>? {
        val branchProj = decodeBranchProject(branch) ?: return null
        val existingTrackIds = current.tracks.map { it.id }.toSet()
        val missingTracks = branchProj.tracks.filterNot { it.id in existingTrackIds }
        val existingMarkerIds = current.markers.map { it.id }.toSet()
        val missingMarkers = branchProj.markers.filterNot { it.id in existingMarkerIds }
        val addedCount = missingTracks.size + missingMarkers.size
        if (addedCount == 0) return current to 0

        val mergedProject = current.copy(
            tracks = current.tracks + missingTracks,
            markers = current.markers + missingMarkers
        )
        return mergedProject to addedCount
    }

    fun renameBranch(branches: List<ProjectBranchRecord>, branchId: String, newName: String): List<ProjectBranchRecord> =
        branches.map {
            if (it.id == branchId && !it.isLocked) it.copy(name = newName.trim().ifBlank { it.name }) else it
        }

    fun toggleBranchLock(branches: List<ProjectBranchRecord>, branchId: String): List<ProjectBranchRecord> =
        branches.map { if (it.id == branchId) it.copy(isLocked = !it.isLocked) else it }

    fun deleteBranch(branches: List<ProjectBranchRecord>, branchId: String): Pair<List<ProjectBranchRecord>, Boolean> {
        val target = branches.firstOrNull { it.id == branchId } ?: return branches to false
        if (target.isLocked) return branches to false
        return branches.filterNot { it.id == branchId } to true
    }

    fun buildRecoveryCheckpoint(
        project: Project,
        reason: String = "Manual checkpoint",
        nowMs: Long = System.currentTimeMillis()
    ): RecoveryCheckpoint {
        val payload = ProjectJsonCodec.encode(project)
        val crc = ProjectIntegrityEngine.computeCrc32Hex(payload)
        return RecoveryCheckpoint(
            projectId = project.id,
            projectTitle = project.title.ifBlank { "Untitled" },
            savedAtMs = nowMs,
            reason = reason.trim().ifBlank { "Checkpoint" },
            crc32Hex = crc,
            payloadJson = payload,
            clipCount = project.tracks.sumOf { it.clips.size },
            trackCount = project.tracks.size
        )
    }

    fun restoreFromCheckpoint(checkpoint: RecoveryCheckpoint): Project? {
        if (checkpoint.payloadJson.isBlank()) return null
        val actual = ProjectIntegrityEngine.computeCrc32Hex(checkpoint.payloadJson)
        if (!actual.equals(checkpoint.crc32Hex, ignoreCase = true)) return null
        return ProjectJsonCodec.decode(checkpoint.payloadJson)
    }

    fun parseTags(raw: String): List<String> =
        raw.split(',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
            .take(15)

    // JSON codecs for local persistence
    fun encodeProfilesJson(profiles: List<ProjectSpecProfile>): String {
        val arr = JSONArray()
        profiles.filterNot { it.isBuiltIn }.take(MAX_PROFILES).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("resolution", p.resolution.name)
                    put("frameRate", p.frameRate.name)
                    put("aspectRatio", p.aspectRatio.name)
                    put("useProxies", p.useProxies)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCustomProfilesJson(raw: String): List<ProjectSpecProfile> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val res = runCatching { ExportResolution.valueOf(obj.optString("resolution")) }.getOrNull() ?: continue
                    val fps = runCatching { FrameRate.valueOf(obj.optString("frameRate")) }.getOrNull() ?: continue
                    val ratio = runCatching { AspectRatio.valueOf(obj.optString("aspectRatio")) }.getOrNull() ?: continue
                    val name = obj.optString("name", "").ifBlank { continue }
                    add(
                        ProjectSpecProfile(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = name,
                            resolution = res,
                            frameRate = fps,
                            aspectRatio = ratio,
                            useProxies = obj.optBoolean("useProxies", false),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeBranchesJson(branches: List<ProjectBranchRecord>): String {
        val arr = JSONArray()
        branches.take(MAX_BRANCHES_PER_PROJECT).forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("projectId", b.projectId)
                    put("createdAtMs", b.createdAtMs)
                    put("crc32Hex", b.crc32Hex)
                    put("payloadJson", b.payloadJson)
                    put("trackCount", b.trackCount)
                    put("clipCount", b.clipCount)
                    put("durationMs", b.durationMs)
                    put("isLocked", b.isLocked)
                }
            )
        }
        return arr.toString()
    }

    fun decodeBranchesJson(raw: String): List<ProjectBranchRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val payload = obj.optString("payloadJson", "").ifBlank { continue }
                    val crc = obj.optString("crc32Hex", "").ifBlank { continue }
                    add(
                        ProjectBranchRecord(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", "Branch"),
                            projectId = obj.optString("projectId", ""),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            crc32Hex = crc,
                            payloadJson = payload,
                            trackCount = obj.optInt("trackCount", 0),
                            clipCount = obj.optInt("clipCount", 0),
                            durationMs = obj.optLong("durationMs", 0L),
                            isLocked = obj.optBoolean("isLocked", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMetadataJson(meta: ProjectMetadataRecord): String =
        JSONObject().apply {
            put("author", meta.author)
            put("client", meta.client)
            put("copyrightNotice", meta.copyrightNotice)
            put("notes", meta.notes)
            put("updatedAtMs", meta.updatedAtMs)
            val tagsArr = JSONArray()
            meta.tags.forEach { tagsArr.put(it) }
            put("tags", tagsArr)
        }.toString()

    fun decodeMetadataJson(raw: String): ProjectMetadataRecord {
        if (raw.isBlank()) return ProjectMetadataRecord()
        return runCatching {
            val obj = JSONObject(raw)
            val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
            val tags = buildList {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(i, "").trim()
                    if (t.isNotEmpty()) add(t)
                }
            }
            ProjectMetadataRecord(
                author = obj.optString("author", ""),
                client = obj.optString("client", ""),
                copyrightNotice = obj.optString("copyrightNotice", ""),
                tags = tags,
                notes = obj.optString("notes", ""),
                updatedAtMs = obj.optLong("updatedAtMs", 0L)
            )
        }.getOrDefault(ProjectMetadataRecord())
    }

    fun encodeCheckpointJson(checkpoint: RecoveryCheckpoint): String =
        JSONObject().apply {
            put("projectId", checkpoint.projectId)
            put("projectTitle", checkpoint.projectTitle)
            put("savedAtMs", checkpoint.savedAtMs)
            put("reason", checkpoint.reason)
            put("crc32Hex", checkpoint.crc32Hex)
            put("payloadJson", checkpoint.payloadJson)
            put("clipCount", checkpoint.clipCount)
            put("trackCount", checkpoint.trackCount)
        }.toString()

    fun decodeCheckpointJson(raw: String): RecoveryCheckpoint? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val payload = obj.optString("payloadJson", "").ifBlank { return@runCatching null }
            val crc = obj.optString("crc32Hex", "").ifBlank { return@runCatching null }
            RecoveryCheckpoint(
                projectId = obj.optString("projectId", ""),
                projectTitle = obj.optString("projectTitle", "Untitled"),
                savedAtMs = obj.optLong("savedAtMs", 0L),
                reason = obj.optString("reason", "Checkpoint"),
                crc32Hex = crc,
                payloadJson = payload,
                clipCount = obj.optInt("clipCount", 0),
                trackCount = obj.optInt("trackCount", 0)
            )
        }.getOrDefault(null)
    }

    private fun signed(n: Int): String = if (n > 0) "+$n" else "$n"
    private fun signedMs(ms: Long): String {
        val sec = ms / 1000.0
        val sign = if (ms > 0) "+" else ""
        return String.format(Locale.US, "%s%.1fs", sign, sec)
    }
}
