package com.kidgamer0022.VEXORA1.pro.engine

import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipType
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.TextConfig
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.model.TrackType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SubtitleCue(
    val index: Int,
    val clipId: String,
    val trackId: String,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val charsPerSecond: Float,
    val maxLineLength: Int,
    val hasOverlapWarning: Boolean = false,
    val hasSpeedWarning: Boolean = false,
    val hasLineLengthWarning: Boolean = false
)

data class ParsedSrtCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String
)

enum class QaCheckStatus(val label: String) {
    PASS("Pass"),
    WARN("Warn"),
    FAIL("Fail")
}

data class DeliveryQaCheckItem(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val status: QaCheckStatus
)

data class DeliveryQaReport(
    val readinessScore: Int,
    val passCount: Int,
    val warnCount: Int,
    val failCount: Int,
    val checks: List<DeliveryQaCheckItem>,
    val dependencySummary: ProjectDependencySummary
)

data class PortablePackageValidationResult(
    val isValid: Boolean,
    val project: Project?,
    val packageTitle: String?,
    val createdAtMs: Long,
    val assetCount: Int,
    val markerCount: Int,
    val subtitleCueCount: Int,
    val expectedCrc32Hex: String?,
    val actualCrc32Hex: String?,
    val issues: List<String>
)

/**
 * Pure-Kotlin engine for Subtitles/Captions (.SRT & .VTT authoring, CPS & overlap audit, shift),
 * Pre-Export Delivery QA Validation, Asset Dependency Summaries, and Portable Interchange Packages.
 */
object DeliveryQaAndSubtitleEngine {

    const val PACKAGE_FORMAT_TAG = "vexora.portable.package"
    const val PACKAGE_SCHEMA_VERSION = 1

