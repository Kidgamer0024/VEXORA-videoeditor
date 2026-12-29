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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.engine.BatchControlEngine
import com.kidgamer0022.VEXORA1.pro.engine.BatchOperation
import com.kidgamer0022.VEXORA1.pro.engine.BatchScope
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.Track
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

/**
 * Unified bulk & per-track matrix providing Enable/Disable, Lock/Unlock, Hide/Show,
 * Duplicate, Rename, and Delete controls wired to real undo-safe repository mutations.
 */
@Composable
fun LayerMatrixDialog(
    project: Project,
    viewModel: EditorViewModel,
    onDismiss: () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var selectedScope by remember { mutableStateOf(BatchScope.ALL_TRACKS) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var renamingTrack by remember { mutableStateOf<Track?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val summary = remember(project) { BatchControlEngine.summarize(project) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = uiConfig.cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(uiConfig.cardShape)
                .testTag("layer_matrix_dialog")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Layer and batch controls",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Layer & Clip Controls",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${summary.totalTracks} tracks (${summary.lockedTracks} locked, ${summary.hiddenTracks} hidden) • ${summary.totalClips} clips • ${summary.totalEffects} FX",
                                color = palette.textMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("layer_matrix_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close layer controls",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Bulk scope selector
                Text(
                    text = "Bulk action scope",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BatchScope.entries.forEach { scope ->
                        FilterChip(
                            selected = selectedScope == scope,
                            onClick = { selectedScope = scope },
                            label = { Text(scope.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("layer_scope_${scope.name.lowercase()}")
                        )
                    }
                }

                // Bulk operation grid (2 rows of 3)
                val operations = listOf(
                    listOf(BatchOperation.ENABLE, BatchOperation.DISABLE, BatchOperation.LOCK),
                    listOf(BatchOperation.UNLOCK, BatchOperation.SHOW, BatchOperation.HIDE)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    operations.forEach { rowOps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowOps.forEach { op ->
                                OutlinedButton(
                                    onClick = {
                                        val result = viewModel.applyBatchControlOperation(selectedScope, op)
                                        statusMessage = result.summary
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    shape = uiConfig.buttonShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("layer_op_${op.name.lowercase()}")
                                ) {
                                    Text(op.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = palette.success,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("layer_matrix_status_text")
                    )
                }

                HorizontalDivider(color = palette.divider)

                Text(
                    text = "Tracks (${project.tracks.size})",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    project.tracks.forEach { track ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardBg,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("layer_row_${track.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = track.name,
                                        color = if (track.isVisible) palette.textPrimary else palette.textMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val trackMeta = buildString {
                                        append(track.type.name.replace('_', ' '))
                                        append(" • ")
                                        append(track.clips.size)
                                        if (track.isLocked) append(" • Locked")
                                        if (!track.isVisible) append(" • Hidden")
                                    }
                                    Text(
                                        text = trackMeta,
                                        color = palette.textMuted,
                                        fontSize = 9.sp,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.toggleTrackVisibility(track.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("layer_vis_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (track.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (track.isVisible) "Hide ${track.name}" else "Show ${track.name}",
                                            tint = if (track.isVisible) palette.accentPrimary else palette.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleTrackLock(track.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("layer_lock_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (track.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = if (track.isLocked) "Unlock ${track.name}" else "Lock ${track.name}",
                                            tint = if (track.isLocked) palette.accentTertiary else palette.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renameDraft = track.name
                                            renamingTrack = track
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("layer_rename_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Rename ${track.name}",
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.duplicateTrack(track.id)
                                            statusMessage = "Duplicated '${track.name}'"
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("layer_dup_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Duplicate ${track.name}",
                                            tint = palette.accentSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    if (project.tracks.size > 1) {
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteTrack(track.id)
                                                statusMessage = "Removed '${track.name}'"
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("layer_del_${track.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete ${track.name}",
                                                tint = palette.danger,
                                                modifier = Modifier.size(18.dp)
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

    renamingTrack?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingTrack = null },
            title = { Text("Rename Layer", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Layer Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("layer_rename_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameTrack(target.id, renameDraft)
                        statusMessage = "Renamed to '${renameDraft.trim()}'"
                        renamingTrack = null
                    },
                    modifier = Modifier.testTag("layer_rename_confirm")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTrack = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
