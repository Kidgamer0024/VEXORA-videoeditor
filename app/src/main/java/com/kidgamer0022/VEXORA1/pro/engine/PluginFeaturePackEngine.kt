package com.kidgamer0022.VEXORA1.pro.engine

/**
 * Executable real actions available from the Main Menu Plugins screen.
 * Every button on a plugin pack card resolves to a real VEXORA engine, dialog, template, or tab.
 */
enum class PluginPackActionId {
    OPEN_ACTIVE_PROJECT,
    NEW_PROJECT,
    OPEN_STUDIO_3D,
    OPEN_MEDIA_LIBRARY,
    OPEN_SETTINGS,
    OPEN_STORYBOARD_BINS,
    OPEN_DELIVERY_QA_SRT,
    OPEN_LAYER_MATRIX,
    OPEN_MARKERS,
    OPEN_BRANCHES_PROFILES,
    OPEN_MACROS,
    COPY_DIAGNOSTICS,
    SAVE_CHECKPOINT,
    OPEN_EXPORT,
    CREATE_TEMPLATE_CINEMATIC,
    CREATE_TEMPLATE_GREENSCREEN,
    CREATE_TEMPLATE_PODCAST,
    CREATE_TEMPLATE_YOUTUBE,
    CREATE_TEMPLATE_VERTICAL_BEAT,
    CREATE_TEMPLATE_3D_PRODUCT;

    fun templateIdOrNull(): String? = when (this) {
        CREATE_TEMPLATE_CINEMATIC -> "tpl_cinematic_trailer"
        CREATE_TEMPLATE_GREENSCREEN -> "tpl_greenscreen_studio"
        CREATE_TEMPLATE_PODCAST -> "tpl_podcast_highlight"
        CREATE_TEMPLATE_YOUTUBE -> "tpl_youtube_talking_head"
        CREATE_TEMPLATE_VERTICAL_BEAT -> "tpl_vertical_beat"
        CREATE_TEMPLATE_3D_PRODUCT -> "tpl_3d_product"
        else -> null
    }
}

enum class PluginFeatureSource(val badgeLabel: String) {
    ACTION_MATRIX("100k Matrix"),
    DOMAIN_SUITE("40k Domains"),
    SUBSYSTEM("7.2k Engines")
}

data class PluginIndexedFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val source: PluginFeatureSource,
    val groupFeatureCount: Int = 1
)

enum class PluginPackFilter(val label: String) {
    ALL("All Packs"),
    INSTALLED("Installed"),
    AVAILABLE("Available")
}

data class PluginFeaturePack(
    val id: String,
    val name: String,
    val shortName: String,
    val version: String,
    val description: String,
    val accentColorHex: Long,
    val isCore: Boolean,
    val defaultEnabled: Boolean,
    val includedModules: List<String>,
    val primaryAction: PluginPackActionId,
    val actionLabel: String,
    val secondaryAction: PluginPackActionId? = null,
    val secondaryActionLabel: String? = null
) {
    val catalogIndex: PackCatalogIndex
        get() = PluginPackCatalogData.indexesByPackId[id]
            ?: PackCatalogIndex(emptyList(), emptyList(), emptyList())

    val actionMatrixCount: Int get() = catalogIndex.actionFeatureCount
    val domainSuiteCount: Int get() = catalogIndex.domainFeatureCount
    val subsystemCount: Int get() = catalogIndex.subsystemFeatureCount
    val featureCount: Int get() = catalogIndex.totalFeatureCount
}

data class PackCatalogSummary(
    val totalPacks: Int,
    val installedPacks: Int,
    val totalFeatures: Int,
    val activeFeatures: Int,
    val actionMatrixTotal: Int,
    val domainSuiteTotal: Int,
    val subsystemTotal: Int
)

/**
 * Organizes all 147,461 verified VEXORA capabilities (100,000 action matrix +
 * 40,261 domain categories + 7,200 subsystems) into 10 built-in, offline-ready
 * Kotlin Plugin Feature Packs. Zero dynamic code loading (.dex/.jar/.so).
 */
