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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePack
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackEngine
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeaturePackStore
import com.kidgamer0022.VEXORA1.pro.engine.PluginFeatureSource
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
    var browsingPackId by rememberSaveable { mutableStateOf<String?>(null) }

    val summary = remember(enabledIds) { PluginFeaturePackEngine.buildSummary(enabledIds) }
    val filteredPacks = remember(searchQuery, activeFilter, enabledIds) {
        PluginFeaturePackEngine.filterPacks(searchQuery, activeFilter, enabledIds)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        contentDescription = "Plugin Feature Packs",
                                        tint = palette.onAccentContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Plugin Feature Packs",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Built-in offline Kotlin packs • v${PluginFeaturePackEngine.PLUGIN_PLATFORM_VERSION}",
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
                                    text = "${summary.installedPacks}/${summary.totalPacks} Active",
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
                                    text = "Total features across ${summary.totalPacks} plugin packs",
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
                                Text("Enable All 10 Packs", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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

            // 2. Search & Filter Controls
            item(key = "plugins_search_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Search packs, tools, categories, or features...",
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
                }
            }

            // 3. Empty Search Result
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
                                text = "No matching plugin packs",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Try clearing your search or switching filters.",
                                color = palette.textMuted,
                                fontSize = 12.sp
                            )
                            if (searchQuery.isNotEmpty() || activeFilter != PluginPackFilter.ALL) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        activeFilter = PluginPackFilter.ALL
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
                // 4. Plugin Pack Cards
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
                onExecuteAction = { action ->
                    if (!isEnabled && !pack.isCore) {
                        PluginFeaturePackStore.toggle(context, pack.id)
                    }
                    browsingPackId = null
                    onExecutePackAction(action)
                },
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
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Clickable plugin icon opens full details dialog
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
                        imageVector = iconForPack(pack.id),
                        contentDescription = "View details for ${pack.name}",
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Name & Description only
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pack.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    lineHeight = 16.sp
                )
            }

            // Toggle switch (core packs stay enabled)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginPackDetailsDialog(
    pack: PluginFeaturePack,
    isEnabled: Boolean,
    onTogglePack: () -> Unit,
    onExecuteAction: (PluginPackActionId) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val accent = Color(pack.accentColorHex)

    var query by rememberSaveable(pack.id) { mutableStateOf("") }
    var selectedSource by rememberSaveable(pack.id) { mutableStateOf<PluginFeatureSource?>(null) }
    var loadedLimit by rememberSaveable(pack.id, query, selectedSource) { mutableIntStateOf(60) }

    val features = remember(pack.id, query, selectedSource, loadedLimit) {
        PluginFeaturePackEngine.searchPackFeatures(
            packId = pack.id,
            query = query,
            sourceFilter = selectedSource,
            offset = 0,
            limit = loadedLimit
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = uiConfig.cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .testTag("plugin_feature_browser_dialog")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForPack(pack.id),
                                contentDescription = pack.name,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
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
                                if (pack.isCore) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.surfaceVariant
                                    ) {
                                        Text(
                                            text = "CORE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.accentPrimary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${PluginFeaturePackEngine.formatCount(pack.featureCount)} features • v${pack.version}",
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("plugin_browser_close_btn")
                    ) {
                        Text("Close", color = palette.textSecondary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text("Filter features in ${pack.shortName}...", color = palette.textMuted, fontSize = 12.sp)
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Filter features", tint = palette.textMuted)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear filter", tint = palette.textMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = uiConfig.buttonShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedContainerColor = palette.darkBg,
                        unfocusedContainerColor = palette.darkBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plugin_browser_search_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedSource == null,
                        onClick = { selectedSource = null },
                        label = { Text("All", fontSize = 10.sp) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    PluginFeatureSource.entries.forEach { src ->
                        FilterChip(
                            selected = selectedSource == src,
                            onClick = { selectedSource = if (selectedSource == src) null else src },
                            label = { Text(src.badgeLabel, fontSize = 10.sp) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp, max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "pack_overview") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = pack.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                lineHeight = 16.sp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceVariant.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BreakdownStat("Actions", pack.actionMatrixCount, palette.textPrimary, palette.textMuted)
                                BreakdownStat("Domains", pack.domainSuiteCount, palette.textPrimary, palette.textMuted)
                                BreakdownStat("Engines", pack.subsystemCount, palette.textPrimary, palette.textMuted)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pack.includedModules.forEach { module ->
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.cardBg,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Text(
                                            text = module,
                                            color = palette.textSecondary,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (features.isEmpty()) {
                        item {
                            Text(
                                text = "No matching entries for \"$query\".",
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(features, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            color = palette.textMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = palette.surfaceVariant
                                    ) {
                                        Text(
                                            text = item.source.badgeLabel,
                                            color = accent,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (features.size >= loadedLimit) {
                            item(key = "load_more") {
                                OutlinedButton(
                                    onClick = { loadedLimit += 60 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("plugin_browser_load_more_btn")
                                ) {
                                    Text(
                                        text = "Load More (showing ${features.size})",
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!pack.isCore) {
                        OutlinedButton(
                            onClick = onTogglePack,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("plugin_detail_toggle_${pack.id}")
                        ) {
                            Text(
                                text = if (isEnabled) "Disable Pack" else "Enable Pack",
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Button(
                        onClick = { onExecuteAction(pack.primaryAction) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF0A0F16)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("plugin_primary_${pack.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(pack.actionLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    val secondaryAction = pack.secondaryAction
                    val secondaryLabel = pack.secondaryActionLabel
                    if (secondaryAction != null && secondaryLabel != null) {
                        TextButton(
                            onClick = { onExecuteAction(secondaryAction) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("plugin_secondary_${pack.id}")
                        ) {
                            Text(secondaryLabel, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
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

@Composable
private fun BreakdownStat(label: String, count: Int, primaryColor: Color, mutedColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = PluginFeaturePackEngine.formatCount(count),
            color = primaryColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = mutedColor,
            fontSize = 9.sp
        )
    }
}

private fun iconForPack(packId: String): ImageVector = when (packId) {
    "pack_core_project" -> Icons.Default.SettingsApplications
    "pack_timeline_storyboard" -> Icons.Default.ViewTimeline
    "pack_vfx_compositing" -> Icons.Default.AutoFixHigh
    "pack_color_science" -> Icons.Default.ColorLens
    "pack_audio_dsp" -> Icons.Default.GraphicEq
    "pack_3d_spatial" -> Icons.Default.ViewInAr
    "pack_titles_subtitles" -> Icons.Default.Subtitles
    "pack_templates_assets" -> Icons.Default.FolderCopy
    "pack_delivery_render" -> Icons.Default.Download
    "pack_automation_diagnostics" -> Icons.Default.AutoGraph
    else -> Icons.Default.Verified
}
