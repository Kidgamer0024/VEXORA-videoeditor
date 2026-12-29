package com.kidgamer0022.VEXORA1.pro.engine

/**
 * Maps every capability pillar across the VEXORA 100k actions matrix, 40,261-item domain guide,
 * and 7,200 modular engine blueprint directly to live, working VEXORA tools & Command Palette actions.
 * Every launcher item specifies an actual executable CommandPaletteEngine action ID — zero stubs.
 */
data class CatalogDomainPillar(
    val id: String,
    val title: String,
    val catalogCoverage: String,
    val capabilitiesSummary: String,
    val primaryActionId: String,
    val secondaryActionId: String? = null,
    val keywords: List<String>
)

object FeatureCatalogRegistry {

    const val ACTION_OPEN_STORYBOARD_BINS = "open_storyboard_smart_bins"
    const val ACTION_OPEN_DELIVERY_SUBTITLES = "open_delivery_qa_subtitles"
    const val ACTION_OPEN_FEATURE_EXPLORER = "open_feature_catalog_explorer"
    const val ACTION_CLOSE_TIMELINE_GAPS = "close_timeline_gaps"

    val pillars: List<CatalogDomainPillar> = listOf(
        CatalogDomainPillar(
            id = "pillar_project_specs_branches",
            title = "Project Branches, Spec Profiles & Recovery",
            catalogCoverage = "40k Cats 001–015, 280 • 100k Create/Rename/Lock/Delete Project",
            capabilitiesSummary = "Non-destructive branch diff & merge, reusable FPS/resolution profiles, author/copyright metadata, and CRC32 crash recovery checkpoints.",
            primaryActionId = CommandPaletteEngine.ACTION_OPEN_BRANCHES_PROFILES,
            secondaryActionId = CommandPaletteEngine.ACTION_SAVE_CHECKPOINT,
            keywords = listOf("branch", "merge", "diff", "profile", "metadata", "recovery", "checkpoint", "backup", "snapshot")
        ),
        CatalogDomainPillar(
            id = "pillar_storyboard_smart_bins",
            title = "Storyboard, Smart Bins, Ripple & Retiming",
            catalogCoverage = "40k Cats 028–060, 224–227 • 100k Duplicate/Enable/Pin/Delete Clips • 7.2k Timeline",
            capabilitiesSummary = "Visual clip storyboard, live Smart Bins filtering (effects, keyframes, masks, short clips), ripple gap closing, ripple trim, and batch speed retiming.",
            primaryActionId = ACTION_OPEN_STORYBOARD_BINS,
            secondaryActionId = ACTION_CLOSE_TIMELINE_GAPS,
            keywords = listOf("storyboard", "smart bin", "filter", "ripple", "gap", "trim", "retime", "speed", "reorder", "batch")
        ),
        CatalogDomainPillar(
            id = "pillar_layers_batch_matrix",
            title = "Layers, Tracks & FX Matrix Controls",
            catalogCoverage = "100k Verbs (Create/Delete/Duplicate/Rename/Enable/Disable/Lock/Unlock/Hide/Show) • 40k Cats 041–050",
            capabilitiesSummary = "Scope-wide track, clip, and effect toggles (Enable/Disable, Lock/Unlock, Hide/Show), track duplication, and transform resets.",
            primaryActionId = CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX,
            secondaryActionId = CommandPaletteEngine.ACTION_RESET_ALL_TRANSFORMS,
            keywords = listOf("layer", "track", "lock", "unlock", "hide", "show", "enable", "disable", "duplicate", "mute", "solo")
        ),
        CatalogDomainPillar(
            id = "pillar_subtitles_delivery_qa",
            title = "Subtitles (.SRT/.VTT), Delivery QA & Packaging",
            catalogCoverage = "40k Cats 008–009, 156–163, 249–262 • 7.2k Headings 65–68, 108, 117–118",
            capabilitiesSummary = "SRT & WebVTT subtitle import/export, cue timing shift, reading-speed (CPS) audit, pre-export Delivery QA checklist, and CRC32 Portable Package Archive.",
            primaryActionId = ACTION_OPEN_DELIVERY_SUBTITLES,
            secondaryActionId = CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS,
            keywords = listOf("subtitle", "srt", "vtt", "caption", "delivery", "qa", "preflight", "package", "bundle", "manifest", "dependency")
        ),
        CatalogDomainPillar(
            id = "pillar_chapters_markers_review",
            title = "Chapters, Beat Markers & Review Notes",
            catalogCoverage = "40k Cats 061–072, 232–239 • 7.2k Review & Continuity Markers",
            capabilitiesSummary = "Timeline chapter indexing, continuity/review notes with author & severity status, YouTube timestamp export, and playhead jump navigation.",
            primaryActionId = CommandPaletteEngine.ACTION_OPEN_MARKERS,
            keywords = listOf("marker", "chapter", "beat", "review", "note", "youtube", "timestamp", "continuity")
        ),
        CatalogDomainPillar(
            id = "pillar_macros_automation",
            title = "Conditional Workflow Macros & History",
            catalogCoverage = "40k Cat 280 • 7.2k Rules Engine, State Machine, Dry-Run & Rollback",
            capabilitiesSummary = "Composable automation macros with conditional branches, conflict checks, dry-run simulation, version history rollback, and execution logs.",
            primaryActionId = CommandPaletteEngine.ACTION_OPEN_MACROS,
            keywords = listOf("macro", "automation", "condition", "dry run", "rollback", "rule", "script", "workflow")
        ),
        CatalogDomainPillar(
            id = "pillar_video_settings_canvas",
            title = "Video Specs, Editable End & Proxy Controls",
            catalogCoverage = "40k Cats 016–027, 263–270 • Editable Duration & Adaptive Scaling",
            capabilitiesSummary = "Resolution (720p–8K), 24–240 FPS, aspect ratio, farthest-clip auto or custom editable end, hardware acceleration, magnetic snap, and proxy playback.",
            primaryActionId = CommandPaletteEngine.ACTION_VIDEO_SETTINGS,
            secondaryActionId = CommandPaletteEngine.ACTION_FIT_VIDEO_END,
            keywords = listOf("resolution", "fps", "aspect", "ratio", "duration", "end", "proxy", "gpu", "snap")
        ),
        CatalogDomainPillar(
            id = "pillar_diagnostics_integrity",
            title = "Integrity Auditing, Diagnostics & Telemetry",
            catalogCoverage = "40k Cats 271–279 • 7.2k Profiler, Validation Rules & Checksum Bundle",
            capabilitiesSummary = "Live RAM/cache budget estimator, timeline overlap audit, missing asset relinking, diagnostic support bundle copy/share, and CRC32 JSON backup.",
            primaryActionId = CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS,
            secondaryActionId = CommandPaletteEngine.ACTION_TOGGLE_PROXIES,
            keywords = listOf("diagnostic", "ram", "memory", "cache", "overlap", "integrity", "crc32", "bundle", "telemetry")
        ),
        CatalogDomainPillar(
            id = "pillar_appearance_shortcuts",
            title = "Studio Theme, Aliases & Command Palette",
            catalogCoverage = "40k Cats 200–223 • Accessible Command Search & Custom Aliases",
            capabilitiesSummary = "Customizable workspace theme, accent palettes, fuzzy Command Palette search, persisted recents, context suggestions, and custom shortcut aliases.",
            primaryActionId = CommandPaletteEngine.ACTION_THEME_PICKER,
            secondaryActionId = CommandPaletteEngine.ACTION_RESET_DEFAULTS,
            keywords = listOf("theme", "palette", "alias", "shortcut", "palette", "ui", "dark", "light", "command")
        ),
        CatalogDomainPillar(
            id = "pillar_media_ai_assistant",
            title = "Media Library & Creative AI Assistant",
            catalogCoverage = "40k Cats 164–199, 240–248 • Asset Ingestion & Planning",
            capabilitiesSummary = "Browse downloaded and project media assets, manage AI planning guidance, and jump straight into timeline ingestion.",
            primaryActionId = CommandPaletteEngine.ACTION_VIDEO_LIBRARY,
            secondaryActionId = CommandPaletteEngine.ACTION_AI_ASSISTANT,
            keywords = listOf("media", "library", "import", "ai", "assistant", "footage", "cloud")
        )
    )

    fun searchPillars(
        query: String,
        availableActionIds: Set<String>? = null
    ): List<CatalogDomainPillar> {
        val visible = pillars.filter { pillar ->
            availableActionIds == null || pillar.primaryActionId in availableActionIds
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return visible
        val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return visible.filter { pillar ->
            val haystack = buildString {
                append(pillar.title.lowercase())
                append(' ')
                append(pillar.catalogCoverage.lowercase())
                append(' ')
                append(pillar.capabilitiesSummary.lowercase())
                append(' ')
                append(pillar.keywords.joinToString(" ").lowercase())
            }
            tokens.all { haystack.contains(it) }
        }
    }
}
