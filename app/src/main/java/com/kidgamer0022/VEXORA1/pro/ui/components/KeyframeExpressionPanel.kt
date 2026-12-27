package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionContext
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionCurveEngine
import com.kidgamer0022.VEXORA1.pro.engine.ExpressionResult
import com.kidgamer0022.VEXORA1.pro.model.EasingType
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import java.util.Locale

/**
 * Collapsible Expression Scripting & Procedural Curve Math helper embedded inside KeyframeGraphEditor.
 * Supports live deterministic evaluation, syntax validation, preview graphing, and curve-math presets.
 */
@Composable
fun KeyframeExpressionPanel(
    clipDurationMs: Long,
    relTimeMs: Long,
    baseValue: Float,
    onApplyEasingPreset: (EasingType) -> Unit,
    onApplyEvaluatedValue: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = studioPalette()
    var expanded by remember { mutableStateOf(false) }
    var exprText by remember { mutableStateOf(ExpressionCurveEngine.presets.first().expression) }
    val durSec = (clipDurationMs.coerceAtLeast(100L) / 1000.0)
    val tSec = (relTimeMs.coerceIn(0L, clipDurationMs.coerceAtLeast(1L)) / 1000.0)
    val uNorm = (relTimeMs.toDouble() / clipDurationMs.coerceAtLeast(1L).toDouble()).coerceIn(0.0, 1.0)

    val evalResult = remember(exprText, tSec, uNorm, durSec, baseValue) {
        ExpressionCurveEngine.evaluate(
            expression = exprText,
            context = ExpressionContext(
                tSeconds = tSec,
                u = uNorm,
                durationSeconds = durSec,
                fps = 30.0,
                baseValue = baseValue.toDouble()
            )
        )
    }

    val curveSamples = remember(exprText, durSec, baseValue) {
        ExpressionCurveEngine.sampleNormalizedCurve(
            expression = exprText,
            durationSeconds = durSec,
            fps = 30.0,
            baseValue = baseValue.toDouble(),
            samples = 48
        )
    }

    Surface(
        color = palette.panelBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("keyframe_expression_panel")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("keyframe_expression_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Functions,
                        contentDescription = "Expression and Curve Math",
                        tint = palette.accentSecondary,
                        modifier = Modifier.height(16.dp)
                    )
                    Text(
                        text = "Expression & Curve Math",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse expression editor" else "Expand expression editor",
                    tint = palette.textSecondary
                )
            }

            // Always-accessible procedural curve math presets
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ExpressionCurveEngine.curveMathPresets, key = { it.id }) { preset ->
                    Surface(
                        color = palette.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onApplyEasingPreset(preset.easing) }
                            .testTag("curve_math_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = preset.label,
                                color = palette.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = preset.formulaHint,
                                color = palette.textMuted,
                                fontSize = 8.sp
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExpressionCurveEngine.presets, key = { it.id }) { preset ->
                            val selected = exprText.trim() == preset.expression
                            Surface(
                                color = if (selected) palette.accentContainer else palette.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { exprText = preset.expression }
                                    .testTag("expr_preset_${preset.id}")
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) palette.onAccentContainer else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exprText,
                        onValueChange = { exprText = it },
                        label = { Text("Formula (vars: t, u, duration, fps, val, pi)", fontSize = 10.sp) },
                        singleLine = true,
                        isError = evalResult is ExpressionResult.Err,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expr_input_field")
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceVariant)
                    ) {
                        val minV = (curveSamples.minOrNull() ?: 0.0).coerceAtMost(0.0)
                        val maxV = (curveSamples.maxOrNull() ?: 1.0).coerceAtLeast(minV + 0.1)
                        val span = (maxV - minV).coerceAtLeast(1e-4)
                        val padY = 6.dp.toPx()
                        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                        val zeroY = size.height - padY - (((0.0 - minV) / span) * usableH).toFloat()
                        drawLine(palette.border, Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1f)

                        val path = Path()
                        curveSamples.forEachIndexed { idx, v ->
                            val x = (idx.toFloat() / (curveSamples.size - 1).coerceAtLeast(1)) * size.width
                            val y = size.height - padY - (((v - minV) / span) * usableH).toFloat()
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = palette.accentPrimary, style = Stroke(width = 2.dp.toPx()))
                        val px = (uNorm * size.width).toFloat()
                        drawLine(palette.accentTertiary, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.5.dp.toPx())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (evalResult) {
                            is ExpressionResult.Ok -> Text(
                                text = String.format(Locale.US, "t=%.2fs → %.3f", tSec, evalResult.value),
                                color = palette.success,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            is ExpressionResult.Err -> Text(
                                text = "Error: ${evalResult.message}",
                                color = palette.danger,
                                fontSize = 10.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                if (evalResult is ExpressionResult.Ok) {
                                    onApplyEvaluatedValue(evalResult.value.toFloat())
                                }
                            },
                            enabled = evalResult is ExpressionResult.Ok,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accentPrimary,
                                contentColor = palette.onAccentPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("expr_apply_value_button")
                        ) {
                            Text("Apply at Playhead", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
