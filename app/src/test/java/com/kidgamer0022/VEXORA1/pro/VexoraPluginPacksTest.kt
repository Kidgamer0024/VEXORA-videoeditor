package com.kidgamer0022.VEXORA1.pro

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackEngine
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackStore
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeatureSource
import com.kidgamer0022.VEXORA1.pro.engine.PluginPackActionId
import com.kidgamer0022.VEXORA1.pro.engine.PluginPackCatalogData
import com.kidgamer0022.VEXORA1.pro.engine.PluginPackFilter
import com.kidgamer0022.VEXORA1.pro.engine.ProjectTemplatesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class VexoraPluginPacksTest {

    @Test
    fun versionIsUpdatedTo18304() {
        assertEquals("1.8304", BuildConfig.VERSION_NAME)
        assertEquals(13, BuildConfig.VERSION_CODE)
        assertEquals("1.8304", PluginFeaturePackEngine.PLUGIN_PLATFORM_VERSION)
    }

    @Test
    fun tenPluginPacksSumToExact147461Features() {
        val packs = PluginFeaturePackEngine.packs
        assertEquals(10, packs.size)
        assertEquals(PluginPackCatalogData.indexesByPackId.keys, packs.map { it.id }.toSet())

        assertEquals(100_000, PluginFeaturePackEngine.actionMatrixTotal)
        assertEquals(40_261, PluginFeaturePackEngine.domainSuiteTotal)
        assertEquals(7_200, PluginFeaturePackEngine.subsystemTotal)
        assertEquals(147_461, PluginFeaturePackEngine.totalFeatureCount)

        // Ensure every pack has non-zero features from all three catalogs
        packs.forEach { pack ->
            assertTrue("${pack.id} action count > 0", pack.actionMatrixCount > 0)
            assertTrue("${pack.id} domain count > 0", pack.domainSuiteCount > 0)
            assertTrue("${pack.id} subsystem count > 0", pack.subsystemCount > 0)
            assertEquals(
                pack.actionMatrixCount + pack.domainSuiteCount + pack.subsystemCount,
                pack.featureCount
            )
        }
    }

    @Test
    fun enableDisableProtectsCorePacksAndUpdatesSummary() {
        assertEquals(PluginFeaturePackEngine.corePackIds, PluginFeaturePackEngine.defaultEnabledIds)
        val all = PluginFeaturePackEngine.enableAll()
        assertEquals(10, all.size)
        assertEquals(147_461, PluginFeaturePackEngine.enabledFeatureCount(all))

        // Core pack cannot be disabled
        val afterCoreToggle = PluginFeaturePackEngine.togglePack(all, "pack_core_project")
        assertTrue(afterCoreToggle.contains("pack_core_project"))
        assertEquals(10, afterCoreToggle.size)

        // Optional pack toggles cleanly
        val afterOptionalOff = PluginFeaturePackEngine.togglePack(all, "pack_color_science")
        assertFalse(afterOptionalOff.contains("pack_color_science"))
        assertEquals(9, afterOptionalOff.size)
        val colorCount = PluginFeaturePackEngine.getPack("pack_color_science")!!.featureCount
        assertEquals(147_461 - colorCount, PluginFeaturePackEngine.enabledFeatureCount(afterOptionalOff))

        // Core-only mode retains only core packs
        val coreOnly = PluginFeaturePackEngine.coreOnly()
        assertEquals(PluginFeaturePackEngine.corePackIds, coreOnly)
        assertTrue(coreOnly.isNotEmpty())
        val summary = PluginFeaturePackEngine.buildSummary(coreOnly)
        assertEquals(coreOnly.size, summary.installedPacks)
        assertEquals(10, summary.totalPacks)
        assertEquals(147_461, summary.totalFeatures)
    }

    @Test
    fun filterAndPaginatedFeatureSearchWorkAcrossAllCatalogSources() {
        val installedIds = PluginFeaturePackEngine.defaultEnabledIds
        val installed = PluginFeaturePackEngine.filterPacks("", PluginPackFilter.INSTALLED, installedIds)
        val available = PluginFeaturePackEngine.filterPacks("", PluginPackFilter.AVAILABLE, installedIds)
        assertEquals(10, installed.size + available.size)

        val subtitlePacks = PluginFeaturePackEngine.filterPacks("subtitle", PluginPackFilter.ALL, installedIds)
        assertTrue(subtitlePacks.any { it.id == "pack_titles_subtitles" })

        // Verify pagination across domain -> subsystem -> action matrix
        val page1 = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_timeline_storyboard",
            offset = 0,
            limit = 60
        )
        val page2 = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_timeline_storyboard",
            offset = 60,
            limit = 60
        )
        assertEquals(60, page1.size)
        assertEquals(60, page2.size)
        assertTrue(page1.map { it.id }.intersect(page2.map { it.id }.toSet()).isEmpty())

        // Ensure all 3 sources can be browsed directly
        val domains = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_core_project",
            sourceFilter = PluginFeatureSource.DOMAIN_SUITE,
            limit = 100
        )
        val subsystems = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_core_project",
            sourceFilter = PluginFeatureSource.SUBSYSTEM,
            limit = 100
        )
        val actions = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_core_project",
            sourceFilter = PluginFeatureSource.ACTION_MATRIX,
            limit = 100
        )
        assertEquals(22, domains.size)
        assertEquals(6, subsystems.size)
        assertEquals(100, actions.size)
        assertTrue(actions.all { it.source == PluginFeatureSource.ACTION_MATRIX })

        // Search matches inside action matrix
        val searchHits = PluginFeaturePackEngine.searchPackFeatures(
            packId = "pack_color_science",
            query = "LUT files",
            sourceFilter = PluginFeatureSource.ACTION_MATRIX,
            limit = 25
        )
        assertEquals(25, searchHits.size)
        assertTrue(searchHits.all { it.title.contains("LUT files", ignoreCase = true) })
    }

    @Test
    fun allTemplateActionsResolveAndEditorCommandCatalogExcludesDirectory() {
        val templateIds = ProjectTemplatesCatalog.templates.map { it.id }.toSet()
        PluginPackActionId.entries.mapNotNull { it.templateIdOrNull() }.forEach { id ->
            assertTrue("Template $id must exist in ProjectTemplatesCatalog", id in templateIds)
        }

        // Plugin packs moved to Main Menu — editor command palette should not list the directory dialog
        assertFalse(
            CommandPaletteEngine.catalog.any { it.id == CommandPaletteEngine.ACTION_OPEN_FEATURE_EXPLORER }
        )
    }

    @Test
    fun pluginStorePersistsAndReloadsEnabledPacks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val all = PluginFeaturePackStore.enableAll(context)
        assertEquals(10, all.size)

        val reloadedAll = PluginFeaturePackStore.load(context)
        assertEquals(10, reloadedAll.size)

        val afterToggle = PluginFeaturePackStore.toggle(context, "pack_audio_dsp")
        assertFalse(afterToggle.contains("pack_audio_dsp"))
        assertEquals(9, PluginFeaturePackStore.load(context).size)

        val coreOnly = PluginFeaturePackStore.coreOnly(context)
        assertEquals(PluginFeaturePackEngine.corePackIds, coreOnly)
        assertEquals(PluginFeaturePackEngine.corePackIds, PluginFeaturePackStore.load(context))
    }

    @Test
    fun pluginGatingDisablesMappedFeaturesAcrossAllSurfaces() {
        val coreOnly = PluginFeaturePackEngine.coreOnly()

        // Core packs always remain enabled
        assertTrue(PluginFeaturePackEngine.isPackEnabled(coreOnly, PluginFeaturePackEngine.PACK_CORE_PROJECT))
        assertTrue(PluginFeaturePackEngine.isPackEnabled(coreOnly, PluginFeaturePackEngine.PACK_TIMELINE_STORYBOARD))

        // Optional packs are disabled in core-only mode
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_MARKERS, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_VIDEO_LIBRARY, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_DELIVERY_SUBTITLES, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_MACROS, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS, coreOnly))

        // Core commands stay allowed
        assertTrue(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_FIT_VIDEO_END, coreOnly))
        assertTrue(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_STORYBOARD_BINS, coreOnly))

        // Command palette search respects enabledPackIds
        val filtered = CommandPaletteEngine.searchCommands(query = "macro", enabledPackIds = coreOnly)
        assertFalse(filtered.any { it.id == CommandPaletteEngine.ACTION_OPEN_MACROS })
        val enabledAll = PluginFeaturePackEngine.enableAll()
        val withMacro = CommandPaletteEngine.searchCommands(query = "macro", enabledPackIds = enabledAll)
        assertTrue(withMacro.any { it.id == CommandPaletteEngine.ACTION_OPEN_MACROS })

        // Tool tabs, add-layer tabs, side tools, and dock options map to expected packs
        assertEquals(PluginFeaturePackEngine.PACK_COLOR_SCIENCE, PluginFeaturePackEngine.requiredPackForToolTab("COLOR_GRADING"))
        assertEquals(PluginFeaturePackEngine.PACK_3D_SPATIAL, PluginFeaturePackEngine.requiredPackForToolTab("MODEL_3D"))
        assertEquals(PluginFeaturePackEngine.PACK_VFX_COMPOSITING, PluginFeaturePackEngine.requiredPackForToolTab("MASKING"))
        assertEquals(PluginFeaturePackEngine.PACK_AUDIO_DSP, PluginFeaturePackEngine.requiredPackForAddLayerTab("AUDIO"))
        assertEquals(PluginFeaturePackEngine.PACK_TEMPLATES_ASSETS, PluginFeaturePackEngine.requiredPackForAddLayerTab("TEMPLATES"))
        assertEquals(PluginFeaturePackEngine.PACK_TITLES_SUBTITLES, PluginFeaturePackEngine.requiredPackForAddSideTool("TEXT"))
        assertEquals(PluginFeaturePackEngine.PACK_AUDIO_DSP, PluginFeaturePackEngine.requiredPackForDockOption("AUDIO_EQ"))
        assertEquals(PluginFeaturePackEngine.PACK_VFX_COMPOSITING, PluginFeaturePackEngine.requiredPackForDockOption("EFFECTS"))
        assertEquals(PluginFeaturePackEngine.PACK_COLOR_SCIENCE, PluginFeaturePackEngine.requiredPackForDockOption("FILTERS"))
        assertEquals(PluginFeaturePackEngine.PACK_3D_SPATIAL, PluginFeaturePackEngine.requiredPackForDockOption("DEPTH_CLOUD"))
        assertEquals(PluginFeaturePackEngine.PACK_TITLES_SUBTITLES, PluginFeaturePackEngine.requiredPackForDockOption("CAPTIONS"))
    }
}
