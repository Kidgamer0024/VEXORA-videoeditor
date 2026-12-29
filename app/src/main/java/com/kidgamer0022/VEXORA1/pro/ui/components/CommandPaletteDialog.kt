package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.engine.CommandAction
import com.kidgamer0022.VEXORA1.pro.engine.CommandCategory
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.CommandPreferencesStore
import com.kidgamer0022.VEXORA1.pro.engine.CommandSuggestionContext
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

/**
 * Searchable command palette and keyboard shortcut guide with v1.8 custom aliases,
 * persisted recents, and context-aware suggestions wired exclusively to real callbacks.
 */
@Composable
fun CommandPaletteDialog(
    actionHandlers: Map<String, () -> Unit>,
    suggestionContext: CommandSuggestionContext = CommandSuggestionContext(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CommandCategory.ALL) }
    var recentIds by remember(context) { mutableStateOf(CommandPreferencesStore.loadRecents(context)) }
    var customAliases by remember(context) { mutableStateOf(CommandPreferencesStore.loadAliases(context)) }
    var editingAliasAction by remember { mutableStateOf<CommandAction?>(null) }
    var aliasInput by remember { mutableStateOf("") }

    val suggestions = remember(suggestionContext, actionHandlers.keys) {
        CommandPaletteEngine.suggestContextualCommands(
            context = suggestionContext,
            availableActionIds = actionHandlers.keys,
            limit = 3
        )
    }

    val results = remember(query, selectedCategory, recentIds, customAliases, actionHandlers.keys) {
        CommandPaletteEngine.searchCommands(
            query = query,
            category = selectedCategory,
            recentIds = recentIds,
            availableActionIds = actionHandlers.keys,
            customAliases = customAliases
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(uiConfig.cardShape)
                .testTag("command_palette_dialog"),
            color = palette.surface,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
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
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Command palette and shortcuts",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Commands & Shortcuts",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${results.size} available • Custom aliases supported",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("command_palette_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close command palette",
                            tint = palette.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text("Search actions, shortcuts, or aliases...", fontSize = 12.sp, color = palette.textMuted)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accentPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_palette_search_input")
                )

                if (query.isBlank() && selectedCategory == CommandCategory.ALL && suggestions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accentPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Suggested for this project",
                                color = palette.accentPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.forEach { suggested ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val handler = actionHandlers[suggested.action.id]
                                        if (handler != null) {
                                            val updatedRecents = CommandPaletteEngine.recordRecent(recentIds, suggested.action.id)
                                            recentIds = updatedRecents
                                            CommandPreferencesStore.saveRecents(context, updatedRecents)
                                            onDismiss()
                                            handler()
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = suggested.action.title,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("command_suggestion_${suggested.action.id}")
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CommandCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("command_category_${category.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                if (results.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No matching commands found",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Try proxy, macro, diagnostics, fit end, or a custom alias.",
                            color = palette.textMuted,
                            fontSize = 10.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results, key = { it.id }) { action ->
                            CommandRow(
                                action = action,
                                aliases = customAliases[action.id].orEmpty(),
                                onEditAlias = {
                                    aliasInput = ""
                                    editingAliasAction = action
                                },
                                onRun = {
                                    val handler = actionHandlers[action.id]
                                    if (handler != null) {
                                        val updatedRecents = CommandPaletteEngine.recordRecent(recentIds, action.id)
                                        recentIds = updatedRecents
                                        CommandPreferencesStore.saveRecents(context, updatedRecents)
                                        onDismiss()
                                        handler()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    editingAliasAction?.let { target ->
        val currentAliases = customAliases[target.id].orEmpty()
        AlertDialog(
            onDismissRequest = { editingAliasAction = null },
            title = { Text("Aliases for ${target.title}", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add a short keyword you can type to launch this command faster.",
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = aliasInput,
                        onValueChange = { aliasInput = it },
                        label = { Text("New alias (e.g. fit, px)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("command_alias_input")
                    )
                    if (currentAliases.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentAliases.forEach { alias ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        val next = CommandPaletteEngine.removeAlias(customAliases, target.id, alias)
                                        customAliases = next
                                        CommandPreferencesStore.saveAliases(context, next)
                                    },
                                    label = { Text("$alias ×", fontSize = 10.sp) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("command_alias_remove_$alias")
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = CommandPaletteEngine.addAlias(customAliases, target.id, aliasInput)
                        customAliases = next
                        CommandPreferencesStore.saveAliases(context, next)
                        aliasInput = ""
                        editingAliasAction = null
                    },
                    modifier = Modifier.testTag("command_alias_save_button")
                ) {
                    Text("Save Alias")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAliasAction = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun CommandRow(
    action: CommandAction,
    aliases: List<String>,
    onEditAlias: () -> Unit,
    onRun: () -> Unit
) {
    val palette = studioPalette()
    val shape = RoundedCornerShape(10.dp)
    val clickableModifier = if (action.isExecutableAction) {
        Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onRun)
            .testTag("command_row_${action.id}")
    } else {
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .testTag("shortcut_row_${action.id}")
    }

    Surface(
        shape = shape,
        color = palette.cardBg,
        border = BorderStroke(1.dp, if (action.isExecutableAction) palette.border else palette.divider),
        modifier = clickableModifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (action.isExecutableAction) Icons.Default.PlayArrow else Icons.Default.Keyboard,
                contentDescription = if (action.isExecutableAction) "Run ${action.title}" else "Shortcut guide",
                tint = if (action.isExecutableAction) palette.accentPrimary else palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = action.title,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = action.description,
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (aliases.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Aliases: ${aliases.joinToString(", ")}",
                        color = palette.accentSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            action.shortcutHint?.let { hint ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette.surfaceVariant,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = hint,
                        color = palette.textSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            if (action.isExecutableAction) {
                IconButton(
                    onClick = onEditAlias,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("command_alias_btn_${action.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Label,
                        contentDescription = "Manage aliases for ${action.title}",
                        tint = if (aliases.isNotEmpty()) palette.accentSecondary else palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
