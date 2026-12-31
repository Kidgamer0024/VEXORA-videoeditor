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
    ALL("All Plugins"),
    INSTALLED("Installed"),
    AVAILABLE("Available")
}

/**
 * Contiguous, non-overlapping slice of a parent suite's 3 feature catalogs assigned to a single plugin.
 */
data class PluginFeatureSlice(
    val suiteId: String,
    val actionStart: Int,
    val actionCount: Int,
    val domainStart: Int,
    val domainCount: Int,
    val subsystemStart: Int,
    val subsystemCount: Int
) {
    val totalFeatureCount: Int get() = actionCount + domainCount + subsystemCount
}

/**
 * One of the 10 functional discipline suites that group the 1,000 individual plugins.
 */
data class PluginSuiteDefinition(
    val id: String,
    val name: String,
    val shortName: String,
    val description: String,
    val accentColorHex: Long,
    val isCore: Boolean,
    val defaultEnabled: Boolean,
    val includedModules: List<String>,
    val primaryAction: PluginPackActionId,
    val actionLabel: String,
    val secondaryAction: PluginPackActionId? = null,
    val secondaryActionLabel: String? = null
)

data class PluginFeaturePack(
    val id: String,
    val suiteId: String,
    val suiteName: String,
    val pluginNumber: Int,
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
    val secondaryActionLabel: String? = null,
    val slice: PluginFeatureSlice
) {
    val catalogIndex: PackCatalogIndex
        get() = PluginPackCatalogData.indexesByPackId[suiteId]
            ?: PackCatalogIndex(emptyList(), emptyList(), emptyList())

    val actionMatrixCount: Int get() = slice.actionCount
    val domainSuiteCount: Int get() = slice.domainCount
    val subsystemCount: Int get() = slice.subsystemCount
    val featureCount: Int get() = slice.totalFeatureCount

    internal val searchTextLower: String = buildString {
        append('#').append(pluginNumber).append(' ')
        append('#').append(pluginNumber.toString().padStart(4, '0')).append(' ')
        append(name).append(' ')
        append(shortName).append(' ')
        append(suiteName).append(' ')
        append(description).append(' ')
        includedModules.forEach { append(it).append(' ') }
    }.lowercase()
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
 * 40,261 domain categories + 7,200 subsystems) into exactly 1,000 built-in,
 * offline-ready Kotlin plugins grouped across 10 functional discipline suites.
 * Zero dynamic code loading (.dex/.jar/.so).
 */
object PluginFeaturePackEngine {
    const val PLUGIN_PLATFORM_VERSION = "1.8306"
    const val TARGET_PLUGIN_COUNT = 1_000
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