object PluginFeaturePackEngine {
    const val PLUGIN_PLATFORM_VERSION = "1.8304"
    const val EXPECTED_ACTION_MATRIX_TOTAL = 100_000
    const val EXPECTED_DOMAIN_SUITE_TOTAL = 40_261
    const val EXPECTED_SUBSYSTEM_TOTAL = 7_200
    const val EXPECTED_GRAND_TOTAL = 147_461

    const val PACK_CORE_PROJECT = "pack_core_project"
    const val PACK_TIMELINE_STORYBOARD = "pack_timeline_storyboard"
    const val PACK_VFX_COMPOSITING = "pack_vfx_compositing"
    const val PACK_COLOR_SCIENCE = "pack_color_science"
    const val PACK_AUDIO_DSP = "pack_audio_dsp"
    const val PACK_3D_SPATIAL = "pack_3d_spatial"
    const val PACK_TITLES_SUBTITLES = "pack_titles_subtitles"
    const val PACK_TEMPLATES_ASSETS = "pack_templates_assets"
    const val PACK_DELIVERY_RENDER = "pack_delivery_render"
    const val PACK_AUTOMATION_DIAGNOSTICS = "pack_automation_diagnostics"

    val packs: List<PluginFeaturePack> = listOf(
        PluginFeaturePack(
            id = "pack_core_project",
            name = "Core Studio & Project Engine",
            shortName = "Core",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Project architecture, branching, CRC32 checkpoints, settings profiles, backup manifests, and recovery tools.",
            accentColorHex = 0xFF00E5FFL,
            isCore = true,
            defaultEnabled = true,
            includedModules = listOf("Project Architecture", "Branching & Merge", "Spec Profiles", "CRC32 Checkpoints"),
            primaryAction = PluginPackActionId.OPEN_BRANCHES_PROFILES,
            actionLabel = "Branches & Profiles",
            secondaryAction = PluginPackActionId.SAVE_CHECKPOINT,
            secondaryActionLabel = "Save Checkpoint"
        ),
        PluginFeaturePack(
            id = "pack_timeline_storyboard",
            name = "Timeline, Storyboard & Motion Pack",
            shortName = "Timeline",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Multi-track editing, magnetic ripple trimming, storyboard sequencing, keyframes, smart bins, and retiming.",
            accentColorHex = 0xFF40C4FFL,
            isCore = true,
            defaultEnabled = true,
            includedModules = listOf("Storyboard Board", "Smart Bins", "Ripple Gap Close", "Speed Retiming"),
            primaryAction = PluginPackActionId.OPEN_STORYBOARD_BINS,
            actionLabel = "Storyboard & Bins",
            secondaryAction = PluginPackActionId.OPEN_ACTIVE_PROJECT,
            secondaryActionLabel = "Open Timeline"
        ),
        PluginFeaturePack(
            id = "pack_vfx_compositing",
            name = "VFX, Masking & Compositing Pack",
            shortName = "VFX",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Transitions, visual effects stacks, layer masking, chroma compositing, trackers, and batch layer controls.",
            accentColorHex = 0xFF7C4DFFL,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Layers & FX Matrix", "Green Screen Rig", "Mask & Blend Ops", "Track Controls"),
            primaryAction = PluginPackActionId.OPEN_LAYER_MATRIX,
            actionLabel = "Layers & FX Matrix",
            secondaryAction = PluginPackActionId.CREATE_TEMPLATE_GREENSCREEN,
            secondaryActionLabel = "VFX Starter"
        ),
        PluginFeaturePack(
            id = "pack_color_science",
            name = "Color Science & Grading Pack",
            shortName = "Color",
            version = PLUGIN_PLATFORM_VERSION,
            description = "LUT pipelines, scopes, exposure/wheels/curves, film emulation, HDR tone mapping, and shot color matching.",
            accentColorHex = 0xFFFFB300L,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Film Look Starter", "LUT & Scopes Spec", "Chroma Key Spec", "HDR Mastering"),
            primaryAction = PluginPackActionId.CREATE_TEMPLATE_CINEMATIC,
            actionLabel = "Cinematic Starter",
            secondaryAction = PluginPackActionId.OPEN_ACTIVE_PROJECT,
            secondaryActionLabel = "Open Editor"
        ),
        PluginFeaturePack(
            id = "pack_audio_dsp",
            name = "Audio DSP & Beat Sync Pack",
            shortName = "Audio",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Multi-track mixing, voice isolation, EQ/dynamics, loudness targeting, beat detection, and audio-reactive layers.",
            accentColorHex = 0xFF00E676L,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Podcast Starter", "Beat Montage", "Loudness Specs", "Audio Routing"),
            primaryAction = PluginPackActionId.CREATE_TEMPLATE_PODCAST,
            actionLabel = "Podcast Starter",
            secondaryAction = PluginPackActionId.CREATE_TEMPLATE_VERTICAL_BEAT,
            secondaryActionLabel = "Beat Montage"
        ),
        PluginFeaturePack(
            id = "pack_3d_spatial",
            name = "3D Studio & Spatial FX Pack",
            shortName = "3D Studio",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Interactive 3D scene maker, primitives, materials, lighting rigs, camera paths, depth maps, and spatial layers.",
            accentColorHex = 0xFF18FFFFL,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("3D Scene Maker", "Materials & Lighting", "3D Product Template", "Spatial Specs"),
            primaryAction = PluginPackActionId.OPEN_STUDIO_3D,
            actionLabel = "Launch 3D Studio",
            secondaryAction = PluginPackActionId.CREATE_TEMPLATE_3D_PRODUCT,
            secondaryActionLabel = "3D Showcase"
        ),
        PluginFeaturePack(
            id = "pack_titles_subtitles",
            name = "Titles, Captions & Localization Pack",
            shortName = "Captions",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Kinetic typography, SRT/VTT import & export, chapters, beat/review markers, and accessibility caption authoring.",
            accentColorHex = 0xFFFF6E40L,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("SRT / VTT Tool", "Chapter Markers", "Review Notes", "Accessibility Specs"),
            primaryAction = PluginPackActionId.OPEN_DELIVERY_QA_SRT,
            actionLabel = "Subtitles & QA",
            secondaryAction = PluginPackActionId.OPEN_MARKERS,
            secondaryActionLabel = "Chapters & Notes"
        ),
        PluginFeaturePack(
            id = "pack_templates_assets",
            name = "Templates, Media & Asset Bins Pack",
            shortName = "Assets",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Video library management, starter project templates, proxy workflows, metadata tagging, and relinking maps.",
            accentColorHex = 0xFFEA80FCL,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Media Library", "New Project Wizard", "Creator Template", "Proxy Specs"),
            primaryAction = PluginPackActionId.OPEN_MEDIA_LIBRARY,
            actionLabel = "Media Library",
            secondaryAction = PluginPackActionId.CREATE_TEMPLATE_YOUTUBE,
            secondaryActionLabel = "Creator Starter"
        ),
        PluginFeaturePack(
            id = "pack_delivery_render",
            name = "Delivery QA, Render & Export Pack",
            shortName = "Delivery",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Pre-export readiness audits, codec & container profiles, render queue orchestration, and portable project packages.",
            accentColorHex = 0xFFFF5252L,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Export Video", "Pre-Export QA", "Portable Bundle", "Codec Profiles"),
            primaryAction = PluginPackActionId.OPEN_EXPORT,
            actionLabel = "Export Project",
            secondaryAction = PluginPackActionId.OPEN_DELIVERY_QA_SRT,
            secondaryActionLabel = "Delivery QA"
        ),
        PluginFeaturePack(
            id = "pack_automation_diagnostics",
            name = "Automation, Macros & Diagnostics Pack",
            shortName = "Macros",
            version = PLUGIN_PLATFORM_VERSION,
            description = "Multi-step workflow macros, command palette rules, crash diagnostics bundles, cache budgets, and device profiles.",
            accentColorHex = 0xFFB0BEC5L,
            isCore = false,
            defaultEnabled = false,
            includedModules = listOf("Workflow Macros", "Diagnostics Bundle", "Studio Settings", "Plugin Specs"),
            primaryAction = PluginPackActionId.OPEN_MACROS,
            actionLabel = "Workflow Macros",
            secondaryAction = PluginPackActionId.COPY_DIAGNOSTICS,
            secondaryActionLabel = "Copy Diagnostics"
        )
    )

