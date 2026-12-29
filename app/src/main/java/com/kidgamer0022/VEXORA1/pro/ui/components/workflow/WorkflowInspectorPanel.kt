package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.kidgamer0022.VEXORA1.pro.data.local.ProjectJsonCodec
import com.kidgamer0022.VEXORA1.pro.engine.CommandPaletteEngine
import com.kidgamer0022.VEXORA1.pro.engine.DiagnosticBundleEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetCategory
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetScanner
import com.kidgamer0022.VEXORA1.pro.engine.ProjectGraphEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchStore
import com.kidgamer0022.VEXORA1.pro.engine.ProjectTemplatesCatalog
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.model.ProjectDiagnostics
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.components.ActiveFocusedTool
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full laid-out Workflow dashboard living inside the Inspector's dedicated Workflow tab.
 * Presents live metrics, inline quick actions, and dialog expansion triggers for all 6 systems.
 */
@Composable
fun WorkflowInspectorPanel(
    viewModel: EditorViewModel,
    project: Project,
    allProjects: List<Project>,
    onOpenFocusedTool: (ActiveFocusedTool) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    val versions by viewModel.projectVersions.collectAsStateWithLifecycle()
    val queueJobs by viewModel.batchExportQueue.collectAsStateWithLifecycle()
    val isQueueRunning by viewModel.isBatchExporting.collectAsStateWithLifecycle()
    val relinkReport by viewModel.lastRelinkReport.collectAsStateWithLifecycle()

    LaunchedEffect(project.id) {
        viewModel.refreshProjectVersions(context)
    }

    val scannedAssets = remember(project) { ProjectAssetScanner.scanProject(context, project) }
    val missingCount = remember(scannedAssets) { scannedAssets.count { it.isMissing } }
    val videoCount = remember(scannedAssets) { scannedAssets.count { it.category == ProjectAssetCategory.VIDEO } }
    val imageCount = remember(scannedAssets) { scannedAssets.count { it.category == ProjectAssetCategory.IMAGE } }
    val audioCount = remember(scannedAssets) { scannedAssets.count { it.category == ProjectAssetCategory.AUDIO } }
    val model3dCount = remember(scannedAssets) { scannedAssets.count { it.category == ProjectAssetCategory.MODEL_3D } }

    val queuedCount = remember(queueJobs) { queueJobs.count { it.status == "Queued" } }
    val activeJob = remember(queueJobs) { queueJobs.firstOrNull { it.status == "Rendering" } }
    val completedCount = remember(queueJobs) { queueJobs.count { it.status == "Completed" } }
    val failedCount = remember(queueJobs) { queueJobs.count { it.status == "Failed" } }
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val selectedClip = remember(project, selectedClipId) {
        selectedClipId?.let { id -> project.tracks.flatMap { it.clips }.firstOrNull { it.id == id } }
    }
    val duplicateGroups = remember(project) { ProjectDiagnostics.findDuplicateClips(project) }
    val duplicateCount = remember(duplicateGroups) { duplicateGroups.sumOf { (it.clipIds.size - 1).coerceAtLeast(0) } }
    val projectWarnings = remember(project) { ProjectDiagnostics.validateProjectWarnings(project) }
    val dependencySummary = remember(project) { ProjectGraphEngine.buildDependencyGraph(project) }
    val latestSnapshotDiff = remember(project, versions.firstOrNull()?.id) {
        val snap = versions.firstOrNull() ?: return@remember null
        runCatching {
            val file = File(snap.filePath)
            if (!file.exists()) return@runCatching null
            val decoded = ProjectJsonCodec.decode(file.readText()) ?: return@runCatching null
            ProjectGraphEngine.diffProjects(decoded, project)
        }.getOrNull()
    }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var batchPrefixInput by remember { mutableStateOf("Scene") }
    var tagInput by remember(selectedClip?.id, selectedClip?.tags) {
        mutableStateOf(selectedClip?.tags?.joinToString(", ").orEmpty())
    }
    var folderInput by remember(selectedClip?.id, selectedClip?.folderName) {
        mutableStateOf(selectedClip?.folderName.orEmpty())
    }
    var notesInput by remember(selectedClip?.id, selectedClip?.notes) {
        mutableStateOf(selectedClip?.notes.orEmpty())
    }

    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("workflow_inspector_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Project Workflow",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = project.title.ifBlank { "Untitled Project" },
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            WorkflowBadge(
                text = if (missingCount > 0) "$missingCount Missing" else "Healthy",
                accent = if (missingCount > 0) palette.danger else palette.success
            )
        }

        // 1. Version History
        WorkflowSectionCard(
            title = "Version History",
            icon = Icons.Default.History,
            accent = palette.accentPrimary,
            badgeText = "${versions.size} saved",
            testTag = "workflow_card_versions"
        ) {
            val latest = versions.firstOrNull()
            Text(
                text = if (latest != null) {
                    "Latest: ${latest.label} • ${timeFmt.format(Date(latest.timestampMs))}"
                } else {
                    "No checkpoints yet. Save one before major edits."
                },
                color = palette.textSecondary,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (latestSnapshotDiff != null) {
                Text(
                    text = "Diff vs latest: ${latestSnapshotDiff.summary}",
                    color = palette.accentPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { viewModel.saveProjectVersionSnapshot(context, "Quick Checkpoint") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_quick_checkpoint_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Checkpoint", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onOpenFocusedTool(ActiveFocusedTool.VERSION_HISTORY) },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_open_history_btn")
                ) {
                    Text("History", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        // 2. Project Templates
        WorkflowSectionCard(
            title = "Project Templates",
            icon = Icons.Default.DashboardCustomize,
            accent = palette.accentSecondary,
            badgeText = "${ProjectTemplatesCatalog.templates.size} presets",
            testTag = "workflow_card_templates"
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ProjectTemplatesCatalog.templates, key = { it.id }) { tpl ->
                    val tplAccent = Color(tpl.accentColorHex)
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, tplAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(122.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.createFromTemplateSpec(tpl) }
                            .testTag("workflow_tpl_${tpl.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(tplAccent)
                                )
                                Text(
                                    text = tpl.category,
                                    color = tplAccent,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = tpl.title,
                                color = palette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tpl.aspectRatio.ratioText} • ${tpl.frameRate.fps}fps",
                                color = palette.textMuted,
                                fontSize = 8.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { onOpenFocusedTool(ActiveFocusedTool.PROJECT_TEMPLATES) },
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("workflow_open_templates_btn")
            ) {
                Text("Browse All Templates", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // 3. Batch Export
        WorkflowSectionCard(
            title = "Batch Export",
            icon = Icons.Default.VideoLibrary,
            accent = palette.accentTertiary,
            badgeText = "${allProjects.size.coerceAtLeast(1)} projects",
            testTag = "workflow_card_batch"
        ) {
            Text(
                text = "Queue multiple projects or export versions in one pass.",
                color = palette.textSecondary,
                fontSize = 10.sp
            )
            OutlinedButton(
                onClick = { onOpenFocusedTool(ActiveFocusedTool.BATCH_EXPORT) },
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("workflow_open_batch_btn")
            ) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Select & Queue Projects", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 4. Render Queue
        WorkflowSectionCard(
            title = "Render Queue",
            icon = Icons.Default.Queue,
            accent = palette.accentPrimary,
            badgeText = if (isQueueRunning) "Rendering" else "${queueJobs.size} jobs",
            testTag = "workflow_card_queue"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WorkflowMiniStat("Queued", "$queuedCount", palette.accentPrimary, Modifier.weight(1f))
                WorkflowMiniStat("Done", "$completedCount", palette.success, Modifier.weight(1f))
                WorkflowMiniStat("Failed", "$failedCount", if (failedCount > 0) palette.danger else palette.textMuted, Modifier.weight(1f))
            }
            if (activeJob != null) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Rendering: ${activeJob.projectTitle} (${(activeJob.progress * 100).toInt()}%)",
                        color = palette.textPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { activeJob.progress.coerceIn(0f, 1f) },
                        color = palette.accentPrimary,
                        trackColor = palette.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isQueueRunning) {
                    Button(
                        onClick = { viewModel.pauseBatchExportQueue() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentTertiary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_pause_queue_btn")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pause", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { viewModel.runBatchExportQueue(context) },
                        enabled = queuedCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_start_queue_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start Queue", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onOpenFocusedTool(ActiveFocusedTool.RENDER_QUEUE) },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_open_queue_btn")
                ) {
                    Text("Open Queue", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        // 5. Project Asset Manager
        WorkflowSectionCard(
            title = "Asset Manager",
            icon = Icons.Default.FolderOpen,
            accent = palette.accentSecondary,
            badgeText = "${scannedAssets.size} files",
            testTag = "workflow_card_assets"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WorkflowMiniStat("Vid", "$videoCount", palette.accentPrimary, Modifier.weight(1f))
                WorkflowMiniStat("Img", "$imageCount", palette.accentSecondary, Modifier.weight(1f))
                WorkflowMiniStat("Aud", "$audioCount", palette.accentTertiary, Modifier.weight(1f))
                WorkflowMiniStat("3D", "$model3dCount", Color(0xFF40C4FFL), Modifier.weight(1f))
            }
            Text(
                text = buildString {
                    append("Deps: ${dependencySummary.sharedAssetCount} shared • ${dependencySummary.emptyTrackCount} empty track(s)")
                    if (dependencySummary.hotspotClipTitle != null && dependencySummary.hotspotEffectCount > 0) {
                        append(" • Hotspot: ${dependencySummary.hotspotClipTitle} (${dependencySummary.hotspotEffectCount} FX)")
                    }
                },
                color = palette.textSecondary,
                fontSize = 9.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            OutlinedButton(
                onClick = { onOpenFocusedTool(ActiveFocusedTool.ASSET_MANAGER) },
                shape = uiConfig.buttonShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("workflow_open_assets_btn")
            ) {
                Text("Manage Project Assets", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // 6. Missing Asset Relinking
        val relinkAccent = if (missingCount > 0) palette.danger else palette.success
        WorkflowSectionCard(
            title = "Missing Asset Relink",
            icon = if (missingCount > 0) Icons.Default.BrokenImage else Icons.Default.CheckCircle,
            accent = relinkAccent,
            badgeText = if (missingCount > 0) "$missingCount broken" else "All linked",
            testTag = "workflow_card_relink"
        ) {
            Text(
                text = relinkReport ?: if (missingCount > 0) {
                    "$missingCount media reference(s) could not be resolved on disk."
                } else {
                    "Every referenced media file in this project is connected."
                },
                color = palette.textSecondary,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { viewModel.autoRelinkMissingAssets(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (missingCount > 0) palette.danger else palette.accentPrimary,
                        contentColor = Color.White
                    ),
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_auto_relink_btn")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Auto-Relink", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onOpenFocusedTool(ActiveFocusedTool.RELINK_MISSING) },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_pick_relink_btn")
                ) {
                    Text("Pick File", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        // 7. Clip Organization, Batch Actions & Diagnostics
        WorkflowSectionCard(
            title = "Organization & Checks",
            icon = Icons.Default.ContentCopy,
            accent = if (projectWarnings.isNotEmpty() || duplicateCount > 0) palette.accentTertiary else palette.accentPrimary,
            badgeText = if (duplicateCount > 0) "$duplicateCount dupes" else "${projectWarnings.size} checks",
            testTag = "workflow_card_organization"
        ) {
            if (selectedClip != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.toggleClipEnabled(selectedClip.id) },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("workflow_clip_toggle_enabled")
                    ) {
                        Icon(
                            imageVector = if (selectedClip.isEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle clip enabled",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedClip.isEnabled) "Enabled" else "Bypassed", fontSize = 10.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.toggleClipPinned(selectedClip.id) },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("workflow_clip_toggle_pin")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pin clip",
                            tint = if (selectedClip.isPinned) palette.accentPrimary else palette.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (selectedClip.isPinned) "Pinned" else "Pin", fontSize = 10.sp, maxLines = 1)
                    }
                }
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Tags (comma separated)", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("workflow_clip_tags_input")
                )
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    label = { Text("Folder / Bin", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("workflow_clip_folder_input")
                )
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("Clip Notes", fontSize = 10.sp) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("workflow_clip_notes_input")
                )
                Button(
                    onClick = {
                        viewModel.updateClipTags(selectedClip.id, tagInput.split(","))
                        viewModel.setClipFolder(selectedClip.id, folderInput)
                        viewModel.updateClipNotes(selectedClip.id, notesInput)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.onAccentPrimary
                    ),
                    shape = uiConfig.buttonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("workflow_save_clip_meta_btn")
                ) {
                    Text("Save Clip Metadata", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = "Select a timeline clip to edit its tags, folder, notes, pin, or bypass state.",
                    color = palette.textMuted,
                    fontSize = 10.sp
                )
            }
            if (duplicateGroups.isNotEmpty()) {
                Text(
                    text = "Duplicates: ${duplicateGroups.joinToString(", ") { "${it.displayLabel} (${it.clipIds.size}x)" }}",
                    color = palette.accentTertiary,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { showBatchRenameDialog = true },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("workflow_batch_rename_btn")
                ) {
                    Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Batch Rename", fontSize = 10.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { viewModel.batchResetClipTransforms() },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("workflow_batch_reset_btn")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset All Xform", fontSize = 10.sp, maxLines = 1)
                }
            }
        }

        // 7. Workflow Macros & Automation (v1.8)
        var showMacrosDialog by remember { mutableStateOf(false) }
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workflow_card_macros")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = "Workflow macros",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Column {
                        Text(
                            text = "Workflow Macros",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Conditional steps, dry-run & history",
                            color = palette.textMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showMacrosDialog = true },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_open_macros_btn")
                ) {
                    Text("Open", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (showMacrosDialog) {
            WorkflowMacroDialog(
                project = project,
                viewModel = viewModel,
                onDismiss = { showMacrosDialog = false }
            )
        }

        // 8. Bulk Layer Controls & Chapters / Review Notes
        var showLayerMatrixDialog by remember { mutableStateOf(false) }
        var showReviewMarkersDialog by remember { mutableStateOf(false) }
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workflow_card_controls_markers")
        ) {
            Column(
                modifier = Modifier.padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "Layer Controls & Markers",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Bulk Lock/Unlock, Hide/Show, Enable/Disable, Chapters & Notes",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showLayerMatrixDialog = true },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_open_layer_matrix_btn")
                    ) {
                        Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Layers & FX", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showReviewMarkersDialog = true },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_open_markers_btn")
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chapters & Notes", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
        if (showLayerMatrixDialog) {
            LayerMatrixDialog(
                project = project,
                viewModel = viewModel,
                onDismiss = { showLayerMatrixDialog = false }
            )
        }
        if (showReviewMarkersDialog) {
            ReviewMarkersDialog(
                project = project,
                viewModel = viewModel,
                onDismiss = { showReviewMarkersDialog = false }
            )
        }

        // 9. Branches, Profiles, Metadata & Recovery Checkpoints
        var showBranchesDialog by remember { mutableStateOf(false) }
        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workflow_card_branches_profiles")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountTree,
                        contentDescription = "Branches, profiles, and metadata",
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Column {
                        Text(
                            text = "Branches, Profiles & Meta",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Diff/merge, spec profiles & recovery",
                            color = palette.textMuted,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showBranchesDialog = true },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_open_branches_btn")
                ) {
                    Text("Open", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (showBranchesDialog) {
            BranchesProfilesMetadataDialog(
                project = project,
                viewModel = viewModel,
                onDismiss = { showBranchesDialog = false }
            )
        }

        // 10. Storyboard & Smart Bins + Delivery QA & Subtitles + Capabilities Explorer
        var showStoryboardDialog by remember { mutableStateOf(false) }
        var showDeliverySubtitlesDialog by remember { mutableStateOf(false) }
        var deliveryInitialTab by remember { mutableStateOf(0) }
        var showFeatureExplorerDialog by remember { mutableStateOf(false) }

        Surface(
            color = palette.cardBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workflow_card_storyboard_delivery")
        ) {
            Column(
                modifier = Modifier.padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "Storyboard, Subtitles & QA",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Smart Bins filter, Ripple Gaps, SRT/VTT captions, Pre-Export QA & Package",
                    color = palette.textMuted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showStoryboardDialog = true },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_open_storyboard_btn")
                    ) {
                        Icon(Icons.Default.ViewCarousel, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Storyboard", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            deliveryInitialTab = 0
                            showDeliverySubtitlesDialog = true
                        },
                        shape = uiConfig.buttonShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("workflow_open_delivery_qa_btn")
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("QA & SRT", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { showFeatureExplorerDialog = true },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_open_feature_explorer_btn")
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("All Capabilities Directory", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
        if (showStoryboardDialog) {
            StoryboardAndSmartBinsDialog(
                project = project,
                viewModel = viewModel,
                onDismiss = { showStoryboardDialog = false }
            )
        }
        if (showDeliverySubtitlesDialog) {
            DeliveryQaAndSubtitlesDialog(
                project = project,
                viewModel = viewModel,
                initialTab = deliveryInitialTab,
                onDismiss = { showDeliverySubtitlesDialog = false }
            )
        }
        if (showFeatureExplorerDialog) {
            val ramMb = remember(context) { readDeviceRamMb(context) }
            val explorerHandlers = buildMap<String, () -> Unit> {
                put(CommandPaletteEngine.ACTION_OPEN_STORYBOARD_BINS) { showStoryboardDialog = true }
                put(CommandPaletteEngine.ACTION_OPEN_DELIVERY_SUBTITLES) {
                    deliveryInitialTab = 0
                    showDeliverySubtitlesDialog = true
                }
                put(CommandPaletteEngine.ACTION_OPEN_LAYER_MATRIX) { showLayerMatrixDialog = true }
                put(CommandPaletteEngine.ACTION_OPEN_MARKERS) { showReviewMarkersDialog = true }
                put(CommandPaletteEngine.ACTION_OPEN_BRANCHES_PROFILES) { showBranchesDialog = true }
                put(CommandPaletteEngine.ACTION_OPEN_MACROS) { showMacrosDialog = true }
                put(CommandPaletteEngine.ACTION_FIT_VIDEO_END) { viewModel.fitProjectDurationToFarthestClip() }
                put(CommandPaletteEngine.ACTION_CLOSE_TIMELINE_GAPS) { viewModel.closeTrackGaps(null, 0L) }
                put(CommandPaletteEngine.ACTION_RESET_ALL_TRANSFORMS) { viewModel.batchResetClipTransforms() }
                put(CommandPaletteEngine.ACTION_TOGGLE_PROXIES) { viewModel.toggleUseProxies() }
                put(CommandPaletteEngine.ACTION_SAVE_CHECKPOINT) {
                    val cp = ProjectProfileAndBranchEngine.buildRecoveryCheckpoint(
                        project = project,
                        reason = "Capabilities Explorer checkpoint"
                    )
                    ProjectProfileAndBranchStore.saveCheckpoint(context, cp)
                }
                put(CommandPaletteEngine.ACTION_COPY_DIAGNOSTICS) {
                    val report = DiagnosticBundleEngine.buildBundle(
                        project = project,
                        environment = buildDiagnosticEnvironment(context, ramMb)
                    ).formatReadableReport()
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("VEXORA Diagnostics", report))
                }
            }
            FeatureCatalogExplorerDialog(
                actionHandlers = explorerHandlers,
                onDismiss = { showFeatureExplorerDialog = false }
            )
        }

        // 11. Integrity, Diagnostics, Cache Budget & Verified Backup
        WorkflowIntegrityCard(project = project)
    }

    if (showBatchRenameDialog) {
        AlertDialog(
            onDismissRequest = { showBatchRenameDialog = false },
            title = { Text("Batch Rename Timeline Clips") },
            text = {
                OutlinedTextField(
                    value = batchPrefixInput,
                    onValueChange = { batchPrefixInput = it },
                    label = { Text("Title Prefix (e.g. Scene, Take)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("workflow_batch_rename_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.batchRenameClips(batchPrefixInput)
                        showBatchRenameDialog = false
                    },
                    modifier = Modifier.testTag("workflow_batch_rename_confirm")
                ) {
                    Text("Rename All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WorkflowSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    badgeText: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    val palette = studioPalette()
    val uiConfig = studioUiConfig()
    Surface(
        color = palette.cardBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = title,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                WorkflowBadge(text = badgeText, accent = accent)
            }
            content()
        }
    }
}

@Composable
private fun WorkflowBadge(
    text: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun WorkflowMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                color = palette.textMuted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