    private val srtTimestampRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )

    fun extractSubtitleCues(
        project: Project,
        maxCps: Float = 20f,
        maxCharsPerLine: Int = 42
    ): List<SubtitleCue> {
        val rawPairs = mutableListOf<Pair<String, ClipItem>>()
        project.tracks.forEach { track ->
            track.clips.filter { it.type == ClipType.TEXT && it.isEnabled }.forEach { clip ->
                rawPairs.add(track.id to clip)
            }
        }
        val sorted = rawPairs.sortedWith(compareBy<Pair<String, ClipItem>> { it.second.startTimeMs }.thenBy { it.second.id })
        val result = mutableListOf<SubtitleCue>()
        sorted.forEachIndexed { idx, (trackId, clip) ->
            val rawText = (clip.textConfig?.text ?: clip.title).trim()
            val durationSec = (clip.durationMs / 1000f).coerceAtLeast(0.1f)
            val charCount = rawText.replace("\n", " ").length
            val cps = ((charCount / durationSec) * 10f).roundToInt() / 10f
            val longestLine = rawText.lines().maxOfOrNull { it.length } ?: 0
            val overlapsPrev = idx > 0 && clip.startTimeMs < sorted[idx - 1].second.endTimeMs
            val overlapsNext = idx < sorted.lastIndex && clip.endTimeMs > sorted[idx + 1].second.startTimeMs

            result.add(
                SubtitleCue(
                    index = idx + 1,
                    clipId = clip.id,
                    trackId = trackId,
                    startMs = clip.startTimeMs,
                    endMs = clip.endTimeMs,
                    text = rawText,
                    charsPerSecond = cps,
                    maxLineLength = longestLine,
                    hasOverlapWarning = overlapsPrev || overlapsNext,
                    hasSpeedWarning = cps > maxCps || clip.durationMs < 600L,
                    hasLineLengthWarning = longestLine > maxCharsPerLine
                )
            )
        }
        return result
    }

    fun exportSrt(cues: List<SubtitleCue>): String {
        if (cues.isEmpty()) return ""
        return cues.joinToString("\n\n") { cue ->
            val num = cue.index
            val start = formatSrtTime(cue.startMs)
            val end = formatSrtTime(max(cue.startMs + 100L, cue.endMs))
            "$num\n$start --> $end\n${cue.text.ifBlank { "..." }}"
        } + "\n"
    }

    fun exportWebVtt(cues: List<SubtitleCue>): String {
        val body = if (cues.isEmpty()) "" else cues.joinToString("\n\n") { cue ->
            val start = formatVttTime(cue.startMs)
            val end = formatVttTime(max(cue.startMs + 100L, cue.endMs))
            "${cue.index}\n$start --> $end\n${cue.text.ifBlank { "..." }}"
        } + "\n"
        return "WEBVTT\n\n$body"
    }

    fun parseSrtToCues(srtText: String): List<ParsedSrtCue> {
        val normalized = srtText
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
        if (normalized.isEmpty()) return emptyList()

        val blocks = normalized.split(Regex("\n{2,}"))
        val cues = mutableListOf<ParsedSrtCue>()
        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotEmpty() || false }
            if (lines.isEmpty()) return@forEachIndexed
            val timingLineIdx = lines.indexOfFirst { srtTimestampRegex.containsMatchIn(it) }
            if (timingLineIdx < 0) return@forEachIndexed
            val match = srtTimestampRegex.find(lines[timingLineIdx]) ?: return@forEachIndexed
            val g = match.groupValues
            val startMs = hmsToMs(g[1].toLong(), g[2].toLong(), g[3].toLong(), g[4].toLong())
            val endMs = hmsToMs(g[5].toLong(), g[6].toLong(), g[7].toLong(), g[8].toLong())
            if (endMs <= startMs) return@forEachIndexed
            val textLines = lines.drop(timingLineIdx + 1).map { it.trim() }.filter { it.isNotEmpty() }
            if (textLines.isEmpty()) return@forEachIndexed
            val indexNum = lines.take(timingLineIdx).firstOrNull()?.trim()?.toIntOrNull() ?: (idx + 1)
            cues.add(
                ParsedSrtCue(
                    index = indexNum,
                    startMs = startMs,
                    endMs = endMs,
                    text = textLines.joinToString("\n")
                )
            )
        }
        return cues.sortedBy { it.startMs }
    }

    fun importSrtIntoProject(
        project: Project,
        srtText: String,
        shiftMs: Long = 0L,
        idGenerator: () -> String = { UUID.randomUUID().toString() }
    ): Pair<Project, Int> {
        val parsed = parseSrtToCues(srtText)
        if (parsed.isEmpty()) return project to 0

        val existingTextTrack = project.tracks.firstOrNull { it.type == TrackType.TEXT_STICKER && !it.isLocked }
        val targetTrackId = existingTextTrack?.id ?: "trk_${idGenerator().take(10)}"

        val importedClips = parsed.mapIndexed { idx, cue ->
            val shiftedStart = (cue.startMs + shiftMs).coerceAtLeast(0L)
            val duration = (cue.endMs - cue.startMs).coerceAtLeast(300L)
            ClipItem(
                id = "sub_${idGenerator().take(12)}",
                trackId = targetTrackId,
                title = "Sub ${idx + 1}: ${cue.text.lineSequence().firstOrNull()?.take(18).orEmpty()}",
                type = ClipType.TEXT,
                startTimeMs = shiftedStart,
                durationMs = duration,
                textConfig = TextConfig(
                    text = cue.text,
                    fontSizeSp = 28f,
                    hasBackgroundPill = true
                ),
                tags = listOf("subtitle", "srt")
            )
        }

        val updatedTracks = if (existingTextTrack != null) {
            project.tracks.map { t ->
                if (t.id == targetTrackId) t.copy(clips = t.clips + importedClips) else t
            }
        } else {
            project.tracks + Track(
                id = targetTrackId,
                name = "Subtitles (SRT)",
                type = TrackType.TEXT_STICKER,
                clips = importedClips
            )
        }
        val nextDuration = if (project.isDurationCustom) {
            project.durationMs
        } else {
            project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        }
        return project.copy(tracks = updatedTracks, durationMs = nextDuration) to importedClips.size
    }

    fun shiftAllSubtitles(project: Project, deltaMs: Long): Pair<Project, Int> {
        if (deltaMs == 0L) return project to 0
        var moved = 0
        val updatedTracks = project.tracks.map { track ->
            if (track.isLocked) return@map track
            val nextClips = track.clips.map { clip ->
                if (clip.type == ClipType.TEXT && !clip.isLocked) {
                    val nextStart = (clip.startTimeMs + deltaMs).coerceAtLeast(0L)
                    if (nextStart != clip.startTimeMs) {
                        moved++
                        clip.copy(startTimeMs = nextStart)
                    } else clip
                } else clip
            }
            track.copy(clips = nextClips)
        }
        val nextDuration = if (project.isDurationCustom) {
            project.durationMs
        } else {
            project.copy(tracks = updatedTracks).resolvedAutoDurationMs(project.durationMs)
        }
        return project.copy(tracks = updatedTracks, durationMs = nextDuration) to moved
    }

    fun runDeliveryQa(
        project: Project,
        scannedAssets: List<ProjectAssetRecord> = emptyList(),
        subtitleCues: List<SubtitleCue> = extractSubtitleCues(project)
    ): DeliveryQaReport {
        val checks = mutableListOf<DeliveryQaCheckItem>()
        val allClips = project.tracks.flatMap { it.clips }
        val enabledClips = allClips.filter { it.isEnabled }
        val dependencySummary = ProjectGraphEngine.buildDependencyGraph(project)

        // 1. Timeline content
        checks += if (allClips.isEmpty() || enabledClips.isEmpty()) {
            DeliveryQaCheckItem(
                id = "qa_clips_present",
                category = "Timeline",
                title = "Active Clips Present",
                detail = if (allClips.isEmpty()) "Timeline has 0 clips." else "All clips are bypassed.",
                status = QaCheckStatus.FAIL
            )
        } else {
            DeliveryQaCheckItem(
                id = "qa_clips_present",
                category = "Timeline",
                title = "Active Clips Present",
                detail = "${enabledClips.size} active clip(s) across ${project.tracks.size} track(s).",
                status = QaCheckStatus.PASS
            )
        }

        // 2. Video end alignment
        val farthest = project.farthestClipEndMs()
        checks += if (farthest > 0L && project.durationMs < farthest) {
            DeliveryQaCheckItem(
                id = "qa_duration_bounds",
                category = "Timeline",
                title = "Video End Covers All Clips",
                detail = "Project end (${project.durationMs}ms) stops before farthest clip (${farthest}ms).",
                status = QaCheckStatus.WARN
            )
        } else {
            DeliveryQaCheckItem(
                id = "qa_duration_bounds",
                category = "Timeline",
                title = "Video End Covers All Clips",
                detail = "Export range covers full timeline (${project.durationMs}ms).",
                status = QaCheckStatus.PASS
            )
        }

        // 3. Missing assets check
        val missingAssets = scannedAssets.count { it.isMissing }
        checks += if (missingAssets > 0) {
            DeliveryQaCheckItem(
                id = "qa_assets_linked",
                category = "Assets",
                title = "Media Asset Integrity",
                detail = "$missingAssets referenced asset(s) missing or unreachable.",
                status = QaCheckStatus.FAIL
            )
        } else {
            DeliveryQaCheckItem(
                id = "qa_assets_linked",
                category = "Assets",
                title = "Media Asset Integrity",
                detail = "All ${scannedAssets.size} tracked file reference(s) reachable.",
                status = QaCheckStatus.PASS
            )
        }

        // 4. Audio gain & mute sanity
        val audioTracks = project.tracks.filter { it.type == TrackType.AUDIO }
        val overGainClips = enabledClips.count { it.volume > 1.35f }
        checks += when {
            audioTracks.isNotEmpty() && audioTracks.all { it.isMuted } -> DeliveryQaCheckItem(
                id = "qa_audio_levels",
                category = "Audio",
                title = "Audio Output & Headroom",
                detail = "All dedicated audio tracks are muted.",
                status = QaCheckStatus.WARN
            )
            overGainClips > 0 -> DeliveryQaCheckItem(
                id = "qa_audio_levels",
                category = "Audio",
                title = "Audio Output & Headroom",
                detail = "$overGainClips clip(s) exceed 135% gain — risk of digital clipping.",
                status = QaCheckStatus.WARN
            )
            else -> DeliveryQaCheckItem(
                id = "qa_audio_levels",
                category = "Audio",
                title = "Audio Output & Headroom",
                detail = "Audio gain levels within safe mixing headroom.",
                status = QaCheckStatus.PASS
            )
        }

        // 5. Keyframe & overlap sanity
        val outOfBoundsKf = enabledClips.count { clip ->
            clip.keyframeTracks.values.any { kt -> kt.keyframes.any { it.timeMs < 0L || it.timeMs > clip.durationMs } }
        }
        val overlaps = ProjectIntegrityEngine.detectTimelineOverlaps(project)
        checks += if (outOfBoundsKf > 0 || overlaps.isNotEmpty()) {
            DeliveryQaCheckItem(
                id = "qa_keyframes_overlaps",
                category = "Integrity",
                title = "Track Overlaps & Keyframe Bounds",
                detail = "${overlaps.size} track overlap(s), $outOfBoundsKf clip(s) with keyframes past duration.",
                status = QaCheckStatus.WARN
            )
        } else {
            DeliveryQaCheckItem(
                id = "qa_keyframes_overlaps",
                category = "Integrity",
                title = "Track Overlaps & Keyframe Bounds",
                detail = "Zero unintentional overlaps or out-of-range keyframes.",
                status = QaCheckStatus.PASS
            )
        }

        // 6. Subtitle readability check
        val subWarnings = subtitleCues.count { it.hasOverlapWarning || it.hasSpeedWarning || it.hasLineLengthWarning }
        checks += if (subtitleCues.isEmpty()) {
            DeliveryQaCheckItem(
                id = "qa_subtitles",
                category = "Captions",
                title = "Subtitles Readability",
                detail = "No text caption cues present on timeline.",
                status = QaCheckStatus.PASS
            )
        } else if (subWarnings > 0) {
            DeliveryQaCheckItem(
                id = "qa_subtitles",
                category = "Captions",
                title = "Subtitles Readability",
                detail = "$subWarnings of ${subtitleCues.size} cue(s) exceed 20 CPS, 42 chars/line, or overlap.",
                status = QaCheckStatus.WARN
            )
        } else {
            DeliveryQaCheckItem(
                id = "qa_subtitles",
                category = "Captions",
                title = "Subtitles Readability",
                detail = "All ${subtitleCues.size} caption cue(s) pass reading speed and spacing.",
                status = QaCheckStatus.PASS
            )
        }

        val passCount = checks.count { it.status == QaCheckStatus.PASS }
        val warnCount = checks.count { it.status == QaCheckStatus.WARN }
        val failCount = checks.count { it.status == QaCheckStatus.FAIL }
        val penalty = failCount * 30 + warnCount * 10
        val score = (100 - penalty).coerceIn(0, 100)

        return DeliveryQaReport(
            readinessScore = score,
            passCount = passCount,
            warnCount = warnCount,
            failCount = failCount,
            checks = checks,
            dependencySummary = dependencySummary
        )
    }

    fun buildPortablePackageJson(
        project: Project,
        metadata: ProjectMetadataRecord = ProjectMetadataRecord(),
        markers: List<ReviewMarkerItem> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val projectPayload = ProjectJsonCodec.encode(project)
        val crcHex = ProjectIntegrityEngine.computeCrc32Hex(projectPayload)
        val deps = ProjectGraphEngine.buildDependencyGraph(project)
        val cues = extractSubtitleCues(project)
        val srt = exportSrt(cues)

        val assetsArray = JSONArray().apply {
            deps.nodes.forEach { node ->
                put(
                    JSONObject().apply {
                        put("uri", node.uri)
                        put("referenceCount", node.referenceCount)
                        put("tracks", JSONArray(node.trackNames))
                    }
                )
            }
        }

        val root = JSONObject().apply {
            put("format", PACKAGE_FORMAT_TAG)
            put("schemaVersion", PACKAGE_SCHEMA_VERSION)
            put("createdAtMs", nowMs)
            put("projectId", project.id)
            put("projectTitle", project.title)
            put("resolution", "${project.resolution.width}x${project.resolution.height}")
            put("fps", project.frameRate.fps)
            put("aspectRatio", project.aspectRatio.ratioText)
            put("durationMs", project.durationMs)
            put("assetCount", deps.totalUniqueAssets)
            put("markerCount", markers.size)
            put("subtitleCueCount", cues.size)
            put("projectCrc32Hex", crcHex)
            put("metadata", JSONObject(ProjectProfileAndBranchEngine.encodeMetadataJson(metadata)))
            put("markers", JSONArray(ReviewMarkersEngine.encodeRawArray(markers)))
            put("assetManifest", assetsArray)
            put("subtitlesSrt", srt)
            put("projectPayload", projectPayload)
        }
        return root.toString(2)
    }

    fun validatePortablePackageJson(raw: String): PortablePackageValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return PortablePackageValidationResult(
                isValid = false,
                project = null,
                packageTitle = null,
                createdAtMs = 0L,
                assetCount = 0,
                markerCount = 0,
                subtitleCueCount = 0,
                expectedCrc32Hex = null,
                actualCrc32Hex = null,
                issues = listOf("Package payload is empty.")
            )
        }
        return try {
            val root = JSONObject(trimmed)
            val issues = mutableListOf<String>()
            val format = root.optString("format", "")
            val schema = root.optInt("schemaVersion", 0)
            if (format != PACKAGE_FORMAT_TAG) issues.add("Unsupported package format '$format'.")
            if (schema != PACKAGE_SCHEMA_VERSION) issues.add("Unsupported schema version $schema.")

            val expectedCrc = root.optString("projectCrc32Hex", "").uppercase(Locale.US).ifBlank { null }
            val payload = root.optString("projectPayload", "")
            val actualCrc = if (payload.isNotBlank()) ProjectIntegrityEngine.computeCrc32Hex(payload) else null
            if (payload.isBlank()) {
                issues.add("Missing projectPayload in archive.")
            } else if (expectedCrc == null || actualCrc != expectedCrc) {
                issues.add("CRC32 mismatch (expected ${expectedCrc ?: "none"}, got ${actualCrc ?: "none"}). Archive corrupted.")
            }

            val project = if (payload.isNotBlank() && actualCrc == expectedCrc) {
                ProjectJsonCodec.decode(payload).also {
                    if (it == null) issues.add("Could not decode projectPayload JSON.")
                }
            } else null

            PortablePackageValidationResult(
                isValid = issues.isEmpty() && project != null,
                project = project,
                packageTitle = root.optString("projectTitle", "").ifBlank { project?.title },
                createdAtMs = root.optLong("createdAtMs", 0L),
                assetCount = root.optInt("assetCount", 0),
                markerCount = root.optInt("markerCount", 0),
                subtitleCueCount = root.optInt("subtitleCueCount", 0),
                expectedCrc32Hex = expectedCrc,
                actualCrc32Hex = actualCrc,
                issues = issues
            )
        } catch (e: Exception) {
            PortablePackageValidationResult(
                isValid = false,
                project = null,
                packageTitle = null,
                createdAtMs = 0L,
                assetCount = 0,
                markerCount = 0,
                subtitleCueCount = 0,
                expectedCrc32Hex = null,
                actualCrc32Hex = null,
                issues = listOf("Malformed package JSON: ${e.message ?: "parse error"}")
            )
        }
    }

    fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    fun formatVttTime(ms: Long): String = formatSrtTime(ms).replace(',', '.')

    private fun hmsToMs(h: Long, m: Long, s: Long, ms: Long): Long =
        (h * 3_600_000L) + (m * 60_000L) + (s * 1_000L) + ms
}