    val corePackIds: Set<String> = packs.filter { it.isCore }.map { it.id }.toSet()

    val defaultEnabledIds: Set<String> = packs.filter { it.isCore || it.defaultEnabled }.map { it.id }.toSet()

    val totalFeatureCount: Int get() = packs.sumOf { it.featureCount }

    val actionMatrixTotal: Int get() = packs.sumOf { it.actionMatrixCount }

    val domainSuiteTotal: Int get() = packs.sumOf { it.domainSuiteCount }

    val subsystemTotal: Int get() = packs.sumOf { it.subsystemCount }

    fun getPack(packId: String): PluginFeaturePack? = packs.firstOrNull { it.id == packId }

    fun isPackEnabled(enabledIds: Set<String>, packId: String): Boolean {
        if (packId in corePackIds) return true
        return packId in enabledIds
    }

    fun requiredPackForCommand(actionId: String): String? = when (actionId) {
        CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX -> PACK_VFX_COMPOSITING
        CommandPaletteEngine.ACTION_OPEN_MARKERS -> PACK_TITLES_SUBTITLES
        CommandPaletteEngine.ACTION_VIDEO_LIBRARY -> PACK_TEMPLATES_ASSETS
        CommandPaletteEngine.ACTION_OPEN_DELIVERY_SUBTITLES -> PACK_DELIVERY_RENDER
        CommandPaletteEngine.ACTION_OPEN_MACROS,
        CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS -> PACK_AUTOMATION_DIAGNOSTICS
        else -> null
    }

