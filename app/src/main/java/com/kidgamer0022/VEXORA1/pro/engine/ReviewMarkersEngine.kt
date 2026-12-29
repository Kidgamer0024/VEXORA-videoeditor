package com.kidgamer0022.VEXORA1.pro.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class MarkerNoteKind(val label: String, val colorHex: Long) {
    CHAPTER("Chapter", 0xFF00E5FFL),
    BEAT("Beat", 0xFFFFB300L),
    EDIT_NOTE("Edit Note", 0xFF7C4DFFL),
    REVIEW_NOTE("Review", 0xFFFF5252L),
    CONTINUITY("Continuity", 0xFF00E676L)
}

data class ReviewMarkerItem(
    val id: String = UUID.randomUUID().toString(),
    val kind: MarkerNoteKind = MarkerNoteKind.CHAPTER,
    val title: String,
    val note: String = "",
    val timeMs: Long,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    val isEnabled: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Pure-Kotlin manager for chapter markers, beat markers, edit notes, review notes,
 * and continuity notes with full Create/Duplicate/Rename/Enable/Disable/Lock/Unlock/Hide/Show/Delete
 * actions, YouTube chapter export, review checklist export, and CRC32-verified JSON serialization.
 */
object ReviewMarkersEngine {

    const val EXPORT_FORMAT_TAG = "vexora.markers.bundle"
    const val EXPORT_SCHEMA_VERSION = 1

    fun addMarker(
        items: List<ReviewMarkerItem>,
        kind: MarkerNoteKind,
        title: String,
        note: String = "",
        timeMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): List<ReviewMarkerItem> {
        val cleanTitle = title.trim().ifBlank { "${kind.label} ${formatTimestamp(timeMs)}" }
        val item = ReviewMarkerItem(
            kind = kind,
            title = cleanTitle,
            note = note.trim(),
            timeMs = timeMs.coerceAtLeast(0L),
            updatedAtMs = nowMs
        )
        return sortByTime(items + item)
    }

    fun renameOrEdit(
        items: List<ReviewMarkerItem>,
        markerId: String,
        newTitle: String,
        newNote: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): List<ReviewMarkerItem> = items.map { item ->
        if (item.id == markerId && !item.isLocked) {
            item.copy(
                title = newTitle.trim().ifBlank { item.title },
                note = newNote?.trim() ?: item.note,
                updatedAtMs = nowMs
            )
        } else item
    }

    fun duplicateMarker(
        items: List<ReviewMarkerItem>,
        markerId: String,
        offsetMs: Long = 1_000L,
        nowMs: Long = System.currentTimeMillis()
    ): List<ReviewMarkerItem> {
        val source = items.firstOrNull { it.id == markerId } ?: return items
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            title = "${source.title} Copy",
            timeMs = (source.timeMs + offsetMs).coerceAtLeast(0L),
            isLocked = false,
            updatedAtMs = nowMs
        )
        return sortByTime(items + copy)
    }

    fun deleteMarker(items: List<ReviewMarkerItem>, markerId: String): Pair<List<ReviewMarkerItem>, Boolean> {
        val target = items.firstOrNull { it.id == markerId } ?: return items to false
        if (target.isLocked) return items to false
        return items.filterNot { it.id == markerId } to true
    }

    fun toggleLock(items: List<ReviewMarkerItem>, markerId: String): List<ReviewMarkerItem> =
        items.map { if (it.id == markerId) it.copy(isLocked = !it.isLocked) else it }

    fun toggleVisible(items: List<ReviewMarkerItem>, markerId: String): List<ReviewMarkerItem> =
        items.map { if (it.id == markerId) it.copy(isVisible = !it.isVisible) else it }

    fun toggleEnabled(items: List<ReviewMarkerItem>, markerId: String): List<ReviewMarkerItem> =
        items.map { if (it.id == markerId) it.copy(isEnabled = !it.isEnabled) else it }

    fun setAllState(
        items: List<ReviewMarkerItem>,
        kindFilter: MarkerNoteKind? = null,
        operation: BatchOperation
    ): List<ReviewMarkerItem> = items.map { item ->
        if (kindFilter != null && item.kind != kindFilter) {
            item
        } else {
            when (operation) {
                BatchOperation.LOCK -> item.copy(isLocked = true)
                BatchOperation.UNLOCK -> item.copy(isLocked = false)
                BatchOperation.HIDE -> item.copy(isVisible = false)
                BatchOperation.SHOW -> item.copy(isVisible = true)
                BatchOperation.ENABLE -> item.copy(isEnabled = true)
                BatchOperation.DISABLE -> item.copy(isEnabled = false)
            }
        }
    }

    fun filterMarkers(
        items: List<ReviewMarkerItem>,
        kindFilter: MarkerNoteKind? = null,
        query: String = "",
        includeHidden: Boolean = true
    ): List<ReviewMarkerItem> {
        val q = query.trim().lowercase(Locale.US)
        return sortByTime(
            items.filter { item ->
                val kindOk = kindFilter == null || item.kind == kindFilter
                val visOk = includeHidden || item.isVisible
                val queryOk = q.isEmpty() ||
                    item.title.lowercase(Locale.US).contains(q) ||
                    item.note.lowercase(Locale.US).contains(q) ||
                    item.kind.label.lowercase(Locale.US).contains(q)
                kindOk && visOk && queryOk
            }
        )
    }

    fun formatTimestamp(timeMs: Long): String {
        val totalSec = (timeMs.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Produces YouTube-ready chapter lines from enabled, visible Chapter markers.
     */
    fun exportChaptersText(items: List<ReviewMarkerItem>): String {
        val chapters = sortByTime(items.filter { it.kind == MarkerNoteKind.CHAPTER && it.isEnabled && it.isVisible })
        if (chapters.isEmpty()) return ""
        val lines = mutableListOf<String>()
        if (chapters.first().timeMs > 0L) {
            lines.add("00:00 Intro")
        }
        chapters.forEach { ch ->
            lines.add("${formatTimestamp(ch.timeMs)} ${ch.title}")
        }
        return lines.joinToString("\n")
    }

    fun exportNotesChecklist(items: List<ReviewMarkerItem>): String {
        val sorted = sortByTime(items.filter { it.isEnabled })
        if (sorted.isEmpty()) return ""
        return sorted.joinToString("\n") { item ->
            val status = if (item.isLocked) "[LOCKED]" else "[ ]"
            val noteSuffix = if (item.note.isNotBlank()) " — ${item.note}" else ""
            "$status ${formatTimestamp(item.timeMs)} [${item.kind.label}] ${item.title}$noteSuffix"
        }
    }

    fun encodeVerifiedJson(items: List<ReviewMarkerItem>, projectId: String): String {
        val payloadArr = JSONArray()
        sortByTime(items).forEach { item ->
            payloadArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("kind", item.kind.name)
                    put("title", item.title)
                    put("note", item.note)
                    put("timeMs", item.timeMs)
                    put("isLocked", item.isLocked)
                    put("isVisible", item.isVisible)
                    put("isEnabled", item.isEnabled)
                    put("updatedAtMs", item.updatedAtMs)
                }
            )
        }
        val payload = payloadArr.toString()
        val crc = ProjectIntegrityEngine.computeCrc32Hex(payload)
        return JSONObject().apply {
            put("format", EXPORT_FORMAT_TAG)
            put("schemaVersion", EXPORT_SCHEMA_VERSION)
            put("projectId", projectId)
            put("crc32Hex", crc)
            put("payload", payload)
        }.toString(2)
    }

    fun decodeVerifiedJson(raw: String): List<ReviewMarkerItem>? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            if (root.optString("format") != EXPORT_FORMAT_TAG) return@runCatching null
            if (root.optInt("schemaVersion", 0) != EXPORT_SCHEMA_VERSION) return@runCatching null
            val expectedCrc = root.optString("crc32Hex", "").uppercase(Locale.US)
            val payload = root.optString("payload", "")
            if (expectedCrc.isBlank() || payload.isBlank()) return@runCatching null
            if (ProjectIntegrityEngine.computeCrc32Hex(payload) != expectedCrc) return@runCatching null
            decodeRawArray(payload)
        }.getOrNull()
    }

    fun encodeRawArray(items: List<ReviewMarkerItem>): String {
        val arr = JSONArray()
        sortByTime(items).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("kind", item.kind.name)
                    put("title", item.title)
                    put("note", item.note)
                    put("timeMs", item.timeMs)
                    put("isLocked", item.isLocked)
                    put("isVisible", item.isVisible)
                    put("isEnabled", item.isEnabled)
                    put("updatedAtMs", item.updatedAtMs)
                }
            )
        }
        return arr.toString()
    }

    fun decodeRawArray(raw: String): List<ReviewMarkerItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val kind = runCatching { MarkerNoteKind.valueOf(obj.optString("kind", "")) }
                        .getOrDefault(MarkerNoteKind.CHAPTER)
                    val title = obj.optString("title", "").ifBlank { kind.label }
                    add(
                        ReviewMarkerItem(
                            id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                            kind = kind,
                            title = title,
                            note = obj.optString("note", ""),
                            timeMs = obj.optLong("timeMs", 0L).coerceAtLeast(0L),
                            isLocked = obj.optBoolean("isLocked", false),
                            isVisible = obj.optBoolean("isVisible", true),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            updatedAtMs = obj.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }.let { sortByTime(it) }
        }.getOrDefault(emptyList())
    }

    private fun sortByTime(items: List<ReviewMarkerItem>): List<ReviewMarkerItem> =
        items.sortedWith(compareBy<ReviewMarkerItem> { it.timeMs }.thenBy { it.title.lowercase(Locale.US) })
}
