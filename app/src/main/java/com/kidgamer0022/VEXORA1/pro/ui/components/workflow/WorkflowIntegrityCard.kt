package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.VEXORA1.pro.engine.ClipSortMode
import com.kidgamer0022.VEXORA1.pro.engine.DiagnosticBundleEngine
import com.kidgamer0022.VEXORA1.pro.engine.IntegritySeverity
import com.kidgamer0022.VEXORA1.pro.engine.MemoryPressure
import com.kidgamer0022.VEXORA1.pro.engine.ProjectIntegrityEngine
import com.kidgamer0022.VEXORA1.pro.model.Project
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioUiConfig
import java.nio.charset.StandardCharsets

/**
 * Modular workflow card surfacing real-time memory/cache budget estimation,
 * project integrity & overlap auditing, smart clip sort summary,
 * CRC32-verified portable backup export/verification, and one-click environment diagnostics.
 */
@Composable
fun WorkflowIntegrityCard(
    project: Project,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val uiConfig = studioUiConfig()

    val availableRamMb = remember(context) { readDeviceRamMb(context) }

    val memEstimate = remember(project, availableRamMb) {
        ProjectIntegrityEngine.estimateMemoryAndCache(project, availableRamMb)
    }
    val integrityIssues = remember(project) {
        ProjectIntegrityEngine.auditProjectIntegrity(project)
    }
    val overlaps = remember(project) {
        ProjectIntegrityEngine.detectTimelineOverlaps(project)
    }
    val topClips = remember(project) {
        ProjectIntegrityEngine.smartSortClips(
            project.tracks.flatMap { it.clips },
            ClipSortMode.EFFECT_COUNT_DESC
        ).take(2)
    }

    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupOk by remember { mutableStateOf(true) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = ProjectIntegrityEngine.exportVerifiedBackupJson(project)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Could not open destination file")
            val check = ProjectIntegrityEngine.validateAndParseBackupJson(json)
            backupOk = check.isValid
            backupStatus = if (check.isValid) {
                "Backup saved • CRC32 ${check.actualCrc32Hex}"
            } else {
                "Saved with warnings: ${check.issues.firstOrNull().orEmpty()}"
            }
        }.onFailure { err ->
            backupOk = false
            backupStatus = "Export failed: ${err.message ?: "I/O error"}"
        }
    }

    val verifyBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(StandardCharsets.UTF_8).readText()
            } ?: error("Could not read backup file")
            val report = ProjectIntegrityEngine.validateAndParseBackupJson(raw)
            backupOk = report.isValid
            backupStatus = if (report.isValid) {
                "Verified: ${report.projectTitle ?: "Untitled"} (${report.clipCount} clips • ${report.actualCrc32Hex})"
            } else {
                "Invalid backup: ${report.issues.firstOrNull() ?: "unknown error"}"
            }
        }.onFailure { err ->
            backupOk = false
            backupStatus = "Verify failed: ${err.message ?: "read error"}"
        }
    }

    val exportDiagnosticsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val bundle = DiagnosticBundleEngine.buildBundle(
                project = project,
                environment = buildDiagnosticEnvironment(context, availableRamMb)
            )
            val json = bundle.toVerifiedJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Could not open destination file")
            backupOk = DiagnosticBundleEngine.verifyBundleJson(json)
            backupStatus = if (backupOk) {
                "Diagnostics bundle exported (CRC32 verified)"
            } else {
                "Diagnostics export verification failed"
            }
        }.onFailure { err ->
            backupOk = false
            backupStatus = "Diagnostics export failed: ${err.message ?: "I/O error"}"
        }
    }

    val pressureColor = when (memEstimate.pressure) {
        MemoryPressure.LOW -> palette.success
        MemoryPressure.MODERATE -> palette.accentPrimary
        MemoryPressure.HIGH -> palette.accentTertiary
        MemoryPressure.CRITICAL -> palette.danger
    }
    val errorCount = integrityIssues.count { it.severity == IntegritySeverity.ERROR }
    val badgeText = when {
        errorCount > 0 -> "$errorCount err"
        integrityIssues.isNotEmpty() -> "${integrityIssues.size} warn"
        else -> "Clean"
    }
    val badgeColor = when {
        errorCount > 0 -> palette.danger
        integrityIssues.isNotEmpty() -> palette.accentTertiary
        else -> palette.success
    }

    Surface(
        color = palette.cardBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(uiConfig.uiStyle.borderWidthDp.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("workflow_card_integrity")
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
                        imageVector = Icons.Default.Memory,
                        contentDescription = "Integrity and memory diagnostics",
                        tint = pressureColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Integrity, Diagnostics & Backup",
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Est. RAM ${memEstimate.totalEstimatedMb} MB (${memEstimate.pressure.label}) • " +
                    "Frames ${memEstimate.decodedFrameBufferMb} • FX ${memEstimate.effectTextureCacheMb} • " +
                    "Audio ${memEstimate.audioMixBufferMb} MB • Cap ${memEstimate.recommendedCacheCapMb} MB",
                color = palette.textSecondary,
                fontSize = 9.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = memEstimate.advisory,
                color = pressureColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (overlaps.isNotEmpty() || integrityIssues.isNotEmpty()) {
                val topIssue = integrityIssues.first()
                Text(
                    text = "${overlaps.size} overlap(s) • ${topIssue.message}",
                    color = if (errorCount > 0) palette.danger else palette.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val heaviestNote = topClips.firstOrNull()?.let { clip ->
                    val fxCount = clip.effects.count { it.isEnabled }
                    if (fxCount > 0) " • Heaviest: ${clip.title} ($fxCount FX)" else ""
                }.orEmpty()
                Text(
                    text = "0 timeline overlaps • Integrity checks passed$heaviestNote",
                    color = palette.success,
                    fontSize = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (backupStatus != null) {
                Text(
                    text = backupStatus.orEmpty(),
                    color = if (backupOk) palette.success else palette.danger,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("workflow_backup_status_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        val safeName = project.title.ifBlank { "vexora_project" }
                            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
                            .trim('_')
                            .ifBlank { "vexora_project" }
                        exportBackupLauncher.launch("${safeName}_backup.json")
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
                        .testTag("workflow_export_backup_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Backup", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { verifyBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_verify_backup_btn")
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Verify", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showDiagnosticsDialog = true },
                    shape = uiConfig.buttonShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_diagnostics_btn")
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Report", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }

    if (showDiagnosticsDialog) {
        val bundle = remember(project, availableRamMb) {
            DiagnosticBundleEngine.buildBundle(
                project = project,
                environment = buildDiagnosticEnvironment(context, availableRamMb)
            )
        }
        val readableReport = remember(bundle) { bundle.formatReadableReport() }

        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Environment Diagnostics", fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceVariant,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = readableReport,
                            color = palette.textPrimary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VEXORA Diagnostics", readableReport))
                                backupOk = true
                                backupStatus = "Diagnostics report copied to clipboard"
                                showDiagnosticsDialog = false
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("diagnostics_copy_report_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "VEXORA Diagnostics (${project.title})")
                                    putExtra(Intent.EXTRA_TEXT, readableReport)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Share Diagnostics Report"))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("diagnostics_share_report_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val safeName = project.title.ifBlank { "vexora" }
                            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
                            .trim('_')
                            .ifBlank { "vexora" }
                        exportDiagnosticsLauncher.launch("${safeName}_diagnostics.json")
                        showDiagnosticsDialog = false
                    },
                    modifier = Modifier.testTag("diagnostics_export_json_btn")
                ) {
                    Text("Export JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
