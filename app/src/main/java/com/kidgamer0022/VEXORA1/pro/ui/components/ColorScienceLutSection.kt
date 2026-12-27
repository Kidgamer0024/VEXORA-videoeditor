package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.VEXORA1.pro.engine.ColorScienceEngine
import com.kidgamer0022.VEXORA1.pro.engine.InputColorSpace
import com.kidgamer0022.VEXORA1.pro.model.ColorGradingSettings
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Compact Color Science, Log Interpretation, Shot Match Delta & 3D LUT (.cube) Export/Validator
 * embedded inside the LUTs tab of ColorGradingMainPanel.
 */
@Composable
fun ColorScienceLutSection(
    settings: ColorGradingSettings,
    onUpdateSettings: (ColorGradingSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = studioPalette()
    var selectedSpace by remember { mutableStateOf(InputColorSpace.REC_709) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val drStops = remember(settings) { ColorScienceEngine.estimateDynamicRangeStops(settings) }
    val neutralDelta = remember(settings) {
        ColorScienceEngine.computeMatchDelta(ColorGradingSettings(), settings)
    }

    val exportCubeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                val cubeText = withContext(Dispatchers.Default) {
                    ColorScienceEngine.generateCubeLut(
                        title = "VEXORA_${settings.lutPreset.name}",
                        settings = settings,
                        gridSize = 17
                    )
                }
                val report = ColorScienceEngine.validateCubeLut(cubeText)
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            out.write(cubeText.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                statusMessage = if (saved && report.isValid) {
                    "Exported & verified 17³ .cube (${report.actualEntries} entries)"
                } else if (!saved) {
                    "Could not write .cube file"
                } else {
                    "Validation issue: ${report.issues.firstOrNull().orEmpty()}"
                }
            }
        }
    }

    Surface(
        color = palette.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("color_science_lut_section")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Color Science & Log Input",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = String.format(Locale.US, "DR ~%.1f stops", drStops),
                    color = palette.accentPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(InputColorSpace.entries, key = { it.name }) { space ->
                    val isSelected = selectedSpace == space
                    Surface(
                        color = if (isSelected) palette.accentContainer else palette.cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedSpace = space
                                onUpdateSettings(ColorScienceEngine.applyLogNormalization(settings, space))
                                statusMessage = "Normalized for ${space.label}"
                            }
                            .testTag("color_space_${space.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = space.shortLabel,
                                color = if (isSelected) palette.onAccentContainer else palette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = "Delta vs Neutral: ${neutralDelta.summary}",
                color = palette.textSecondary,
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val sampleCube = ColorScienceEngine.generateCubeLut("VEXORA_Check", settings, gridSize = 9)
                        val report = ColorScienceEngine.validateCubeLut(sampleCube)
                        statusMessage = if (report.isValid) {
                            "Verified 9³ LUT (${report.actualEntries}/${report.expectedEntries})"
                        } else {
                            report.issues.firstOrNull() ?: "Invalid LUT"
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("validate_cube_lut_button")
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Verify LUT", fontSize = 10.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        exportCubeLauncher.launch("VEXORA_${settings.lutPreset.name.lowercase()}.cube")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_cube_lut_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export .cube", fontSize = 10.sp, maxLines = 1)
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage.orEmpty(),
                    color = palette.accentTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
