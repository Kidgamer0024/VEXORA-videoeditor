package com.kidgamer0022.VEXORA1.pro.engine

import java.util.Locale

enum class CommandCategory(val label: String) {
    ALL("All"),
    EDITING("Editing"),
    WORKFLOW("Workflow"),
    APPEARANCE("Appearance"),
    SHORTCUTS("Shortcuts")
}

data class CommandAction(
    val id: String,
    val title: String,
    val description: String,
    val category: CommandCategory,
    val shortcutHint: String? = null,
    val keywords: List<String> = emptyList(),
    val isExecutableAction: Boolean = true
)

/**
 * Searchable registry of real editor actions and keyboard shortcut hints
 * with fuzzy ranking and recent-command boosting.
 */
object CommandPaletteEngine {

    const val ACTION_VIDEO_SETTINGS = "open_video_settings"
    const val ACTION_THEME_PICKER = "open_theme_picker"
    const val ACTION_VIDEO_LIBRARY = "open_video_library"
    const val ACTION_AI_ASSISTANT = "open_ai_assistant"
    const val ACTION_RESET_DEFAULTS = "reset_studio_defaults"
    const val ACTION_UNDO = "editor_undo"
    const val ACTION_REDO = "editor_redo"
    const val ACTION_TOGGLE_PROXIES = "toggle_proxies"
    const val ACTION_TOGGLE_MAGNETIC_SNAP = "toggle_magnetic_snap"
    const val ACTION_TOGGLE_HW_ACCEL = "toggle_hw_accel"

    val catalog: List<CommandAction> = listOf(
        CommandAction(
            id = ACTION_VIDEO_SETTINGS,
            title = "Video Settings",
            description = "Resolution, frame rate, aspect ratio, and preview scale advisor",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+Shift+P",
            keywords = listOf("fps", "4k", "1080p", "ratio", "aspect", "proxy", "canvas")
        ),
        CommandAction(
            id = ACTION_THEME_PICKER,
            title = "Theme & Workspace Style",
            description = "Switch studio palette, accent colors, and UI corner density",
            category = CommandCategory.APPEARANCE,
            shortcutHint = "Ctrl+,",
            keywords = listOf("dark", "light", "color", "accent", "ui", "look")
        ),
        CommandAction(
            id = ACTION_VIDEO_LIBRARY,
            title = "Media Library",
            description = "Browse and import saved videos into the current timeline",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+I",
            keywords = listOf("import", "clip", "footage", "assets", "bin")
        ),
        CommandAction(
            id = ACTION_AI_ASSISTANT,
            title = "AI Project Assistant",
            description = "Open creative planning and project diagnostics assistant",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+K",
            keywords = listOf("ai", "gemini", "help", "tips", "assistant")
        ),
        CommandAction(
            id = ACTION_UNDO,
            title = "Undo Last Edit",
            description = "Step backward in the timeline edit history",
            category = CommandCategory.EDITING,
            shortcutHint = "Ctrl+Z",
            keywords = listOf("revert", "back", "history")
        ),
        CommandAction(
            id = ACTION_REDO,
            title = "Redo Edit",
            description = "Re-apply the most recently undone timeline edit",
            category = CommandCategory.EDITING,
            shortcutHint = "Ctrl+Shift+Z",
            keywords = listOf("forward", "history")
        ),
        CommandAction(
            id = ACTION_TOGGLE_PROXIES,
            title = "Toggle Proxy Playback",
            description = "Switch lightweight proxy rendering on or off for smoother scrubbing",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+Alt+P",
            keywords = listOf("performance", "cache", "smooth", "lag", "playback")
        ),
        CommandAction(
            id = ACTION_TOGGLE_MAGNETIC_SNAP,
            title = "Toggle Magnetic Snap",
            description = "Enable or disable automatic playhead and clip-edge snapping",
            category = CommandCategory.EDITING,
            shortcutHint = "S",
            keywords = listOf("align", "grid", "magnet", "timeline")
        ),
        CommandAction(
            id = ACTION_TOGGLE_HW_ACCEL,
            title = "Toggle Hardware Acceleration",
            description = "Switch GPU-assisted decoding and compositing",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("gpu", "render", "decode", "speed")
        ),
        CommandAction(
            id = ACTION_RESET_DEFAULTS,
            title = "Reset Studio Defaults",
            description = "Restore default settings, theme configuration, and preview scale",
            category = CommandCategory.APPEARANCE,
            keywords = listOf("restore", "factory", "clear", "reset")
        ),
        // Keyboard shortcut reference entries (informational guide, non-mutating)
        CommandAction(
            id = "hint_play_pause",
            title = "Play / Pause Preview",
            description = "Shortcut reference for playback transport",
            category = CommandCategory.SHORTCUTS,
            shortcutHint = "Space",
            keywords = listOf("transport", "preview", "scrub"),
            isExecutableAction = false
        ),
        CommandAction(
            id = "hint_split_clip",
            title = "Split Clip at Playhead",
            description = "Shortcut reference — use the Split tool in the timeline toolbar",
            category = CommandCategory.SHORTCUTS,
            shortcutHint = "Ctrl+B",
            keywords = listOf("cut", "razor", "trim"),
            isExecutableAction = false
        ),
        CommandAction(
            id = "hint_timeline_zoom",
            title = "Zoom Timeline In / Out",
            description = "Shortcut reference — pinch on the timeline ruler or use zoom controls",
            category = CommandCategory.SHORTCUTS,
            shortcutHint = "+ / -",
            keywords = listOf("magnify", "scale", "fit"),
            isExecutableAction = false
        ),
        CommandAction(
            id = "hint_keyframe_graph",
            title = "Toggle Keyframe Graph",
            description = "Shortcut reference — open Keyframe tab to edit easing and expressions",
            category = CommandCategory.SHORTCUTS,
            shortcutHint = "G",
            keywords = listOf("curve", "bezier", "spring", "expression"),
            isExecutableAction = false
        )
    )

