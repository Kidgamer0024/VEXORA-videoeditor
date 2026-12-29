package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.engine.BatchOperation
import com.kidgamer0022.VEXORA1.pro.engine.MarkerNoteKind
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkerItem
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkersEngine
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkersStore
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig

/**
 * Chapters, beat markers, edit notes, review notes & continuity notes dialog supporting
 * Create, Edit/Rename, Duplicate, Delete, Lock/Unlock, Hide/Show, Enable/Disable,
 * playhead seek, and YouTube chapter / checklist export.
 */
@Composable
fun ReviewMarkersDialog(
    project: Project,
    viewModel: EditorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var items by remember(context, project.id) {
        mutableStateOf(ReviewMarkersStore.load(context, project.id))
    }
    var selectedKindFilter by remember { mutableStateOf<MarkerNoteKind?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var newKind by remember { mutableStateOf(MarkerNoteKind.CHAPTER) }
    var newTitle by remember { mutableStateOf("") }
    var newNote by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<ReviewMarkerItem?>(null) }
    var editTitleDraft by remember { mutableStateOf("") }
    var editNoteDraft by remember { mutableStateOf("") }

    fun persist(next: List<ReviewMarkerItem>) {
        items = next
        ReviewMarkersStore.save(context, project.id, next)
    }

    val filtered = remember(items, selectedKindFilter, searchQuery) {
        ReviewMarkersEngine.filterMarkers(
            items = items,
            kindFilter = selectedKindFilter,
            query = searchQuery,
            includeHidden = true
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = uiConfig.cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .clip(uiConfig.cardShape)
                .testTag("review_markers_dialog")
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
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Chapters, markers, and review notes",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Chapters, Markers & Notes",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${items.size} item(s) • Tap timestamp to seek",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("markers_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close markers and notes",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Quick Add section at current playhead
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarkerNoteKind.entries.forEach { kind ->
                        FilterChip(
                            selected = newKind == kind,
                            onClick = { newKind = kind },
                            label = { Text(kind.label, fontSize = 10.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("marker_new_kind_${kind.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("Title at playhead...", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("marker_new_title_input")
                    )
                    Button(
                        onClick = {
                            val nowTimeMs = viewModel.currentPlaybackTimeMs()
                            val next = ReviewMarkersEngine.addMarker(
                                items = items,
                                kind = newKind,
                                title = newTitle,
                                note = newNote,
                                timeMs = nowTimeMs
                            )
                            persist(next)
                            val added = next.maxByOrNull { it.updatedAtMs }
                            if (newKind == MarkerNoteKind.CHAPTER || newKind == MarkerNoteKind.BEAT) {
                                viewModel.addTimelineMarker(
                                    timeMs = nowTimeMs,
                                    name = added?.title ?: newKind.label,
                                    colorHex = newKind.colorHex
                                )
                            }
                            statusText = "Added ${newKind.label} at ${ReviewMarkersEngine.formatTimestamp(nowTimeMs)}"
                            newTitle = ""
                            newNote = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("marker_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = newNote,
                    onValueChange = { newNote = it },
                    placeholder = { Text("Optional review / continuity note", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marker_new_note_input")
                )

                // Search & kind filter
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter markers or notes...", fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marker_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedKindFilter == null,
                        onClick = { selectedKindFilter = null },
                        label = { Text("All (${items.size})", fontSize = 10.sp) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("marker_filter_all")
                    )
                    MarkerNoteKind.entries.forEach { kind ->
                        val count = items.count { it.kind == kind }
                        FilterChip(
                            selected = selectedKindFilter == kind,
                            onClick = { selectedKindFilter = kind },
                            label = { Text("${kind.label} ($count)", fontSize = 10.sp) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("marker_filter_${kind.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                // List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = "No markers or notes yet. Move the playhead and tap Add.",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    } else {
                        filtered.forEach { item ->
                            val kindColor = Color(item.kind.colorHex)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.cardBg,
                                border = BorderStroke(1.dp, if (item.isVisible) palette.border else palette.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("marker_row_${item.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = kindColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, kindColor.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    viewModel.seek(item.timeMs)
                                                    statusText = "Seeked to ${ReviewMarkersEngine.formatTimestamp(item.timeMs)}"
                                                }
                                                .testTag("marker_seek_${item.id}")
                                        ) {
                                            Text(
                                                text = ReviewMarkersEngine.formatTimestamp(item.timeMs),
                                                color = kindColor,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                color = if (item.isVisible && item.isEnabled) palette.textPrimary else palette.textMuted,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (item.note.isNotBlank()) "${item.kind.label} • ${item.note}" else item.kind.label,
                                                color = palette.textMuted,
                                                fontSize = 9.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { persist(ReviewMarkersEngine.toggleVisible(items, item.id)) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (item.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (item.isVisible) "Hide ${item.title}" else "Show ${item.title}",
                                                tint = if (item.isVisible) palette.accentPrimary else palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { persist(ReviewMarkersEngine.toggleLock(items, item.id)) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (item.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                                contentDescription = if (item.isLocked) "Unlock ${item.title}" else "Lock ${item.title}",
                                                tint = if (item.isLocked) palette.accentTertiary else palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (!item.isLocked) {
                                                    editTitleDraft = item.title
                                                    editNoteDraft = item.note
                                                    editingItem = item
                                                } else {
                                                    statusText = "Unlock '${item.title}' before editing"
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit ${item.title}",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                persist(ReviewMarkersEngine.duplicateMarker(items, item.id))
                                                statusText = "Duplicated '${item.title}'"
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Duplicate ${item.title}",
                                                tint = palette.accentSecondary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val (next, deleted) = ReviewMarkersEngine.deleteMarker(items, item.id)
                                                if (deleted) {
                                                    persist(next)
                                                    statusText = "Deleted '${item.title}'"
                                                } else {
                                                    statusText = "Unlock '${item.title}' before deleting"
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete ${item.title}",
                                                tint = if (item.isLocked) palette.textMuted else palette.danger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                statusText?.let { msg ->
                    Text(
                        text = msg,
                        color = palette.success,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("markers_status_text")
                    )
                }

                // Export / Bulk row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val chapters = ReviewMarkersEngine.exportChaptersText(items)
                            if (chapters.isEmpty()) {
                                statusText = "Add at least one visible Chapter marker first"
                            } else {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VEXORA Chapters", chapters))
                                statusText = "Copied YouTube chapters to clipboard"
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("markers_copy_chapters_btn")
                    ) {
                        Text("Copy Chapters", fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val checklist = ReviewMarkersEngine.exportNotesChecklist(items)
                            if (checklist.isEmpty()) {
                                statusText = "No enabled notes to copy"
                            } else {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VEXORA Review Notes", checklist))
                                statusText = "Copied review checklist to clipboard"
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("markers_copy_notes_btn")
                    ) {
                        Text("Copy Notes", fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val allHidden = items.isNotEmpty() && items.all { !it.isVisible }
                            val op = if (allHidden) BatchOperation.SHOW else BatchOperation.HIDE
                            persist(ReviewMarkersEngine.setAllState(items, selectedKindFilter, op))
                            statusText = "${op.label} applied to visible list"
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("markers_toggle_all_vis_btn")
                    ) {
                        Text(if (items.isNotEmpty() && items.all { !it.isVisible }) "Show All" else "Hide All", fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
    }

    editingItem?.let { target ->
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit ${target.kind.label}", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitleDraft,
                        onValueChange = { editTitleDraft = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("marker_edit_title_input")
                    )
                    OutlinedTextField(
                        value = editNoteDraft,
                        onValueChange = { editNoteDraft = it },
                        label = { Text("Note") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("marker_edit_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        persist(ReviewMarkersEngine.renameOrEdit(items, target.id, editTitleDraft, editNoteDraft))
                        editingItem = null
                        statusText = "Updated '${editTitleDraft.trim()}'"
                    },
                    modifier = Modifier.testTag("marker_edit_save_btn")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
