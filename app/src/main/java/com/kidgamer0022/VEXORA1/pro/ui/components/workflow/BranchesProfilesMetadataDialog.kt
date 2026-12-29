package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.kidgamer0022.VEXORA1.pro.data.StudioSettingsManager
import com.kidgamer0022.VEXORA1.pro.engine.ProjectBranchRecord
import com.kidgamer0022.VEXORA1.pro.engine.ProjectMetadataRecord
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchStore
import com.kidgamer0022.VEXORA1.pro.engine.ProjectSpecProfile
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProjectHubTab(val label: String) {
    BRANCHES("Branches"),
    PROFILES("Profiles"),
    METADATA("Metadata")
}

/**
 * Unified dialog covering Categories 1-10 & 280 core workflows:
 * lossless project branching/diff/merge, crash-session recovery checkpoints,
 * reusable spec profiles, and editable project metadata.
 */
@Composable
fun BranchesProfilesMetadataDialog(
    project: Project,
    viewModel: EditorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var activeTab by remember { mutableStateOf(ProjectHubTab.BRANCHES) }
    var branches by remember(context, project.id) {
        mutableStateOf(ProjectProfileAndBranchStore.loadBranches(context, project.id))
    }
    var profiles by remember(context) {
        mutableStateOf(ProjectProfileAndBranchStore.loadAllProfiles(context))
    }
    var checkpoint by remember(context, project.id) {
        mutableStateOf(ProjectProfileAndBranchStore.loadCheckpoint(context, project.id))
    }
    val initialMeta = remember(context, project.id) {
        ProjectProfileAndBranchStore.loadMetadata(context, project.id)
    }

    var branchNameInput by remember { mutableStateOf("") }
    var profileNameInput by remember { mutableStateOf("") }
    var authorInput by remember(project.id) { mutableStateOf(initialMeta.author) }
    var clientInput by remember(project.id) { mutableStateOf(initialMeta.client) }
    var copyrightInput by remember(project.id) { mutableStateOf(initialMeta.copyrightNotice) }
    var tagsInput by remember(project.id) { mutableStateOf(initialMeta.tags.joinToString(", ")) }
    var notesInput by remember(project.id) { mutableStateOf(initialMeta.notes) }
    var statusText by remember { mutableStateOf<String?>(null) }

    fun persistBranches(next: List<ProjectBranchRecord>) {
        branches = next
        ProjectProfileAndBranchStore.saveBranches(context, project.id, next)
    }

    fun persistProfiles(next: List<ProjectSpecProfile>) {
        profiles = next
        ProjectProfileAndBranchStore.saveCustomProfiles(context, next)
    }

    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = uiConfig.cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .clip(uiConfig.cardShape)
                .testTag("branches_profiles_dialog")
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
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Branches, profiles, and metadata",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Branches, Profiles & Meta",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${branches.size} branch(es) • ${profiles.size} profile(s) • Recovery ready",
                                color = palette.textMuted,
                                fontSize = 9.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("branches_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close branches and profiles",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProjectHubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = {
                                activeTab = tab
                                statusText = null
                            },
                            label = { Text(tab.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentContainer,
                                selectedLabelColor = palette.onAccentContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("hub_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = palette.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 410.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        ProjectHubTab.BRANCHES -> {
                            // Recovery Checkpoint card
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surfaceVariant,
                                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Recovery Checkpoint",
                                        color = palette.accentPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = checkpoint?.let {
                                            "Saved ${dateFmt.format(Date(it.savedAtMs))} • ${it.trackCount} track(s), ${it.clipCount} clip(s) • CRC32 ${it.crc32Hex}"
                                        } ?: "No checkpoint saved yet for this project.",
                                        color = palette.textSecondary,
                                        fontSize = 9.sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val cp = ProjectProfileAndBranchEngine.buildRecoveryCheckpoint(
                                                    project = project,
                                                    reason = "Manual checkpoint"
                                                )
                                                ProjectProfileAndBranchStore.saveCheckpoint(context, cp)
                                                checkpoint = cp
                                                statusText = "Saved recovery checkpoint (${cp.crc32Hex})"
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accentPrimary,
                                                contentColor = palette.onAccentPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("recovery_save_btn")
                                        ) {
                                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        if (checkpoint != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    val restored = checkpoint?.let {
                                                        ProjectProfileAndBranchEngine.restoreFromCheckpoint(it)
                                                    }
                                                    if (restored != null) {
                                                        viewModel.restoreProjectSnapshot(restored, "Restore Recovery Checkpoint")
                                                        statusText = "Restored from checkpoint"
                                                    } else {
                                                        statusText = "Checkpoint failed CRC verification"
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("recovery_restore_btn")
                                            ) {
                                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Restore", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Create Branch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = branchNameInput,
                                    onValueChange = { branchNameInput = it },
                                    placeholder = { Text("New branch name...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("branch_name_input")
                                )
                                Button(
                                    onClick = {
                                        val (next, created) = ProjectProfileAndBranchEngine.createBranch(
                                            branches = branches,
                                            project = project,
                                            name = branchNameInput
                                        )
                                        persistBranches(next)
                                        branchNameInput = ""
                                        statusText = "Created branch '${created.name}'"
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("branch_create_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Branch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (branches.isEmpty()) {
                                Text(
                                    text = "Create a branch to save alternate edits, inspect diffs, or merge missing tracks later.",
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                branches.forEach { branch ->
                                    val diff = remember(project, branch) {
                                        ProjectProfileAndBranchEngine.computeDiff(project, branch)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.cardBg,
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = branch.name,
                                                    color = palette.textPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = dateFmt.format(Date(branch.createdAtMs)),
                                                    color = palette.textMuted,
                                                    fontSize = 9.sp
                                                )
                                            }
                                            Text(
                                                text = diff?.summary ?: "Checksum mismatch — cannot diff",
                                                color = palette.textSecondary,
                                                fontSize = 9.sp
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val decoded = ProjectProfileAndBranchEngine.decodeBranchProject(branch)
                                                        if (decoded != null) {
                                                            viewModel.restoreProjectSnapshot(decoded, "Switch to '${branch.name}'")
                                                            statusText = "Restored branch '${branch.name}'"
                                                        } else {
                                                            statusText = "Branch failed CRC check"
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Restore", fontSize = 10.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val merged = ProjectProfileAndBranchEngine.mergeMissingFromBranch(project, branch)
                                                        if (merged != null && merged.second > 0) {
                                                            viewModel.restoreProjectSnapshot(merged.first, "Merge '${branch.name}'")
                                                            statusText = "Merged ${merged.second} missing item(s) from '${branch.name}'"
                                                        } else {
                                                            statusText = "No missing tracks or markers to merge"
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Merge", fontSize = 10.sp)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        persistBranches(ProjectProfileAndBranchEngine.toggleBranchLock(branches, branch.id))
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = if (branch.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                                        contentDescription = if (branch.isLocked) "Unlock branch" else "Lock branch",
                                                        tint = if (branch.isLocked) palette.accentTertiary else palette.textMuted,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val (next, deleted) = ProjectProfileAndBranchEngine.deleteBranch(branches, branch.id)
                                                        if (deleted) {
                                                            persistBranches(next)
                                                            statusText = "Deleted '${branch.name}'"
                                                        } else {
                                                            statusText = "Unlock '${branch.name}' before deleting"
                                                        }
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete branch",
                                                        tint = if (branch.isLocked) palette.textMuted else palette.danger,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProjectHubTab.PROFILES -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = profileNameInput,
                                    onValueChange = { profileNameInput = it },
                                    placeholder = { Text("Save current spec as...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_name_input")
                                )
                                Button(
                                    onClick = {
                                        val clean = profileNameInput.trim().ifBlank {
                                            "${project.resolution.name} ${project.frameRate.fps}fps"
                                        }
                                        val created = ProjectSpecProfile(
                                            name = clean,
                                            resolution = project.resolution,
                                            frameRate = project.frameRate,
                                            aspectRatio = project.aspectRatio,
                                            useProxies = StudioSettingsManager.settings.value.defaultUseProxies,
                                            isBuiltIn = false
                                        )
                                        persistProfiles(profiles + created)
                                        profileNameInput = ""
                                        statusText = "Saved profile '$clean'"
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("profile_save_btn")
                                ) {
                                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            profiles.forEach { profile ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.cardBg,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = profile.name,
                                                color = palette.textPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${profile.resolution.width}x${profile.resolution.height} • ${profile.frameRate.fps} fps • ${profile.aspectRatio.ratioText}" +
                                                    if (profile.useProxies) " • Proxies" else "",
                                                color = palette.textMuted,
                                                fontSize = 9.sp
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.updateProjectVideoSettings(
                                                    resolution = profile.resolution,
                                                    frameRate = profile.frameRate,
                                                    aspectRatio = profile.aspectRatio,
                                                    previewBgColorHex = project.previewBgColorHex
                                                )
                                                viewModel.setUseProxiesEnabled(profile.useProxies)
                                                statusText = "Applied '${profile.name}'"
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Text("Apply", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (!profile.isBuiltIn) {
                                            IconButton(
                                                onClick = {
                                                    persistProfiles(profiles.filterNot { it.id == profile.id })
                                                    statusText = "Deleted '${profile.name}'"
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete profile ${profile.name}",
                                                    tint = palette.danger,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProjectHubTab.METADATA -> {
                            OutlinedTextField(
                                value = authorInput,
                                onValueChange = { authorInput = it },
                                label = { Text("Author / Editor", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("meta_author_input")
                            )
                            OutlinedTextField(
                                value = clientInput,
                                onValueChange = { clientInput = it },
                                label = { Text("Client / Series", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("meta_client_input")
                            )
                            OutlinedTextField(
                                value = copyrightInput,
                                onValueChange = { copyrightInput = it },
                                label = { Text("Copyright Notice", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("meta_copyright_input")
                            )
                            OutlinedTextField(
                                value = tagsInput,
                                onValueChange = { tagsInput = it },
                                label = { Text("Tags (comma separated)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("meta_tags_input")
                            )
                            OutlinedTextField(
                                value = notesInput,
                                onValueChange = { notesInput = it },
                                label = { Text("Project Notes", fontSize = 11.sp) },
                                modifier = Modifier.fillMaxWidth().testTag("meta_notes_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val record = ProjectMetadataRecord(
                                            author = authorInput.trim(),
                                            client = clientInput.trim(),
                                            copyrightNotice = copyrightInput.trim(),
                                            tags = ProjectProfileAndBranchEngine.parseTags(tagsInput),
                                            notes = notesInput.trim(),
                                            updatedAtMs = System.currentTimeMillis()
                                        )
                                        ProjectProfileAndBranchStore.saveMetadata(context, project.id, record)
                                        statusText = "Saved project metadata"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("meta_save_btn")
                                ) {
                                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val record = ProjectMetadataRecord(
                                            author = authorInput.trim(),
                                            client = clientInput.trim(),
                                            copyrightNotice = copyrightInput.trim(),
                                            tags = ProjectProfileAndBranchEngine.parseTags(tagsInput),
                                            notes = notesInput.trim()
                                        )
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("VEXORA Metadata", record.formatSummary(project.title)))
                                        statusText = "Copied metadata summary"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("meta_copy_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", fontSize = 11.sp)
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
                        modifier = Modifier.testTag("branches_profiles_status_text")
                    )
                }
            }
        }
    }
}