    fun searchCommands(
        query: String,
        category: CommandCategory = CommandCategory.ALL,
        recentIds: List<String> = emptyList(),
        availableActionIds: Set<String>? = null
    ): List<CommandAction> {
        val trimmed = query.trim().lowercase(Locale.US)
        val recentRank = recentIds.withIndex().associate { (index, id) -> id to (recentIds.size - index) }

        val candidates = catalog.filter { action ->
            val categoryMatch = category == CommandCategory.ALL || action.category == category
            val availabilityMatch = !action.isExecutableAction ||
                availableActionIds == null ||
                action.id in availableActionIds
            categoryMatch && availabilityMatch
        }

        if (trimmed.isEmpty()) {
            return candidates.sortedWith(
                compareByDescending<CommandAction> { recentRank[it.id] ?: 0 }
                    .thenByDescending { it.isExecutableAction }
                    .thenBy { it.category.ordinal }
                    .thenBy { it.title }
            )
        }

        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return candidates.mapNotNull { action ->
            val score = scoreMatch(action, trimmed, tokens)
            if (score <= 0) null
            else {
                val boost = (recentRank[action.id] ?: 0) * 5
                action to (score + boost)
            }
        }
            .sortedWith(compareByDescending<Pair<CommandAction, Int>> { it.second }.thenBy { it.first.title })
            .map { it.first }
    }

    fun recordRecent(recentIds: List<String>, actionId: String, limit: Int = 5): List<String> {
        val cleaned = recentIds.filterNot { it == actionId }
        return (listOf(actionId) + cleaned).take(limit.coerceAtLeast(1))
    }

    private fun scoreMatch(action: CommandAction, fullQuery: String, tokens: List<String>): Int {
        val title = action.title.lowercase(Locale.US)
        val desc = action.description.lowercase(Locale.US)
        val shortcut = action.shortcutHint?.lowercase(Locale.US).orEmpty()
        val keywords = action.keywords.joinToString(" ").lowercase(Locale.US)
        val haystack = "$title $desc $shortcut $keywords"

        if (tokens.any { token -> !haystack.contains(token) && !fuzzySubsequence(token, title) }) {
            return 0
        }

        var score = 0
        if (title == fullQuery) score += 120
        else if (title.startsWith(fullQuery)) score += 90
        else if (title.contains(fullQuery)) score += 60

        tokens.forEach { token ->
            when {
                title.startsWith(token) -> score += 30
                title.contains(token) -> score += 20
                keywords.contains(token) -> score += 14
                shortcut.contains(token) -> score += 12
                desc.contains(token) -> score += 8
                fuzzySubsequence(token, title) -> score += 5
            }
        }

        if (action.isExecutableAction) score += 4
        return score
    }

    private fun fuzzySubsequence(query: String, target: String): Boolean {
        if (query.isEmpty()) return true
        var qi = 0
        for (ch in target) {
            if (ch == query[qi]) {
                qi++
                if (qi == query.length) return true
            }
        }
        return false
    }
}