    fun isCommandAllowed(actionId: String, enabledIds: Set<String>): Boolean {
        val required = requiredPackForCommand(actionId) ?: return true
        return isPackEnabled(enabledIds, required)
    }

    fun requiredPackForToolTab(tabName: String): String? = when (tabName) {
        "MASKING" -> PACK_VFX_COMPOSITING
        "COLOR_GRADING" -> PACK_COLOR_SCIENCE
        "MODEL_3D" -> PACK_3D_SPATIAL
        else -> null
    }

    fun requiredPackForAddLayerTab(tabName: String): String? = when (tabName) {
        "AUDIO" -> PACK_AUDIO_DSP
        "TEMPLATES" -> PACK_TEMPLATES_ASSETS
        else -> null
    }

    fun requiredPackForAddSideTool(toolName: String): String? = when (toolName) {
        "TEXT" -> PACK_TITLES_SUBTITLES
        else -> null
    }

    fun requiredPackForDockOption(optionName: String): String? = when (optionName) {
        "EFFECTS",
        "CLIP_EFFECTS",
        "CLIP_FX_OPTIONS",
        "CLIP_ANIMATIONS",
        "CLIP_MASK",
        "CLIP_OUTLINE",
        "VIDEO_CHROMA_KEY",
        "REMOVE_BG",
        "UPSCALE" -> PACK_VFX_COMPOSITING

        "FILTERS",
        "COLORIZE" -> PACK_COLOR_SCIENCE

        "AUDIO",
        "CLIP_VOLUME",
        "AUDIO_EQ",
        "AUDIO_DUCKING",
        "AUDIO_REVERB",
        "AUDIO_PAN",
        "AUDIO_GATE",
        "AUDIO_PITCH",
        "AUDIO_ENVELOPE",
        "AUDIO_BEAT_VIZ" -> PACK_AUDIO_DSP

        "DEPTH_CLOUD" -> PACK_3D_SPATIAL

        "TEXT",
        "CAPTIONS",
        "VIDEO_MARKERS" -> PACK_TITLES_SUBTITLES

        else -> null
    }

