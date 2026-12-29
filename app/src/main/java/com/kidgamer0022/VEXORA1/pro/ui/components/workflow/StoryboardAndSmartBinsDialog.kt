package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetScanner
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkersEngine
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinClipOp
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinFilter
import com.kidgamer0022.VEXORA1.pro.engine.SmartBinPreset
import com.kidgamer0022.VEXORA1.pro.engine.TimelineStoryboardAndRetimeEngine
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.util.Locale

/**
 * Interactive Storyboard, Smart Bins Filter, Ripple Gap Closing, Ripple Trim,
 * and Batch Clip Retiming dialog backed directly by EditorViewModel.
 */
@Composable
fun StoryboardAndSmartBinsDialog(
    project: Project,
    viewModel: EditorViewModel?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var query by rememberSaveable { mutableStateOf("") }
    var selectedPreset by remember { mutableStateOf(SmartBinPreset.ALL) }
    var batchSpeed by remember { mutableFloatStateOf(1.0f) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val missingUris = remember(project) {
        ProjectAssetScanner.scanProject(context, project)
            .filter { it.isMissing }
            .map { it.uri }
            .toSet()
    }

    val entries = remember(project, query, selectedPreset, missingUris) {
        TimelineStoryboardAndRetimeEngine.filterStoryboardClips(
            project = project,
            filter = SmartBinFilter(query = query, preset = selectedPreset),
            missingMediaUris = missingUris
        )
    }

    val matchedIds = remember(entries) { entries.map { it.clip.id }.toSet() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(uiConfig.cardShape)
                .testTag("storyboard_smart_bins_dialog"),
            color = palette.surface,
            shape = uiConfig.cardShape,
            border = BorderStroke(1.dp, palette.border)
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewCarousel,
                            contentDescription = "Storyboard and Smart Bins",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Storyboard & Smart Bins",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${entries.size} matching clip(s) • ${project.tracks.size} tracks",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("storyboard_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close storyboard dialog",
                            tint = palette.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text("Filter by clip title, tag, folder, or caption...", fontSize = 11.sp, color = palette.textMuted)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("storyboard_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmartBinPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("smart_bin_${preset.name.lowercase()}")
                        )
                    }
                }

                if (viewModel != null) {
                    Surface(
                        color = palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val res = viewModel.closeTrackGaps(trackId = null, gapMs = 0L)
                                        statusText = res.summary
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accentPrimary,
                                        contentColor = palette.onAccentPrimary
                                    ),
                                    shape = uiConfig.buttonShape,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("storyboard_close_gaps_btn")
                                ) {
                                    Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ripple Close Gaps", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val res = viewModel.applyBatchClipRetiming(matchedIds, batchSpeed)
                                        statusText = res.summary
                                    },
                                    enabled = matchedIds.isNotEmpty(),
                                    shape = uiConfig.buttonShape,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("storyboard_apply_retime_btn")
                                ) {
                                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Retime ${String.format(Locale.US, "%.2fx", batchSpeed)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Speed", color = palette.textSecondary, fontSize = 10.sp)
                                Slider(
                                    value = batchSpeed,
                                    onValueChange = { batchSpeed = (kotlin.math.round(it * 20f) / 20f).coerceIn(0.25f, 3.0f) },
                                    valueRange = 0.25f..3.0f,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2fx", batchSpeed)}",
                                    color = palette.accentPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    SmartBinClipOp.ENABLE,
                                    SmartBinClipOp.DISABLE,
                                    SmartBinClipOp.LOCK,
                                    SmartBinClipOp.UNLOCK,
                                    SmartBinClipOp.PIN,
                                    SmartBinClipOp.DELETE
                                ).forEach { op ->
                                    OutlinedButton(
                                        onClick = {
                                            val res = viewModel.applyBatchClipMutation(matchedIds, op)
                                            statusText = res.summary
                                        },
                                        enabled = matchedIds.isNotEmpty(),
                                        shape = uiConfig.buttonShape,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("smart_bin_op_${op.name.lowercase()}")
                                    ) {
                                        Text(op.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (statusText != null) {
                    Text(
                        text = statusText!!,
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = palette.divider)

                if (entries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "No matching clips",
                            tint = palette.textMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No clips match this Smart Bin filter.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(entries, key = { it.clip.id }) { entry ->
                            val clip = entry.clip
                            Surface(
                                color = palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("storyboard_item_${clip.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${entry.orderIndex} ${clip.title.ifBlank { clip.type.label }}",
                                                color = palette.textPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("${entry.trackName} • ${ReviewMarkersEngine.formatTimestamp(clip.startTimeMs)}–${ReviewMarkersEngine.formatTimestamp(clip.endTimeMs)}")
                                                    append(" (${clip.speed}x)")
                                                    if (entry.gapBeforeMs > 0L) append(" • Gap +${entry.gapBeforeMs}ms")
                                                },
                                                color = palette.textSecondary,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (viewModel != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.selectClip(clip.id)
                                                        viewModel.seek(clip.startTimeMs)
                                                        onDismiss()
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("storyboard_jump_${clip.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Jump to clip",
                                                        tint = palette.accentPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val res = viewModel.reorderClipInTrack(clip.id, -1)
                                                        statusText = res.summary
                                                    },
                                                    enabled = !entry.trackLocked,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowBack,
                                                        contentDescription = "Move clip earlier",
                                                        tint = palette.textSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val res = viewModel.reorderClipInTrack(clip.id, 1)
                                                        statusText = res.summary
                                                    },
                                                    enabled = !entry.trackLocked,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowForward,
                                                        contentDescription = "Move clip later",
                                                        tint = palette.textSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (viewModel != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { viewModel.toggleClipEnabled(clip.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (clip.isEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = if (clip.isEnabled) "Disable clip" else "Enable clip",
                                                    tint = if (clip.isEnabled) palette.accentPrimary else palette.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val op = if (clip.isLocked) SmartBinClipOp.UNLOCK else SmartBinClipOp.LOCK
                                                    statusText = viewModel.applyBatchClipMutation(setOf(clip.id), op).summary
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (clip.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                                    contentDescription = if (clip.isLocked) "Unlock clip" else "Lock clip",
                                                    tint = if (clip.isLocked) palette.accentTertiary else palette.textSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.toggleClipPinned(clip.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = if (clip.isPinned) "Unpin clip" else "Pin clip",
                                                    tint = if (clip.isPinned) palette.accentSecondary else palette.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val nextDur = (clip.durationMs - 500L).coerceAtLeast(300L)
                                                    statusText = viewModel.rippleTrimClipDuration(clip.id, nextDur).summary
                                                },
                                                enabled = !clip.isLocked && !entry.trackLocked && clip.durationMs > 300L,
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text("-0.5s Ripple", fontSize = 9.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val nextDur = clip.durationMs + 500L
                                                    statusText = viewModel.rippleTrimClipDuration(clip.id, nextDur).summary
                                                },
                                                enabled = !clip.isLocked && !entry.trackLocked,
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text("+0.5s Ripple", fontSize = 9.sp)
                                            }
                                            IconButton(
                                                onClick = {
                                                    statusText = viewModel.applyBatchClipMutation(setOf(clip.id), SmartBinClipOp.DELETE).summary
                                                },
                                                enabled = !clip.isLocked && !clip.isPinned && !entry.trackLocked,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete clip",
                                                    tint = palette.danger,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
