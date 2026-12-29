package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.kidgamer0022.VEXORA1.pro.engine.DeliveryQaAndSubtitleEngine
import com.kidgamer0022.VEXORA1.pro.engine.ProjectAssetScanner
import com.kidgamer0022.VEXORA1.pro.engine.ProjectProfileAndBranchStore
import com.kidgamer0022.VEXORA1.pro.engine.QaCheckStatus
import com.kidgamer0022.VEXORA1.pro.engine.ReviewMarkersStore
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.EditorViewModel
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.nio.charset.StandardCharsets

/**
 * Interactive Pre-Export Delivery QA Checklist, Portable Interchange Packaging,
 * and Subtitles / Captions (.SRT & .VTT) Studio Dialog.
 */
@Composable
fun DeliveryQaAndSubtitlesDialog(
    project: Project,
    viewModel: EditorViewModel?,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var srtInput by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val scannedAssets = remember(project) { ProjectAssetScanner.scanProject(context, project) }
    val subtitleCues = remember(project) { DeliveryQaAndSubtitleEngine.extractSubtitleCues(project) }
    val qaReport = remember(project, scannedAssets, subtitleCues) {
        DeliveryQaAndSubtitleEngine.runDeliveryQa(
            project = project,
            scannedAssets = scannedAssets,
            subtitleCues = subtitleCues
        )
    }

    val packageExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val meta = ProjectProfileAndBranchStore.loadMetadata(context, project.id)
            val markers = ReviewMarkersStore.load(context, project.id)
            val pkgJson = DeliveryQaAndSubtitleEngine.buildPortablePackageJson(
                project = project,
                metadata = meta,
                markers = markers
            )
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pkgJson.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Cannot open output stream")
            val verified = DeliveryQaAndSubtitleEngine.validatePortablePackageJson(pkgJson)
            statusBanner = if (verified.isValid) {
                "Package saved & verified (${verified.actualCrc32Hex})"
            } else {
                "Saved with QA note: ${verified.issues.firstOrNull().orEmpty()}"
            }
        }.onFailure { err ->
            statusBanner = "Package save failed: ${err.message ?: "error"}"
        }
    }

    val srtExporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val srt = DeliveryQaAndSubtitleEngine.exportSrt(subtitleCues)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(srt.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Cannot open file")
            statusBanner = "Saved ${subtitleCues.size} cue(s) to SRT"
        }.onFailure { err ->
            statusBanner = "SRT export failed: ${err.message ?: "error"}"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .clip(uiConfig.cardShape)
                .testTag("delivery_qa_subtitles_dialog"),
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
                            imageVector = if (selectedTab == 0) Icons.Default.Verified else Icons.Default.Subtitles,
                            contentDescription = "Delivery QA and Subtitles",
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Delivery QA & Subtitles",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Readiness ${qaReport.readinessScore}% • ${subtitleCues.size} caption cue(s)",
                                color = palette.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delivery_qa_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close delivery QA dialog",
                            tint = palette.textSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Delivery QA & Package", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentContainer,
                            selectedLabelColor = palette.onAccentContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tab_delivery_qa")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Subtitles (.SRT / .VTT)", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentContainer,
                            selectedLabelColor = palette.onAccentContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tab_subtitles_srt")
                    )
                }

                if (statusBanner != null) {
                    Text(
                        text = statusBanner!!,
                        color = palette.accentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = palette.divider)

                if (selectedTab == 0) {
                    // Tab 0: Delivery QA Checklist + Dependency Summary + Portable Package
                    Surface(
                        color = palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Export Readiness: ${qaReport.readinessScore}/100",
                                    color = if (qaReport.failCount > 0) palette.danger else palette.success,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${qaReport.passCount} Pass • ${qaReport.warnCount} Warn • ${qaReport.failCount} Fail • ${qaReport.dependencySummary.totalUniqueAssets} asset node(s)",
                                    color = palette.textSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                val slug = project.title.ifBlank { "vexora_project" }
                                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                packageExporter.launch("${slug}.vexora.pkg.json")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.buttonShape,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("delivery_export_package_btn")
                        ) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Package Bundle", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        if (viewModel != null) {
                            OutlinedButton(
                                onClick = { viewModel.fitProjectDurationToFarthestClip() },
                                shape = uiConfig.buttonShape,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("delivery_fit_end_btn")
                            ) {
                                Text("Fit End to Clips", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(qaReport.checks, key = { it.id }) { check ->
                            val icon = when (check.status) {
                                QaCheckStatus.PASS -> Icons.Default.CheckCircle
                                QaCheckStatus.WARN -> Icons.Default.WarningAmber
                                QaCheckStatus.FAIL -> Icons.Default.ErrorOutline
                            }
                            val tint = when (check.status) {
                                QaCheckStatus.PASS -> palette.success
                                QaCheckStatus.WARN -> palette.accentTertiary
                                QaCheckStatus.FAIL -> palette.danger
                            }
                            Surface(
                                color = palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qa_check_${check.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = check.status.label,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${check.category}: ${check.title}",
                                            color = palette.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = check.detail,
                                            color = palette.textSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Tab 1: Subtitles (.SRT & .VTT) Manager
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val srt = DeliveryQaAndSubtitleEngine.exportSrt(subtitleCues)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VEXORA SRT", srt))
                                Toast.makeText(context, "Copied SRT (${subtitleCues.size} cues)", Toast.LENGTH_SHORT).show()
                            },
                            enabled = subtitleCues.isNotEmpty(),
                            shape = uiConfig.buttonShape,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("subtitle_copy_srt_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy .SRT", fontSize = 10.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val vtt = DeliveryQaAndSubtitleEngine.exportWebVtt(subtitleCues)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VEXORA WebVTT", vtt))
                                Toast.makeText(context, "Copied WebVTT", Toast.LENGTH_SHORT).show()
                            },
                            enabled = subtitleCues.isNotEmpty(),
                            shape = uiConfig.buttonShape,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("subtitle_copy_vtt_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy .VTT", fontSize = 10.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { srtExporter.launch("subtitles.srt") },
                            enabled = subtitleCues.isNotEmpty(),
                            shape = uiConfig.buttonShape,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("subtitle_save_srt_btn")
                        ) {
                            Text("Save .SRT", fontSize = 10.sp, maxLines = 1)
                        }
                    }

                    if (viewModel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val moved = viewModel.shiftSubtitleClips(-500L)
                                    statusBanner = "Shifted $moved subtitle(s) -0.5s"
                                },
                                enabled = subtitleCues.isNotEmpty(),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("subtitle_shift_back_btn")
                            ) {
                                Icon(Icons.Default.FastRewind, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("-0.5s Shift", fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val moved = viewModel.shiftSubtitleClips(500L)
                                    statusBanner = "Shifted $moved subtitle(s) +0.5s"
                                },
                                enabled = subtitleCues.isNotEmpty(),
                                shape = uiConfig.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("subtitle_shift_fwd_btn")
                            ) {
                                Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+0.5s Shift", fontSize = 10.sp)
                            }
                        }

                        OutlinedTextField(
                            value = srtInput,
                            onValueChange = { srtInput = it },
                            label = { Text("Paste .SRT captions to import", fontSize = 10.sp) },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subtitle_import_input")
                        )

                        Button(
                            onClick = {
                                val imported = viewModel.importSrtSubtitles(srtInput)
                                if (imported > 0) {
                                    srtInput = ""
                                    statusBanner = "Imported $imported cue(s) onto subtitle track"
                                } else {
                                    statusBanner = "Could not parse SRT timestamps (00:00:01,000 --> 00:00:03,000)"
                                }
                            },
                            enabled = srtInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            shape = uiConfig.buttonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("subtitle_import_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Import SRT Cues to Timeline", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(subtitleCues, key = { it.clipId }) { cue ->
                            val hasWarn = cue.hasOverlapWarning || cue.hasSpeedWarning || cue.hasLineLengthWarning
                            Surface(
                                color = palette.cardBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (hasWarn) palette.accentTertiary else palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${cue.index} • ${DeliveryQaAndSubtitleEngine.formatSrtTime(cue.startMs)} → ${DeliveryQaAndSubtitleEngine.formatSrtTime(cue.endMs)}",
                                            color = palette.accentPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = cue.text,
                                            color = palette.textPrimary,
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("${cue.charsPerSecond} CPS • max ${cue.maxLineLength} chars/line")
                                                if (cue.hasOverlapWarning) append(" • OVERLAP")
                                                if (cue.hasSpeedWarning) append(" • FAST/SHORT")
                                                if (cue.hasLineLengthWarning) append(" • LONG LINE")
                                            },
                                            color = if (hasWarn) palette.accentTertiary else palette.textMuted,
                                            fontSize = 9.sp
                                        )
                                    }
                                    if (viewModel != null) {
                                        IconButton(
                                            onClick = {
                                                viewModel.selectClip(cue.clipId)
                                                viewModel.seek(cue.startMs)
                                                onDismiss()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Seek to subtitle cue",
                                                tint = palette.accentPrimary,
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
}