    val suites: List<PluginSuiteDefinition> = listOf(
        PluginSuiteDefinition(
            id = PACK_CORE_PROJECT,
            name = "Core Studio & Project Engine",
            shortName = "Core",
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
        PluginSuiteDefinition(
            id = PACK_TIMELINE_STORYBOARD,
            name = "Timeline, Storyboard & Motion",
            shortName = "Timeline",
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
        PluginSuiteDefinition(
            id = PACK_VFX_COMPOSITING,
            name = "VFX, Masking & Compositing",
            shortName = "VFX",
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
        PluginSuiteDefinition(
            id = PACK_COLOR_SCIENCE,
            name = "Color Science & Grading",
            shortName = "Color",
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
        PluginSuiteDefinition(
            id = PACK_AUDIO_DSP,
            name = "Audio DSP & Beat Sync",
            shortName = "Audio",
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
        PluginSuiteDefinition(
            id = PACK_3D_SPATIAL,
            name = "3D Studio & Spatial FX",
            shortName = "3D Studio",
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
        PluginSuiteDefinition(
            id = PACK_TITLES_SUBTITLES,
            name = "Titles, Captions & Localization",
            shortName = "Captions",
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
        PluginSuiteDefinition(
            id = PACK_TEMPLATES_ASSETS,
            name = "Templates, Media & Asset Bins",
            shortName = "Assets",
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
        PluginSuiteDefinition(
            id = PACK_DELIVERY_RENDER,
            name = "Delivery QA, Render & Export",
            shortName = "Delivery",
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
        PluginSuiteDefinition(
            id = PACK_AUTOMATION_DIAGNOSTICS,
            name = "Automation, Macros & Diagnostics",
            shortName = "Macros",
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

    private val suitesById: Map<String, PluginSuiteDefinition> = suites.associateBy { it.id }

    val coreSuiteIds: Set<String> = suites.filter { it.isCore }.map { it.id }.toSet()

    /**
     * Exact proportional plugin count per suite summing to [TARGET_PLUGIN_COUNT] (1,000)
     * via the Largest Remainder (Hamilton) method.
     */
    val pluginCountBySuiteId: Map<String, Int> = allocatePluginsAcrossSuites(suites, TARGET_PLUGIN_COUNT)

    /**
     * All 1,000 individual built-in plugins partitioned cleanly across the 10 discipline suites.
     */
    val packs: List<PluginFeaturePack> = buildThousandPlugins()

    private val packsById: Map<String, PluginFeaturePack> = packs.associateBy { it.id }
    val packsBySuiteId: Map<String, List<PluginFeaturePack>> = packs.groupBy { it.suiteId }

    val allPackIds: Set<String> = packs.map { it.id }.toSet()
    val corePackIds: Set<String> = packs.filter { it.isCore }.map { it.id }.toSet()
    val defaultEnabledIds: Set<String> = packs.filter { it.isCore || it.defaultEnabled }.map { it.id }.toSet()

    val totalFeatureCount: Int = packs.sumOf { it.featureCount }
    val actionMatrixTotal: Int = packs.sumOf { it.actionMatrixCount }
    val domainSuiteTotal: Int = packs.sumOf { it.domainSuiteCount }
    val subsystemTotal: Int = packs.sumOf { it.subsystemCount }

    private fun allocatePluginsAcrossSuites(
        suiteDefs: List<PluginSuiteDefinition>,
        targetCount: Int
    ): Map<String, Int> {
        val weights = suiteDefs.map { suite ->
            val idx = PluginPackCatalogData.indexesByPackId[suite.id]
            suite.id to (idx?.totalFeatureCount ?: 0).coerceAtLeast(1)
        }
        val totalWeight = weights.sumOf { it.second }.toDouble()
        val floorAlloc = LinkedHashMap<String, Int>(weights.size)
        val remainders = ArrayList<Pair<String, Double>>(weights.size)
        var assigned = 0
        for ((id, w) in weights) {
            val exact = (w.toDouble() / totalWeight) * targetCount
            val fl = kotlin.math.floor(exact).toInt().coerceAtLeast(1)
            floorAlloc[id] = fl
            assigned += fl
            remainders.add(id to (exact - fl))
        }
        var diff = targetCount - assigned
        if (diff > 0) {
            val order = remainders.sortedByDescending { it.second }
            var i = 0
            while (diff > 0) {
                val id = order[i % order.size].first
                floorAlloc[id] = (floorAlloc[id] ?: 0) + 1
                diff--
                i++
            }
        } else if (diff < 0) {
            val order = remainders.sortedBy { it.second }
            var i = 0
            while (diff < 0) {
                val id = order[i % order.size].first
                val cur = floorAlloc[id] ?: 1
                if (cur > 1) {
                    floorAlloc[id] = cur - 1
                    diff++
                }
                i++
            }
        }
        return floorAlloc
    }

    private fun splitCounts(total: Int, parts: Int): IntArray {
        val out = IntArray(parts)
        if (parts <= 0 || total <= 0) return out
        val base = total / parts
        val rem = total % parts
        for (i in 0 until parts) {
            out[i] = if (i < rem) base + 1 else base
        }
        return out
    }

    private fun resolvePrimaryDomainTitle(index: PackCatalogIndex, domainStart: Int, domainCount: Int): String? {
        if (domainCount <= 0 || index.domainCategories.isEmpty()) return null
        var cursor = 0
        for (cat in index.domainCategories) {
            val next = cursor + cat.featureCount
            if (domainStart < next) return cat.title
            cursor = next
        }
        return index.domainCategories.last().title
    }

    private fun resolvePrimarySubsystemTitle(index: PackCatalogIndex, subStart: Int, subCount: Int): String? {
        if (subCount <= 0 || index.subsystems.isEmpty()) return null
        val subIdx = (subStart / PluginPackCatalogData.FEATURES_PER_SUBSYSTEM)
            .coerceIn(0, index.subsystems.lastIndex)
        return index.subsystems[subIdx]
    }

    private fun resolvePrimaryActionObject(index: PackCatalogIndex, actionStart: Int, actionCount: Int): String? {
        if (actionCount <= 0 || index.actionObjects.isEmpty()) return null
        var cursor = 0
        for (obj in index.actionObjects) {
            val next = cursor + obj.featureCount
            if (actionStart < next) return obj.name
            cursor = next
        }
        return index.actionObjects.last().name
    }

    private fun titleCase(raw: String): String =
        raw.split(" ").joinToString(" ") { word ->
            if (word.isEmpty()) word
            else word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
        }

    private fun buildThousandPlugins(): List<PluginFeaturePack> {
        val list = ArrayList<PluginFeaturePack>(TARGET_PLUGIN_COUNT)
        var globalNum = 1

        for (suite in suites) {
            val count = pluginCountBySuiteId[suite.id] ?: continue
            val index = PluginPackCatalogData.indexesByPackId[suite.id] ?: continue

            val actionCounts = splitCounts(index.actionFeatureCount, count)
            val domainCounts = splitCounts(index.domainFeatureCount, count)
            val subCounts = splitCounts(index.subsystemFeatureCount, count)

            var actionCursor = 0
            var domainCursor = 0
            var subCursor = 0
            val titleOccurrences = HashMap<String, Int>()

            for (i in 0 until count) {
                val aStart = actionCursor
                val aCnt = actionCounts[i]
                actionCursor += aCnt

                val dStart = domainCursor
                val dCnt = domainCounts[i]
                domainCursor += dCnt

                val sStart = subCursor
                val sCnt = subCounts[i]
                subCursor += sCnt

                val domTitle = resolvePrimaryDomainTitle(index, dStart, dCnt)
                val subTitle = resolvePrimarySubsystemTitle(index, sStart, sCnt)
                val actObj = resolvePrimaryActionObject(index, aStart, aCnt)

                val baseLabel = when {
                    domTitle != null -> domTitle
                    subTitle != null -> subTitle
                    actObj != null -> "${titleCase(actObj)} Controls"
                    else -> "${suite.shortName} Module"
                }
                val partIdx = (titleOccurrences[baseLabel] ?: 0) + 1
                titleOccurrences[baseLabel] = partIdx
                val uniqueName = if (partIdx == 1) baseLabel else "$baseLabel · Part $partIdx"

                val modules = buildList(3) {
                    if (domTitle != null) add(domTitle)
                    if (subTitle != null && subTitle != domTitle) add(subTitle)
                    if (actObj != null) add(titleCase(actObj))
                    if (isEmpty()) addAll(suite.includedModules.take(2))
                }

                val desc = buildString {
                    append(suite.shortName).append(" plugin")
                    if (actObj != null) {
                        append(" covering ").append(actObj)
                    }
                    if (subTitle != null) {
                        append(if (actObj != null) " and " else " covering ")
                        append(subTitle.lowercase())
                    }
                    append(" • ").append(formatCount(aCnt + dCnt + sCnt)).append(" features.")
                }

                val localStr = (i + 1).toString().padStart(3, '0')
                list.add(
                    PluginFeaturePack(
                        id = "${suite.id}_$localStr",
                        suiteId = suite.id,
                        suiteName = suite.name,
                        pluginNumber = globalNum,
                        name = uniqueName,
                        shortName = "${suite.shortName} #$localStr",
                        version = PLUGIN_PLATFORM_VERSION,
                        description = desc,
                        accentColorHex = suite.accentColorHex,
                        isCore = suite.isCore,
                        defaultEnabled = suite.defaultEnabled,
                        includedModules = modules,
                        primaryAction = suite.primaryAction,
                        actionLabel = suite.actionLabel,
                        secondaryAction = suite.secondaryAction,
                        secondaryActionLabel = suite.secondaryActionLabel,
                        slice = PluginFeatureSlice(
                            suiteId = suite.id,
                            actionStart = aStart,
                            actionCount = aCnt,
                            domainStart = dStart,
                            domainCount = dCnt,
                            subsystemStart = sStart,
                            subsystemCount = sCnt
                        )
                    )
                )
                globalNum++
            }
        }
        return list
    }

    fun getPack(packId: String): PluginFeaturePack? = packsById[packId]

    fun getSuite(suiteId: String): PluginSuiteDefinition? = suitesById[suiteId]

    fun isSuiteId(id: String): Boolean = id in suitesById

    /**
     * Checks whether an individual plugin ID OR a parent suite ID is enabled.
     * For suite IDs (used across editor/dialog gating), returns true when the suite is core
     * or at least one plugin in that suite is enabled.
     */
    fun isPackEnabled(enabledIds: Set<String>, packId: String): Boolean {
        if (packId in coreSuiteIds || packId in corePackIds) return true
        if (packId in suitesById) {
            if (packId in enabledIds) return true
            val suitePlugins = packsBySuiteId[packId] ?: return false
            return suitePlugins.any { it.id in enabledIds }
        }
        return packId in enabledIds
    }

    fun enabledCountInSuite(enabledIds: Set<String>, suiteId: String): Int {
        val suitePlugins = packsBySuiteId[suiteId] ?: return 0
        if (suiteId in coreSuiteIds) return suitePlugins.size
        return suitePlugins.count { it.id in enabledIds }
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
        val result = HashSet<String>(corePackIds.size + rawIds.size)
        result.addAll(corePackIds)
        for (id in rawIds) {
            if (id in packsById) result.add(id)
        }
        return result
    }

    fun togglePack(currentEnabled: Set<String>, packId: String): Set<String> {
        val sanitized = sanitizeEnabledIds(currentEnabled)
        // Allow toggling an entire suite if a suite ID is passed
        if (packId in suitesById) {
            if (packId in coreSuiteIds) return sanitized
            val suitePlugins = packsBySuiteId[packId] ?: return sanitized
            val allEnabled = suitePlugins.all { it.id in sanitized }
            return toggleSuite(sanitized, packId, enable = !allEnabled)
        }
        val pack = packsById[packId] ?: return sanitized
        if (pack.isCore) return sanitized
        return if (packId in sanitized) {
            sanitized - packId
        } else {
            sanitized + packId
        }
    }

    fun toggleSuite(currentEnabled: Set<String>, suiteId: String, enable: Boolean): Set<String> {
        val sanitized = sanitizeEnabledIds(currentEnabled)
        if (suiteId in coreSuiteIds) return sanitized
        val suitePlugins = packsBySuiteId[suiteId] ?: return sanitized
        val mutable = HashSet(sanitized)
        if (enable) {
            for (p in suitePlugins) mutable.add(p.id)
        } else {
            for (p in suitePlugins) mutable.remove(p.id)
        }
        return mutable
    }

    fun enableAll(): Set<String> = allPackIds

    fun coreOnly(): Set<String> = corePackIds

    fun encodeEnabledBitmask(enabledIds: Set<String>): String {
        val sanitized = sanitizeEnabledIds(enabledIds)
        val chars = CharArray(packs.size)
        for (i in packs.indices) {
            chars[i] = if (packs[i].id in sanitized) '1' else '0'
        }
        return String(chars)
    }

    fun decodeEnabledBitmask(bitmask: String?): Set<String> {
        if (bitmask.isNullOrEmpty() || bitmask.length != packs.size) {
            return defaultEnabledIds
        }
        val result = HashSet<String>(corePackIds.size + 64)
        result.addAll(corePackIds)
        for (i in packs.indices) {
            if (bitmask[i] == '1') {
                result.add(packs[i].id)
            }
        }
        return result
    }

    fun enabledFeatureCount(enabledIds: Set<String>): Int {
        val sanitized = sanitizeEnabledIds(enabledIds)
        var total = 0
        for (pack in packs) {
            if (pack.id in sanitized) total += pack.featureCount
        }
        return total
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
        enabledIds: Set<String>,
        suiteFilterId: String? = null
    ): List<PluginFeaturePack> {
        val sanitized = sanitizeEnabledIds(enabledIds)
        val q = query.trim().lowercase()
        val sourceList = if (suiteFilterId != null) {
            packsBySuiteId[suiteFilterId] ?: emptyList()
        } else {
            packs
        }
        return sourceList.filter { pack ->
            val matchesFilter = when (filter) {
                PluginPackFilter.ALL -> true
                PluginPackFilter.INSTALLED -> pack.id in sanitized
                PluginPackFilter.AVAILABLE -> pack.id !in sanitized
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            pack.searchTextLower.contains(q)
        }
    }

    private fun resolveSlice(packOrSuiteId: String): Pair<PluginFeatureSlice, PackCatalogIndex>? {
        val pack = packsById[packOrSuiteId]
        if (pack != null) {
            val idx = PluginPackCatalogData.indexesByPackId[pack.suiteId] ?: return null
            return pack.slice to idx
        }
        val idx = PluginPackCatalogData.indexesByPackId[packOrSuiteId] ?: return null
        return PluginFeatureSlice(
            suiteId = packOrSuiteId,
            actionStart = 0,
            actionCount = idx.actionFeatureCount,
            domainStart = 0,
            domainCount = idx.domainFeatureCount,
            subsystemStart = 0,
            subsystemCount = idx.subsystemFeatureCount
        ) to idx
    }

    /**
     * Deterministically streams a paginated slice of indexed features assigned to a specific
     * plugin (or an entire parent suite if a suite ID is passed) without materializing all
     * 147,461 strings in memory.
     */
    fun searchPackFeatures(
        packId: String,
        query: String = "",
        sourceFilter: PluginFeatureSource? = null,
        offset: Int = 0,
        limit: Int = 60
    ): List<PluginIndexedFeature> {
        val (slice, index) = resolveSlice(packId) ?: return emptyList()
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

        // 1. Domain Suite entries (exact contiguous spec range)
        if ((sourceFilter == null || sourceFilter == PluginFeatureSource.DOMAIN_SUITE) && slice.domainCount > 0) {
            var cursor = 0
            val rangeEnd = slice.domainStart + slice.domainCount
            for (cat in index.domainCategories) {
                val catStart = cursor
                val catEnd = cursor + cat.featureCount
                cursor = catEnd
                val overlapStart = maxOf(slice.domainStart, catStart)
                val overlapEnd = minOf(rangeEnd, catEnd)
                if (overlapStart >= overlapEnd) continue
                val countInCat = overlapEnd - overlapStart
                val specFrom = (overlapStart - catStart) + 1
                val specTo = overlapEnd - catStart
                val subtitle = if (countInCat == cat.featureCount) {
                    "Domain category #${cat.index} • ${formatCount(countInCat)} specs"
                } else {
                    "Domain #${cat.index} • Specs $specFrom–$specTo of ${cat.featureCount}"
                }
                if (q.isEmpty() || cat.title.lowercase().contains(q) || subtitle.lowercase().contains(q)) {
                    if (!emit(
                            PluginIndexedFeature(
                                id = "${packId}_dom_${cat.index}_$specFrom",
                                title = cat.title,
                                subtitle = subtitle,
                                source = PluginFeatureSource.DOMAIN_SUITE,
                                groupFeatureCount = countInCat
                            )
                        )
                    ) return results
                }
            }
        }

        // 2. Modular Subsystem entries (exact contiguous spec range)
        if ((sourceFilter == null || sourceFilter == PluginFeatureSource.SUBSYSTEM) && slice.subsystemCount > 0) {
            val perSub = PluginPackCatalogData.FEATURES_PER_SUBSYSTEM
            val rangeEnd = slice.subsystemStart + slice.subsystemCount
            index.subsystems.forEachIndexed { idx, subsys ->
                val subStart = idx * perSub
                val subEnd = subStart + perSub
                val overlapStart = maxOf(slice.subsystemStart, subStart)
                val overlapEnd = minOf(rangeEnd, subEnd)
                if (overlapStart >= overlapEnd) return@forEachIndexed
                val countInSub = overlapEnd - overlapStart
                val specFrom = (overlapStart - subStart) + 1
                val specTo = overlapEnd - subStart
                val subtitle = if (countInSub == perSub) {
                    "Modular engine subsystem • $perSub specs"
                } else {
                    "Engine subsystem • Specs $specFrom–$specTo of $perSub"
                }
                if (q.isEmpty() || subsys.lowercase().contains(q) || subtitle.lowercase().contains(q)) {
                    if (!emit(
                            PluginIndexedFeature(
                                id = "${packId}_sub_${idx + 1}_$specFrom",
                                title = subsys,
                                subtitle = subtitle,
                                source = PluginFeatureSource.SUBSYSTEM,
                                groupFeatureCount = countInSub
                            )
                        )
                    ) return results
                }
            }
        }

        // 3. Combinatorial Action Matrix entries (exact contiguous combination range)
        if ((sourceFilter == null || sourceFilter == PluginFeatureSource.ACTION_MATRIX) && slice.actionCount > 0) {
            val verbs = PluginPackCatalogData.verbs
            val targets = PluginPackCatalogData.targets
            val verbCount = verbs.size
            val targetCount = targets.size
            val rangeStart = slice.actionStart
            val rangeEnd = slice.actionStart + slice.actionCount

            if (q.isEmpty()) {
                val relOffset = (safeOffset - skipped).coerceAtLeast(0)
                if (safeOffset > skipped) skipped = safeOffset
                var targetGlobalCursor = rangeStart + relOffset
                if (targetGlobalCursor >= rangeEnd) return results

                var objGlobalStart = 0
                for (obj in index.actionObjects) {
                    val objGlobalEnd = objGlobalStart + obj.featureCount
                    if (targetGlobalCursor < objGlobalEnd && objGlobalEnd > rangeStart) {
                        var pos = maxOf(targetGlobalCursor, objGlobalStart)
                        val maxPos = minOf(objGlobalEnd, rangeEnd)
                        while (pos < maxPos && results.size < limit) {
                            val localIdx = pos - objGlobalStart
                            val verbIdx = (localIdx / targetCount) % verbCount
                            val targetIdx = localIdx % targetCount
                            val phrase = "${verbs[verbIdx]} ${obj.name} ${targets[targetIdx]}"
                            results.add(
                                PluginIndexedFeature(
                                    id = "${packId}_act_${obj.name}_$pos",
                                    title = phrase,
                                    subtitle = "Action matrix • ${obj.name}",
                                    source = PluginFeatureSource.ACTION_MATRIX,
                                    groupFeatureCount = 1
                                )
                            )
                            pos++
                            targetGlobalCursor = pos
                        }
                        if (results.size >= limit || targetGlobalCursor >= rangeEnd) return results
                    }
                    objGlobalStart = objGlobalEnd
                }
            } else {
                var objGlobalStart = 0
                for (obj in index.actionObjects) {
                    val objGlobalEnd = objGlobalStart + obj.featureCount
                    val overlapStart = maxOf(rangeStart, objGlobalStart)
                    val overlapEnd = minOf(rangeEnd, objGlobalEnd)
                    if (overlapStart < overlapEnd) {
                        val objMatches = obj.name.lowercase().contains(q)
                        for (pos in overlapStart until overlapEnd) {
                            val localIdx = pos - objGlobalStart
                            val verb = verbs[(localIdx / targetCount) % verbCount]
                            val target = targets[localIdx % targetCount]
                            if (!objMatches && !verb.lowercase().contains(q) && !target.lowercase().contains(q)) {
                                continue
                            }
                            val phrase = "$verb ${obj.name} $target"
                            if (phrase.lowercase().contains(q)) {
                                if (!emit(
                                        PluginIndexedFeature(
                                            id = "${packId}_act_${obj.name}_$pos",
                                            title = phrase,
                                            subtitle = "Action matrix • ${obj.name}",
                                            source = PluginFeatureSource.ACTION_MATRIX,
                                            groupFeatureCount = 1
                                        )
                                    )
                                ) return results
                            }
                        }
                    }
                    objGlobalStart = objGlobalEnd
                }
            }
        }

        return results
    }

    fun formatCount(value: Int): String = "%,d".format(value)
}