    fun sanitizeEnabledIds(rawIds: Set<String>): Set<String> {
        val validIds = packs.map { it.id }.toSet()
        return (rawIds.intersect(validIds)) + corePackIds
    }

    fun togglePack(currentEnabled: Set<String>, packId: String): Set<String> {
        val sanitized = sanitizeEnabledIds(currentEnabled)
        val pack = getPack(packId) ?: return sanitized
        if (pack.isCore) return sanitized
        return if (packId in sanitized) {
            sanitized - packId
        } else {
            sanitized + packId
        }
    }

    fun enableAll(): Set<String> = packs.map { it.id }.toSet()

    fun coreOnly(): Set<String> = corePackIds

    fun enabledFeatureCount(enabledIds: Set<String>): Int {
        val sanitized = sanitizeEnabledIds(enabledIds)
        return packs.filter { it.id in sanitized }.sumOf { it.featureCount }
    }

    fun buildSummary(enabledIds: Set<String>): PackCatalogSummary {
        val sanitized = sanitizeEnabledIds(enabledIds)
        return PackCatalogSummary(
            totalPacks = packs.size,
            installedPacks = sanitized.size,
            totalFeatures = totalFeatureCount,
            activeFeatures = enabledFeatureCount(sanitized),
            actionMatrixTotal = actionMatrixTotal,
            domainSuiteTotal = domainSuiteTotal,
            subsystemTotal = subsystemTotal
        )
    }

