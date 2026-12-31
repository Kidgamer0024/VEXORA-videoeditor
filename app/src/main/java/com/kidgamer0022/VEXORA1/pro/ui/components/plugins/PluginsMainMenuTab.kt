package com.kidgamer0022.VEXORA1.pro.ui.components.plugins

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePack
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackEngine
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackStore
import com.kidgamer0022.VEXORA1.pro.engine.PluginPackActionId
import com.kidgamer0022.VEXORA1.pro.engine.PluginPackFilter
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginsMainMenuTab(
    contentPadding: PaddingValues,
    onExecutePackAction: (PluginPackActionId) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    LaunchedEffect(context) {
        PluginFeaturePackStore.load(context)
    }

    val enabledIds by PluginFeaturePackStore.enabledPackIds.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(PluginPackFilter.ALL) }
    var activeSuiteId by rememberSaveable { mutableStateOf<String?>(null) }
    var browsingPackId by rememberSaveable { mutableStateOf<String?>(null) }

    val summary = remember(enabledIds) { PluginFeaturePackEngine.buildSummary(enabledIds) }
    val filteredPacks = remember(searchQuery, activeFilter, activeSuiteId, enabledIds) {
        PluginFeaturePackEngine.filterPacks(searchQuery, activeFilter, enabledIds, activeSuiteId)
    }
    val activeSuite = remember(activeSuiteId) {
        activeSuiteId?.let { PluginFeaturePackEngine.getSuite(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("plugins_main_menu_tab"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Summary Hero Banner
            item(key = "plugins_hero_banner") {
                Surface(
                    shape = uiConfig.cardShape,
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plugins_summary_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.accentContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Extension,
                                        contentDescription = "Plugin Library",
                                        tint = palette.onAccentContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Modular Plugin Library",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "1,000 offline Kotlin plugins • v${PluginFeaturePackEngine.PLUGIN_PLATFORM_VERSION}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.accentContainer
                            ) {
                                Text(
                                    text = "${PluginFeaturePackEngine.formatCount(summary.installedPacks)}/${PluginFeaturePackEngine.formatCount(summary.totalPacks)}",
                                    color = palette.onAccentContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = PluginFeaturePackEngine.formatCount(summary.totalFeatures),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.accentPrimary,
                                    lineHeight = 30.sp
                                )
                                Text(
                                    text = "Split across ${PluginFeaturePackEngine.formatCount(summary.totalPacks)} plugins in ${PluginFeaturePackEngine.suites.size} suites",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = PluginFeaturePackEngine.formatCount(summary.activeFeatures),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Active features",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        val progress = if (summary.totalFeatures > 0) {
                            (summary.activeFeatures.toFloat() / summary.totalFeatures.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.accentPrimary,
                            trackColor = palette.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CatalogCountBadge(
                                label = "${PluginFeaturePackEngine.formatCount(summary.actionMatrixTotal)} Actions",
                                tint = palette.accentPrimary
                            )
                            CatalogCountBadge(
                                label = "${PluginFeaturePackEngine.formatCount(summary.domainSuiteTotal)} Domains",
                                tint = palette.accentSecondary
                            )
                            CatalogCountBadge(
                                label = "${PluginFeaturePackEngine.formatCount(summary.subsystemTotal)} Engines",
                                tint = palette.accentTertiary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { PluginFeaturePackStore.enableAll(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accentPrimary,
                                    contentColor = palette.onAccentPrimary
                                ),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("plugins_enable_all_btn")
                            ) {
                                Text("Enable All 1,000", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { PluginFeaturePackStore.coreOnly(context) },
                                border = BorderStroke(1.dp, palette.border),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("plugins_core_only_btn")
                            ) {
                                Text("Core Only", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 2. Search, Status Filter & Suite Filter Chips
            item(key = "plugins_search_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search 1,000 plugins by name, #number, or suite...",
                                color = palette.textMuted,
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search plugins",
                                tint = palette.textMuted
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("plugins_search_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear plugin search",
                                        tint = palette.textMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = uiConfig.buttonShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plugins_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PluginPackFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            val count = when (filter) {
                                PluginPackFilter.ALL -> summary.totalPacks
                                PluginPackFilter.INSTALLED -> summary.installedPacks
                                PluginPackFilter.AVAILABLE -> summary.totalPacks - summary.installedPacks
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = filter },
                                label = {
                                    Text(
                                        text = "${filter.label} ($count)",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentContainer,
                                    selectedLabelColor = palette.onAccentContainer,
                                    containerColor = palette.surface,
                                    labelColor = palette.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.border,
                                    selectedBorderColor = palette.accentPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("plugins_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    // Horizontal Suite filter bar
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item(key = "suite_all") {
                            FilterChip(
                                selected = activeSuiteId == null,
                                onClick = { activeSuiteId = null },
                                label = { Text("All Suites", fontSize = 11.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentContainer,
                                    selectedLabelColor = palette.onAccentContainer,
                                    containerColor = palette.surface,
                                    labelColor = palette.textSecondary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("plugins_suite_all")
                            )
                        }
                        items(PluginFeaturePackEngine.suites, key = { it.id }) { suite ->
                            val selected = activeSuiteId == suite.id
                            val totalInSuite = PluginFeaturePackEngine.pluginCountBySuiteId[suite.id] ?: 0
                            val suiteAccent = Color(suite.accentColorHex)
                            FilterChip(
                                selected = selected,
                                onClick = { activeSuiteId = if (selected) null else suite.id },
                                label = {
                                    Text(
                                        text = "${suite.shortName} ($totalInSuite)",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = suiteAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = suiteAccent,
                                    containerColor = palette.surface,
                                    labelColor = palette.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.border,
                                    selectedBorderColor = suiteAccent
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("plugins_suite_${suite.id}")
                            )
                        }
                    }

                    // Batch toggle bar when a specific suite is selected
                    if (activeSuite != null) {
                        val totalInSuite = PluginFeaturePackEngine.pluginCountBySuiteId[activeSuite.id] ?: 0
                        val enabledInSuite = PluginFeaturePackEngine.enabledCountInSuite(enabledIds, activeSuite.id)
                        val suiteAccent = Color(activeSuite.accentColorHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = suiteAccent.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, suiteAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeSuite.name,
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$enabledInSuite/$totalInSuite plugins active",
                                        color = suiteAccent,
                                        fontSize = 11.sp
                                    )
                                }
                                if (!activeSuite.isCore) {
                                    val allOn = enabledInSuite >= totalInSuite
                                    OutlinedButton(
                                        onClick = {
                                            PluginFeaturePackStore.toggleSuite(context, activeSuite.id, enable = !allOn)
                                        },
                                        border = BorderStroke(1.dp, suiteAccent.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("plugins_suite_toggle_${activeSuite.id}")
                                    ) {
                                        Text(
                                            text = if (allOn) "Disable Suite" else "Enable Suite",
                                            color = suiteAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Showing count header
            item(key = "plugins_result_count") {
                Text(
                    text = "Showing ${PluginFeaturePackEngine.formatCount(filteredPacks.size)} of ${PluginFeaturePackEngine.formatCount(summary.totalPacks)} plugins",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // 4. Empty Search Result or Plugin Cards
            if (filteredPacks.isEmpty()) {
                item(key = "plugins_empty_state") {
                    Surface(
                        shape = uiConfig.cardShape,
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Extension,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No matching plugins",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try clearing your search or switching suite filters.",
                                color = palette.textMuted,
                                fontSize = 12.sp
                            )
                            if (searchQuery.isNotEmpty() || activeFilter != PluginPackFilter.ALL || activeSuiteId != null) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        activeFilter = PluginPackFilter.ALL
                                        activeSuiteId = null
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Reset Filters", color = palette.accentPrimary)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredPacks, key = { it.id }) { pack ->
                    val isEnabled = pack.id in enabledIds || pack.isCore
                    PluginPackCard(
                        pack = pack,
                        isEnabled = isEnabled,
                        onToggle = { PluginFeaturePackStore.toggle(context, pack.id) },
                        onOpenDetails = { browsingPackId = pack.id }
                    )
                }
            }
        }
    }

    browsingPackId?.let { packId ->
        val pack = remember(packId) { PluginFeaturePackEngine.getPack(packId) }
        if (pack != null) {
            val isEnabled = pack.id in enabledIds || pack.isCore
            PluginPackDetailsDialog(
                pack = pack,
                isEnabled = isEnabled,
                onTogglePack = { PluginFeaturePackStore.toggle(context, pack.id) },
                onDismiss = { browsingPackId = null }
            )
        }
    }
}

@Composable
private fun PluginPackCard(
    pack: PluginFeaturePack,
    isEnabled: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val accent = Color(pack.accentColorHex)
    val borderColor by animateColorAsState(
        targetValue = if (isEnabled) accent.copy(alpha = 0.55f) else palette.border,
        label = "PluginCardBorder"
    )

    Surface(
        shape = uiConfig.cardShape,
        color = palette.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plugin_pack_card_${pack.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onOpenDetails,
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("plugin_icon_${pack.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForSuite(pack.suiteId),
                        contentDescription = "View details for ${pack.name}",
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pack.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "#${pack.pluginNumber.toString().padStart(4, '0')}",
                            color = accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = pack.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = { if (!pack.isCore) onToggle() },
                enabled = !pack.isCore,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccentPrimary,
                    checkedTrackColor = accent,
                    disabledCheckedThumbColor = palette.onAccentPrimary.copy(alpha = 0.85f),
                    disabledCheckedTrackColor = accent.copy(alpha = 0.55f),
                    uncheckedThumbColor = palette.textMuted,
                    uncheckedTrackColor = palette.surfaceVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("plugin_toggle_${pack.id}")
            )
        }
    }
}

@Composable
private fun CatalogCountBadge(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

internal fun iconForSuite(suiteId: String): ImageVector = when (suiteId) {
    PluginFeaturePackEngine.PACK_CORE_PROJECT -> Icons.Default.SettingsApplications
    PluginFeaturePackEngine.PACK_TIMELINE_STORYBOARD -> Icons.Default.ViewTimeline
    PluginFeaturePackEngine.PACK_VFX_COMPOSITING -> Icons.Default.AutoFixHigh
    PluginFeaturePackEngine.PACK_COLOR_SCIENCE -> Icons.Default.ColorLens
    PluginFeaturePackEngine.PACK_AUDIO_DSP -> Icons.Default.GraphicEq
    PluginFeaturePackEngine.PACK_3D_SPATIAL -> Icons.Default.ViewInAr
    PluginFeaturePackEngine.PACK_TITLES_SUBTITLES -> Icons.Default.Subtitles
    PluginFeaturePackEngine.PACK_TEMPLATES_ASSETS -> Icons.Default.FolderCopy
    PluginFeaturePackEngine.PACK_DELIVERY_RENDER -> Icons.Default.Download
    PluginFeaturePackEngine.PACK_AUTOMATION_DIAGNOSTICS -> Icons.Default.AutoGraph
    else -> Icons.Default.Verified
}
