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

data class CommandSuggestionContext(
    val hasDurationMismatch: Boolean = false,
    val memoryPressure: MemoryPressure = MemoryPressure.LOW,
    val useProxiesEnabled: Boolean = false,
    val integrityIssueCount: Int = 0,
    val overlapCount: Int = 0,
    val canUndo: Boolean = false,
    val clipCount: Int = 0
)

data class SuggestedCommand(
    val action: CommandAction,
    val reason: String
)

/**
 * Searchable registry of real editor actions and keyboard shortcut hints
 * with fuzzy ranking, recent-command boosting, custom aliases, and context-aware suggestions.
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
    const val ACTION_FIT_VIDEO_END = "fit_video_end_to_clips"
    const val ACTION_RESET_ALL_TRANSFORMS = "reset_all_clip_transforms"
    const val ACTION_OPEN_MACROS = "open_workflow_macros"
    const val ACTION_COPY_DIAGNOSTICS = "copy_diagnostics_report"
    const val ACTION_OPEN_LAYER_MATRIX = "open_layer_matrix"
    const val ACTION_OPEN_MARKERS = "open_review_markers"
    const val ACTION_OPEN_BRANCHES_PROFILES = "open_branches_profiles"
    const val ACTION_SAVE_CHECKPOINT = "save_recovery_checkpoint"
    const val ACTION_OPEN_STORYBOARD_BINS = FeatureCatalogRegistry.ACTION_OPEN_STORYBOARD_BINS
    const val ACTION_OPEN_DELIVERY_SUBTITLES = FeatureCatalogRegistry.ACTION_OPEN_DELIVERY_SUBTITLES
    const val ACTION_OPEN_FEATURE_EXPLORER = FeatureCatalogRegistry.ACTION_OPEN_FEATURE_EXPLORER
    const val ACTION_CLOSE_TIMELINE_GAPS = FeatureCatalogRegistry.ACTION_CLOSE_TIMELINE_GAPS

    val catalog: List<CommandAction> = listOf(
        CommandAction(
            id = ACTION_VIDEO_SETTINGS,
            title = "Video Settings",
            description = "Resolution, frame rate, aspect ratio, editable end, and preview scale",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+Shift+P",
            keywords = listOf("fps", "4k", "1080p", "ratio", "aspect", "proxy", "canvas", "duration", "end")
        ),
        CommandAction(
            id = ACTION_FIT_VIDEO_END,
            title = "Fit Video End to Clips",
            description = "Snap project duration back to the end of the farthest clip",
            category = CommandCategory.EDITING,
            shortcutHint = "Ctrl+E",
            keywords = listOf("end", "trim", "fit", "duration", "length", "auto", "farthest")
        ),
        CommandAction(
            id = ACTION_OPEN_MACROS,
            title = "Workflow Macros",
            description = "Build, dry-run, validate, and run reusable multi-step editing macros",
            category = CommandCategory.WORKFLOW,
            shortcutHint = "Ctrl+M",
            keywords = listOf("automation", "macro", "batch", "record", "workflow", "steps")
        ),
        CommandAction(
            id = ACTION_COPY_DIAGNOSTICS,
            title = "Copy Diagnostics Report",
            description = "Generate and copy a one-click environment and timeline health report",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("debug", "diagnostics", "health", "bundle", "report", "ram", "support")
        ),
        CommandAction(
            id = ACTION_OPEN_LAYER_MATRIX,
            title = "Layers & FX Batch Controls",
            description = "Bulk Enable, Disable, Lock, Unlock, Hide, Show, Rename, Duplicate & Delete",
            category = CommandCategory.EDITING,
            keywords = listOf("track", "lock", "unlock", "hide", "show", "enable", "disable", "batch", "matrix")
        ),
        CommandAction(
            id = ACTION_OPEN_MARKERS,
            title = "Chapters, Markers & Notes",
            description = "Manage chapters, beats, edit notes, review notes & export YouTube timestamps",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("chapter", "beat", "marker", "note", "review", "continuity", "youtube")
        ),
        CommandAction(
            id = ACTION_OPEN_BRANCHES_PROFILES,
            title = "Branches, Profiles & Metadata",
            description = "Create/merge branches, apply spec profiles, edit metadata & crash recovery",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("branch", "merge", "diff", "profile", "metadata", "version", "recovery", "checkpoint")
        ),
        CommandAction(
            id = ACTION_SAVE_CHECKPOINT,
            title = "Save Recovery Checkpoint",
            description = "Write an instant CRC32-verified recovery snapshot of the current timeline",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("backup", "crash", "recover", "snapshot", "save", "checkpoint")
        ),
        CommandAction(
            id = ACTION_OPEN_STORYBOARD_BINS,
            title = "Storyboard, Smart Bins & Retiming",
            description = "Filter clips by effects/keyframes/tags, reorder storyboard, close gaps & retime",
            category = CommandCategory.EDITING,
            keywords = listOf("storyboard", "smart bin", "filter", "ripple", "retime", "speed", "reorder")
        ),
        CommandAction(
            id = ACTION_CLOSE_TIMELINE_GAPS,
            title = "Ripple Close Timeline Gaps",
            description = "Pack unlocked track clips sequentially to eliminate empty timeline gaps",
            category = CommandCategory.EDITING,
            keywords = listOf("gap", "ripple", "pack", "collapse", "trim", "clean")
        ),
        CommandAction(
            id = ACTION_OPEN_DELIVERY_SUBTITLES,
            title = "Delivery QA, Subtitles (.SRT) & Package",
            description = "Pre-export readiness audit, SRT/VTT caption import/export & portable CRC32 bundle",
            category = CommandCategory.WORKFLOW,
            keywords = listOf("delivery", "qa", "preflight", "subtitle", "srt", "vtt", "package", "bundle")
        ),
        CommandAction(
            id = ACTION_RESET_ALL_TRANSFORMS,
            title = "Reset All Clip Transforms",
            description = "Restore scale, rotation, and position on every clip in the timeline",
            category = CommandCategory.EDITING,
            keywords = listOf("transform", "xform", "position", "scale", "rotation", "batch")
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
        availableActionIds: Set<String>? = null,
        customAliases: Map<String, List<String>> = emptyMap(),
        enabledPackIds: Set<String>? = null
    ): List<CommandAction> {
        val trimmed = query.trim().lowercase(Locale.US)
        val recentRank = recentIds.withIndex().associate { (index, id) -> id to (recentIds.size - index) }

        val candidates = catalog.filter { action ->
            val categoryMatch = category == CommandCategory.ALL || action.category == category
            val availabilityMatch = !action.isExecutableAction ||
                availableActionIds == null ||
                action.id in availableActionIds
            val pluginAllowed = !action.isExecutableAction ||
                enabledPackIds == null ||
                PluginFeaturePackEngine.isCommandAllowed(action.id, enabledPackIds)
            categoryMatch && availabilityMatch && pluginAllowed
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
            val aliases = customAliases[action.id].orEmpty()
            val score = scoreMatch(action, trimmed, tokens, aliases)
            if (score <= 0) null
            else {
                val boost = (recentRank[action.id] ?: 0) * 5
                action to (score + boost)
            }
        }
            .sortedWith(compareByDescending<Pair<CommandAction, Int>> { it.second }.thenBy { it.first.title })
            .map { it.first }
    }

    /**
     * Suggests up to 3 high-signal commands based on the current timeline & runtime state.
     */
    fun suggestContextualCommands(
        context: CommandSuggestionContext,
        availableActionIds: Set<String>? = null,
        limit: Int = 3,
        enabledPackIds: Set<String>? = null
    ): List<SuggestedCommand> {
        val byId = catalog.associateBy { it.id }
        val suggestions = mutableListOf<SuggestedCommand>()

        fun addIfAvailable(actionId: String, reason: String) {
            if (suggestions.size >= limit) return
            if (availableActionIds != null && actionId !in availableActionIds) return
            if (enabledPackIds != null && !PluginFeaturePackEngine.isCommandAllowed(actionId, enabledPackIds)) return
            val action = byId[actionId] ?: return
            if (suggestions.any { it.action.id == actionId }) return
            suggestions.add(SuggestedCommand(action = action, reason = reason))
        }

        if (context.hasDurationMismatch && context.clipCount > 0) {
            addIfAvailable(ACTION_FIT_VIDEO_END, "Video end differs from farthest clip")
        }
        if ((context.memoryPressure == MemoryPressure.HIGH || context.memoryPressure == MemoryPressure.CRITICAL) &&
            !context.useProxiesEnabled
        ) {
            addIfAvailable(ACTION_TOGGLE_PROXIES, "${context.memoryPressure.label} memory estimate")
        }
        if (context.integrityIssueCount > 0 || context.overlapCount > 0) {
            val detail = if (context.overlapCount > 0) {
                "${context.overlapCount} overlap(s) detected"
            } else {
                "${context.integrityIssueCount} integrity note(s)"
            }
            addIfAvailable(ACTION_COPY_DIAGNOSTICS, detail)
        }
        if (context.clipCount > 0) {
            addIfAvailable(ACTION_OPEN_MACROS, "Run a multi-step macro on this timeline")
        }
        if (context.canUndo) {
            addIfAvailable(ACTION_UNDO, "Quickly revert the latest edit")
        }
        return suggestions.take(limit.coerceAtLeast(0))
    }

    fun recordRecent(recentIds: List<String>, actionId: String, limit: Int = 5): List<String> {
        val cleaned = recentIds.filterNot { it == actionId }
        return (listOf(actionId) + cleaned).take(limit.coerceAtLeast(1))
    }

    fun addAlias(
        aliases: Map<String, List<String>>,
        actionId: String,
        rawAlias: String
    ): Map<String, List<String>> {
        val normalized = normalizeAlias(rawAlias)
        if (normalized.isEmpty()) return aliases
        val updated = aliases.toMutableMap()
        val current = updated[actionId].orEmpty().filterNot { it.equals(normalized, ignoreCase = true) }
        updated[actionId] = (current + normalized).take(5)
        return updated
    }

    fun removeAlias(
        aliases: Map<String, List<String>>,
        actionId: String,
        aliasToRemove: String
    ): Map<String, List<String>> {
        val updated = aliases.toMutableMap()
        val remaining = updated[actionId].orEmpty().filterNot { it.equals(aliasToRemove, ignoreCase = true) }
        if (remaining.isEmpty()) updated.remove(actionId) else updated[actionId] = remaining
        return updated
    }

    fun normalizeAlias(rawAlias: String): String =
        rawAlias.trim().replace(Regex("\\s+"), " ").take(24)

    private fun scoreMatch(
        action: CommandAction,
        fullQuery: String,
        tokens: List<String>,
        aliases: List<String>
    ): Int {
        val title = action.title.lowercase(Locale.US)
        val desc = action.description.lowercase(Locale.US)
        val shortcut = action.shortcutHint?.lowercase(Locale.US).orEmpty()
        val keywords = action.keywords.joinToString(" ").lowercase(Locale.US)
        val normalizedAliases = aliases.map { it.lowercase(Locale.US) }
        val aliasText = normalizedAliases.joinToString(" ")
        val haystack = "$title $desc $shortcut $keywords $aliasText"

        if (tokens.any { token -> !haystack.contains(token) && !fuzzySubsequence(token, title) }) {
            return 0
        }

        var score = 0
        if (normalizedAliases.any { it == fullQuery }) score += 150
        else if (normalizedAliases.any { it.startsWith(fullQuery) }) score += 110
        else if (aliasText.contains(fullQuery)) score += 75

        if (title == fullQuery) score += 120
        else if (title.startsWith(fullQuery)) score += 90
        else if (title.contains(fullQuery)) score += 60

        tokens.forEach { token ->
            when {
                normalizedAliases.any { it == token } -> score += 45
                normalizedAliases.any { it.startsWith(token) } -> score += 32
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