    fun filterPacks(
        query: String,
        filter: PluginPackFilter,
        enabledIds: Set<String>
    ): List<PluginFeaturePack> {
        val sanitized = sanitizeEnabledIds(enabledIds)
        val q = query.trim().lowercase()
        return packs.filter { pack ->
            val matchesFilter = when (filter) {
                PluginPackFilter.ALL -> true
                PluginPackFilter.INSTALLED -> pack.id in sanitized
                PluginPackFilter.AVAILABLE -> pack.id !in sanitized
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true

            val index = pack.catalogIndex
            pack.name.lowercase().contains(q) ||
                pack.shortName.lowercase().contains(q) ||
                pack.description.lowercase().contains(q) ||
                pack.includedModules.any { it.lowercase().contains(q) } ||
                index.domainCategories.any { it.title.lowercase().contains(q) } ||
                index.subsystems.any { it.lowercase().contains(q) } ||
                index.actionObjects.any { it.name.lowercase().contains(q) }
        }
    }

    /**
     * Deterministically streams a paginated slice of indexed features for a pack without
     * materializing all 147,461 strings in memory.
     */
    fun searchPackFeatures(
        packId: String,
        query: String = "",
        sourceFilter: PluginFeatureSource? = null,
        offset: Int = 0,
        limit: Int = 60
    ): List<PluginIndexedFeature> {
        val index = PluginPackCatalogData.indexesByPackId[packId] ?: return emptyList()
        if (limit <= 0) return emptyList()
        val safeOffset = offset.coerceAtLeast(0)
        val q = query.trim().lowercase()
        val results = ArrayList<PluginIndexedFeature>(limit)
        var skipped = 0

        fun emit(item: PluginIndexedFeature): Boolean {
            if (skipped < safeOffset) {
                skipped++
                return true
            }
            results.add(item)
            return results.size < limit
        }

        // 1. Domain Suite entries (40k catalog)
        if (sourceFilter == null || sourceFilter == PluginFeatureSource.DOMAIN_SUITE) {
            for (cat in index.domainCategories) {
                val title = cat.title
                val subtitle = "Domain category #${cat.index} • ${formatCount(cat.featureCount)} specs"
                if (q.isEmpty() || title.lowercase().contains(q) || subtitle.lowercase().contains(q)) {
                    if (!emit(
                            PluginIndexedFeature(
                                id = "${packId}_dom_${cat.index}",
                                title = title,
                                subtitle = subtitle,
                                source = PluginFeatureSource.DOMAIN_SUITE,
                                groupFeatureCount = cat.featureCount
                            )
                        )
                    ) return results
                }
            }
        }

        // 2. Modular Subsystem entries (7.2k catalog)
        if (sourceFilter == null || sourceFilter == PluginFeatureSource.SUBSYSTEM) {
            index.subsystems.forEachIndexed { idx, subsys ->
                val subtitle = "Modular engine subsystem • ${PluginPackCatalogData.FEATURES_PER_SUBSYSTEM} specs"
                if (q.isEmpty() || subsys.lowercase().contains(q) || subtitle.lowercase().contains(q)) {
                    if (!emit(
                            PluginIndexedFeature(
                                id = "${packId}_sub_${idx + 1}",
                                title = subsys,
                                subtitle = subtitle,
                                source = PluginFeatureSource.SUBSYSTEM,
                                groupFeatureCount = PluginPackCatalogData.FEATURES_PER_SUBSYSTEM
                            )
                        )
                    ) return results
                }
            }
        }

        // 3. Combinatorial Action Matrix entries (100k catalog: verbs x objects x targets)
        if (sourceFilter == null || sourceFilter == PluginFeatureSource.ACTION_MATRIX) {
            val verbs = PluginPackCatalogData.verbs
            val targets = PluginPackCatalogData.targets
            val verbCount = verbs.size
            val targetCount = targets.size

            if (q.isEmpty()) {
                // Fast O(limit) index jump across all combinations in this pack
                var cursor = (safeOffset - skipped).coerceAtLeast(0)
                if (safeOffset > skipped) {
                    skipped = safeOffset
                }
                for (obj in index.actionObjects) {
                    val objCount = obj.featureCount
                    if (cursor >= objCount) {
                        cursor -= objCount
                        continue
                    }
                    while (cursor < objCount && results.size < limit) {
                        val verbIdx = (cursor / targetCount) % verbCount
                        val targetIdx = cursor % targetCount
                        val phrase = "${verbs[verbIdx]} ${obj.name} ${targets[targetIdx]}"
                        results.add(
                            PluginIndexedFeature(
                                id = "${packId}_act_${obj.name}_$cursor",
                                title = phrase,
                                subtitle = "Action matrix • ${obj.name}",
                                source = PluginFeatureSource.ACTION_MATRIX,
                                groupFeatureCount = 1
                            )
                        )
                        cursor++
                    }
                    if (results.size >= limit) return results
                    cursor = 0
                }
            } else {
                // Scan action objects matching query (checks verb, object name, or target)
                for (obj in index.actionObjects) {
                    val objMatches = obj.name.lowercase().contains(q)
                    val matchingVerbs = if (objMatches) {
                        verbs
                    } else {
                        verbs.filter { it.lowercase().contains(q) }
                    }
                    val verbsToWalk = matchingVerbs.ifEmpty { verbs }
                    val matchingTargets = if (objMatches || matchingVerbs.isNotEmpty()) {
                        targets
                    } else {
                        targets.filter { it.lowercase().contains(q) }
                    }
                    if (!objMatches && matchingVerbs.isEmpty() && matchingTargets.isEmpty()) continue

                    var emittedForObj = 0
                    for (verb in verbsToWalk) {
                        for (target in matchingTargets) {
                            if (emittedForObj >= obj.featureCount) break
                            val phrase = "$verb ${obj.name} $target"
                            if (phrase.lowercase().contains(q)) {
                                if (!emit(
                                        PluginIndexedFeature(
                                            id = "${packId}_act_${obj.name}_$emittedForObj",
                                            title = phrase,
                                            subtitle = "Action matrix • ${obj.name}",
                                            source = PluginFeatureSource.ACTION_MATRIX,
                                            groupFeatureCount = 1
                                        )
                                    )
                                ) return results
                            }
                            emittedForObj++
                        }
                        if (emittedForObj >= obj.featureCount) break
                    }
                }
            }
        }

        return results
    }

    fun formatCount(value: Int): String = "%,d".format(value)
}
