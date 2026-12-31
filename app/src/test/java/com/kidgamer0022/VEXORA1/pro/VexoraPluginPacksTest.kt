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
    fun versionIsUpdatedTo18306() {
        assertEquals("1.8306", BuildConfig.VERSION_NAME)
        assertEquals(15, BuildConfig.VERSION_CODE)
        assertEquals("1.8306", PluginFeaturePackEngine.PLUGIN_PLATFORM_VERSION)
    }

    @Test
    fun oneThousandPluginsSumToExact147461FeaturesWithDisjointSlices() {
        val plugins = PluginFeaturePackEngine.packs
        assertEquals(1_000, plugins.size)
        assertEquals(10, PluginFeaturePackEngine.suites.size)
        assertEquals(1_000, plugins.map { it.id }.toSet().size)
        assertEquals(1_000, plugins.map { it.pluginNumber }.toSet().size)
        assertEquals(1_000, plugins.map { it.name }.toSet().size)

        assertEquals(100_000, PluginFeaturePackEngine.actionMatrixTotal)
        assertEquals(40_261, PluginFeaturePackEngine.domainSuiteTotal)
        assertEquals(7_200, PluginFeaturePackEngine.subsystemTotal)
        assertEquals(147_461, PluginFeaturePackEngine.totalFeatureCount)

        // Ensure every plugin has positive features and exact per-suite contiguous slice coverage
        plugins.forEach { plugin ->
            assertTrue("${plugin.id} must have >= 1 feature", plugin.featureCount >= 1)
            assertEquals(
                plugin.actionMatrixCount + plugin.domainSuiteCount + plugin.subsystemCount,
                plugin.featureCount
            )
        }

        PluginFeaturePackEngine.suites.forEach { suite ->
            val index = PluginPackCatalogData.indexesByPackId[suite.id]!!
            val suitePlugins = PluginFeaturePackEngine.packsBySuiteId[suite.id]!!
            assertTrue("${suite.id} must contain at least 1 plugin", suitePlugins.isNotEmpty())
            assertEquals(index.actionFeatureCount, suitePlugins.sumOf { it.actionMatrixCount })
            assertEquals(index.domainFeatureCount, suitePlugins.sumOf { it.domainSuiteCount })
            assertEquals(index.subsystemFeatureCount, suitePlugins.sumOf { it.subsystemCount })
            assertEquals(index.totalFeatureCount, suitePlugins.sumOf { it.featureCount })

            // Verify disjoint contiguous ranges for action, domain, and subsystem slices
            var aCursor = 0
            var dCursor = 0
            var sCursor = 0
            suitePlugins.forEach { p ->
                assertEquals(aCursor, p.slice.actionStart)
                assertEquals(dCursor, p.slice.domainStart)
                assertEquals(sCursor, p.slice.subsystemStart)
                aCursor += p.slice.actionCount
                dCursor += p.slice.domainCount
                sCursor += p.slice.subsystemCount
            }
        }
    }

    @Test
    fun enableDisableProtectsCorePluginsAndSupportsSuiteBatchToggle() {
        assertEquals(PluginFeaturePackEngine.corePackIds, PluginFeaturePackEngine.defaultEnabledIds)
        val all = PluginFeaturePackEngine.enableAll()
        assertEquals(1_000, all.size)
        assertEquals(147_461, PluginFeaturePackEngine.enabledFeatureCount(all))

        // Core plugin cannot be disabled
        val firstCoreId = PluginFeaturePackEngine.packsBySuiteId[PluginFeaturePackEngine.PACK_CORE_PROJECT]!!.first().id
        val afterCoreToggle = PluginFeaturePackEngine.togglePack(all, firstCoreId)
        assertTrue(afterCoreToggle.contains(firstCoreId))
        assertEquals(1_000, afterCoreToggle.size)

        // Single optional plugin toggles cleanly without disabling sibling plugins in its suite
        val colorPlugins = PluginFeaturePackEngine.packsBySuiteId[PluginFeaturePackEngine.PACK_COLOR_SCIENCE]!!
        val firstColor = colorPlugins.first()
        val afterOptionalOff = PluginFeaturePackEngine.togglePack(all, firstColor.id)
        assertFalse(afterOptionalOff.contains(firstColor.id))
        assertEquals(999, afterOptionalOff.size)
        assertEquals(147_461 - firstColor.featureCount, PluginFeaturePackEngine.enabledFeatureCount(afterOptionalOff))
        assertTrue(PluginFeaturePackEngine.isPackEnabled(afterOptionalOff, PluginFeaturePackEngine.PACK_COLOR_SCIENCE))

        // Disabling entire optional suite removes all plugins in that suite and gates suite features off
        val afterColorSuiteOff = PluginFeaturePackEngine.toggleSuite(all, PluginFeaturePackEngine.PACK_COLOR_SCIENCE, enable = false)
        assertFalse(PluginFeaturePackEngine.isPackEnabled(afterColorSuiteOff, PluginFeaturePackEngine.PACK_COLOR_SCIENCE))
        assertEquals(1_000 - colorPlugins.size, afterColorSuiteOff.size)

        // Core-only mode retains only core plugins
        val coreOnly = PluginFeaturePackEngine.coreOnly()
        assertEquals(PluginFeaturePackEngine.corePackIds, coreOnly)
        assertTrue(coreOnly.isNotEmpty())
        val summary = PluginFeaturePackEngine.buildSummary(coreOnly)
        assertEquals(coreOnly.size, summary.installedPacks)
        assertEquals(1_000, summary.totalPacks)
        assertEquals(147_461, summary.totalFeatures)
    }

    @Test
    fun filterAndPaginatedFeatureSearchWorkForIndividualPluginsAndSuites() {
        val installedIds = PluginFeaturePackEngine.defaultEnabledIds
        val installed = PluginFeaturePackEngine.filterPacks("", PluginPackFilter.INSTALLED, installedIds)
        val available = PluginFeaturePackEngine.filterPacks("", PluginPackFilter.AVAILABLE, installedIds)
        assertEquals(1_000, installed.size + available.size)

        val subtitlePlugins = PluginFeaturePackEngine.filterPacks(
            query = "subtitle",
            filter = PluginPackFilter.ALL,
            enabledIds = installedIds,
            suiteFilterId = PluginFeaturePackEngine.PACK_TITLES_SUBTITLES
        )
        assertTrue(subtitlePlugins.isNotEmpty())
        assertTrue(subtitlePlugins.all { it.suiteId == PluginFeaturePackEngine.PACK_TITLES_SUBTITLES })

        // Lookup by plugin number badge (#0042)
        val byNum = PluginFeaturePackEngine.filterPacks("#0042", PluginPackFilter.ALL, installedIds)
        assertTrue(byNum.any { it.pluginNumber == 42 })

        // Individual plugin slice returns disjoint action matrix IDs from its neighbor
        val colorPlugins = PluginFeaturePackEngine.packsBySuiteId[PluginFeaturePackEngine.PACK_COLOR_SCIENCE]!!
        val sliceA = PluginFeaturePackEngine.searchPackFeatures(
            packId = colorPlugins[0].id,
            sourceFilter = PluginFeatureSource.ACTION_MATRIX,
            limit = 40
        )
        val sliceB = PluginFeaturePackEngine.searchPackFeatures(
            packId = colorPlugins[1].id,
            sourceFilter = PluginFeatureSource.ACTION_MATRIX,
            limit = 40
        )
        assertEquals(40, sliceA.size)
        assertEquals(40, sliceB.size)
        assertTrue(sliceA.map { it.id }.intersect(sliceB.map { it.id }.toSet()).isEmpty())

        // Suite-level pagination remains backwards compatible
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
    }

    @Test
    fun allTemplateActionsResolveAndEditorCommandCatalogExcludesDirectory() {
        val templateIds = ProjectTemplatesCatalog.templates.map { it.id }.toSet()
        PluginPackActionId.entries.mapNotNull { it.templateIdOrNull() }.forEach { id ->
            assertTrue("Template $id must exist in ProjectTemplatesCatalog", id in templateIds)
        }
        assertFalse(
            CommandPaletteEngine.catalog.any { it.id == CommandPaletteEngine.ACTION_OPEN_FEATURE_EXPLORER }
        )
    }

    @Test
    fun pluginStorePersistsAndReloadsThousandPluginBitmask() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val all = PluginFeaturePackStore.enableAll(context)
        assertEquals(1_000, all.size)

        val reloadedAll = PluginFeaturePackStore.load(context)
        assertEquals(1_000, reloadedAll.size)

        val audioPluginId = PluginFeaturePackEngine.packsBySuiteId[PluginFeaturePackEngine.PACK_AUDIO_DSP]!!.first().id
        val afterToggle = PluginFeaturePackStore.toggle(context, audioPluginId)
        assertFalse(afterToggle.contains(audioPluginId))
        val reloadedAfterSingle = PluginFeaturePackStore.load(context)
        assertFalse(reloadedAfterSingle.contains(audioPluginId))
        assertEquals(999, reloadedAfterSingle.size)

        val afterAudioSuiteOff = PluginFeaturePackStore.toggleSuite(context, PluginFeaturePackEngine.PACK_AUDIO_DSP, enable = false)
        assertFalse(PluginFeaturePackEngine.isPackEnabled(afterAudioSuiteOff, PluginFeaturePackEngine.PACK_AUDIO_DSP))
        assertFalse(PluginFeaturePackEngine.isPackEnabled(PluginFeaturePackStore.load(context), PluginFeaturePackEngine.PACK_AUDIO_DSP))

        val coreOnly = PluginFeaturePackStore.coreOnly(context)
        assertEquals(PluginFeaturePackEngine.corePackIds, coreOnly)
        assertEquals(PluginFeaturePackEngine.corePackIds, PluginFeaturePackStore.load(context))
    }

    @Test
    fun pluginGatingDisablesMappedFeaturesAcrossAllSurfaces() {
        val coreOnly = PluginFeaturePackEngine.coreOnly()

        assertTrue(PluginFeaturePackEngine.isPackEnabled(coreOnly, PluginFeaturePackEngine.PACK_CORE_PROJECT))
        assertTrue(PluginFeaturePackEngine.isPackEnabled(coreOnly, PluginFeaturePackEngine.PACK_TIMELINE_STORYBOARD))

        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_MARKERS, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_VIDEO_LIBRARY, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_DELIVERY_SUBTITLES, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_MACROS, coreOnly))
        assertFalse(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS, coreOnly))

        // Enabling a single VFX plugin enables VFX suite commands
        val oneVfxId = PluginFeaturePackEngine.packsBySuiteId[PluginFeaturePackEngine.PACK_VFX_COMPOSITING]!!.first().id
        val withOneVfx = PluginFeaturePackEngine.togglePack(coreOnly, oneVfxId)
        assertTrue(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX, withOneVfx))

        assertTrue(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_FIT_VIDEO_END, coreOnly))
        assertTrue(PluginFeaturePackEngine.isCommandAllowed(CommandPaletteEngine.ACTION_OPEN_STORYBOARD_BINS, coreOnly))

        val filtered = CommandPaletteEngine.searchCommands(query = "macro", enabledPackIds = coreOnly)
        assertFalse(filtered.any { it.id == CommandPaletteEngine.ACTION_OPEN_MACROS })
        val enabledAll = PluginFeaturePackEngine.enableAll()
        val withMacro = CommandPaletteEngine.searchCommands(query = "macro", enabledPackIds = enabledAll)
        assertTrue(withMacro.any { it.id == CommandPaletteEngine.ACTION_OPEN_MACROS })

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
