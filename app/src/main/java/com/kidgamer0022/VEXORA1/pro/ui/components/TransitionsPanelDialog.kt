package com.kidgamer0022.VEXORA1.pro.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kidgamer0022.VEXORA1.pro.model.ClipItem
import com.kidgamer0022.VEXORA1.pro.model.ClipTransition
import com.kidgamer0022.VEXORA1.pro.model.TransitionEasing
import com.kidgamer0022.VEXORA1.pro.model.TransitionType
import com.kidgamer0022.VEXORA1.pro.ui.theme.studioPalette
import java.util.Locale
import kotlin.math.roundToLong
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransitionsPanelDialog(
    clip: ClipItem,
    onApplyTransition: (ClipTransition?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = studioPalette()
    val prefs = remember(context) { context.getSharedPreferences("vexora_prefs", Context.MODE_PRIVATE) }
    var favoriteNames by remember {
        mutableStateOf(prefs.getStringSet("favorite_transitions", emptySet())?.toSet() ?: emptySet())
    }
    var searchQuery by remember { mutableStateOf("") }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var selectedType by remember(clip.id, clip.inTransition) {
        mutableStateOf(clip.inTransition?.type ?: TransitionType.CROSS_FADE)
    }
    var durationMs by remember(clip.id, clip.inTransition) {
        mutableLongStateOf((clip.inTransition?.durationMs ?: 600L).coerceIn(200L, 2000L))
    }
    var selectedEasing by remember(clip.id, clip.inTransition) {
        mutableStateOf(clip.inTransition?.easing ?: TransitionEasing.EASE_IN_OUT)
    }
    val toggleFavorite: (TransitionType) -> Unit = { tr ->
        val updated = if (tr.name in favoriteNames) favoriteNames - tr.name else favoriteNames + tr.name
        favoriteNames = updated
        prefs.edit().putStringSet("favorite_transitions", updated).apply()
    }
    val visibleTypes = remember(searchQuery, showFavoritesOnly, favoriteNames) {
        val q = searchQuery.trim().lowercase()
        TransitionType.entries.filter { tr ->
            val favMatch = !showFavoritesOnly || tr.name in favoriteNames
            val searchMatch = q.isEmpty() ||
                tr.label.lowercase().contains(q) ||
                tr.desc.lowercase().contains(q)
            favMatch && searchMatch
        }
    }

    val durationPresets = remember { listOf(250L to "250ms", 500L to "500ms", 800L to "800ms", 1200L to "1.2s", 2000L to "2.0s") }

    val previewTransition = rememberInfiniteTransition(label = "transition_preview")
    val rawCycle by previewTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (durationMs.toInt() + 900).coerceIn(1100, 3200),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "transition_cycle"
    )
    val activeSpan = (durationMs.toFloat() / (durationMs + 900f)).coerceIn(0.2f, 0.85f)
    val rawT = (rawCycle / activeSpan).coerceIn(0f, 1f)
    val easedT = selectedEasing.apply(rawT).coerceIn(0f, 1.25f)
    val clampedT = easedT.coerceIn(0f, 1f)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .testTag("transitions_panel_dialog"),
            color = palette.darkBg,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .heightIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Animation,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Clip Transition",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Incoming seam for '${clip.title}'",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("transitions_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live animated transition preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceVariant)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .testTag("transition_live_preview")
                ) {
                    // Clip A (outgoing)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                )
                            ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "CLIP A",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }

                    // Clip B (incoming) transformed by selectedType & easedT
                    if (selectedType != TransitionType.NONE) {
                        val incomingAlpha = when (selectedType) {
                            TransitionType.FLASH -> if (clampedT > 0.45f) 1f else clampedT * 2f
                            TransitionType.LIGHT_SWEEP -> clampedT
                            else -> clampedT
                        }
                        val txFraction = when (selectedType) {
                            TransitionType.SLIDE_LEFT, TransitionType.MOTION_SWISH -> 1f - easedT
                            TransitionType.SLIDE_RIGHT -> -(1f - easedT)
                            TransitionType.PAGE_TURN -> (1f - clampedT) * 0.6f
                            else -> 0f
                        }
                        val scaleFactor = when (selectedType) {
                            TransitionType.ZOOM_IN, TransitionType.WARP -> 0.7f + 0.3f * easedT
                            TransitionType.SHAPE_CIRCLE, TransitionType.MASK_REVEAL -> 0.55f + 0.45f * easedT
                            TransitionType.CUBE_3D -> 0.85f + 0.15f * clampedT
                            else -> 1f
                        }
                        val rotY = when (selectedType) {
                            TransitionType.CUBE_3D -> (1f - clampedT) * -75f
                            TransitionType.PAGE_TURN -> (1f - clampedT) * -45f
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = incomingAlpha.coerceIn(0f, 1f)
                                    translationX = size.width * txFraction
                                    scaleX = scaleFactor.coerceIn(0.2f, 1.4f)
                                    scaleY = scaleFactor.coerceIn(0.2f, 1.4f)
                                    rotationY = rotY
                                }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            palette.accentPrimary.copy(alpha = 0.85f),
                                            palette.accentSecondary.copy(alpha = 0.85f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = "CLIP B",
                                color = palette.onAccentPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }

                        if (selectedType == TransitionType.FLASH) {
                            val flashAlpha = (1f - kotlin.math.abs(clampedT - 0.5f) * 2f).coerceIn(0f, 1f) * 0.7f
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = flashAlpha))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                        Text(
                            text = "${selectedType.label} • ${selectedEasing.label}",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search transitions...", fontSize = 11.sp, color = palette.textMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedBorderColor = palette.accentPrimary,
                            unfocusedBorderColor = palette.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("transition_search_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (showFavoritesOnly) palette.accentContainer else palette.surfaceVariant,
                        border = BorderStroke(1.dp, if (showFavoritesOnly) palette.accentPrimary else palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFavoritesOnly = !showFavoritesOnly }
                            .testTag("transition_favorites_filter")
                    ) {
                        Icon(
                            imageVector = if (showFavoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Filter favorite transitions",
                            tint = if (showFavoritesOnly) Color(0xFFFFD54F) else palette.textSecondary,
                            modifier = Modifier.padding(12.dp).size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surfaceVariant,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val pool = TransitionType.entries.filter { it != TransitionType.NONE }
                                selectedType = pool[Random.nextInt(pool.size)]
                                selectedEasing = TransitionEasing.entries[Random.nextInt(TransitionEasing.entries.size)]
                                durationMs = durationPresets[Random.nextInt(durationPresets.size)].first
                            }
                            .testTag("transition_randomize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Randomize transition",
                            tint = palette.accentPrimary,
                            modifier = Modifier.padding(12.dp).size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleTypes.forEach { trType ->
                            val isSel = selectedType == trType
                            val accent = if (trType == TransitionType.NONE) palette.textMuted else palette.accentPrimary
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) palette.accentContainer else palette.cardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSel) accent else palette.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth(0.47f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedType = trType }
                                    .testTag("transition_type_${trType.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(
                                                    if (isSel) accent else palette.textMuted.copy(alpha = 0.45f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                        )
                                        Text(
                                            text = trType.label,
                                            color = if (isSel) palette.onAccentContainer else palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val isFav = trType.name in favoriteNames
                                        IconButton(
                                            onClick = { toggleFavorite(trType) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .testTag("transition_fav_${trType.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                                contentDescription = if (isFav) "Unfavorite ${trType.label}" else "Favorite ${trType.label}",
                                                tint = if (isFav) Color(0xFFFFD54F) else palette.textMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = trType.desc,
                                        color = palette.textMuted,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Easing curves
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceVariant,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Easing Curve",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TransitionEasing.entries.forEach { easing ->
                                    val isSel = selectedEasing == easing
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) palette.accentContainer else palette.cardBg,
                                        border = BorderStroke(1.dp, if (isSel) palette.accentPrimary else palette.border),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = selectedType != TransitionType.NONE) {
                                                selectedEasing = easing
                                            }
                                            .testTag("transition_easing_${easing.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = easing.label,
                                            color = if (isSel) palette.onAccentContainer else palette.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Duration slider + presets
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceVariant,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = palette.accentSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Transition Duration",
                                        color = palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.2fs", durationMs / 1000f),
                                    color = palette.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                durationPresets.forEach { (presetMs, presetLabel) ->
                                    val isMatch = durationMs == presetMs
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isMatch) palette.accentContainer else palette.cardBg,
                                        border = BorderStroke(1.dp, if (isMatch) palette.accentPrimary else palette.border),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = selectedType != TransitionType.NONE) {
                                                durationMs = presetMs
                                            }
                                            .testTag("transition_duration_preset_$presetMs")
                                    ) {
                                        Text(
                                            text = presetLabel,
                                            color = if (isMatch) palette.onAccentContainer else palette.textSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = durationMs.toFloat(),
                                onValueChange = { raw ->
                                    val snapped = ((raw / 50f).roundToLong() * 50L).coerceIn(200L, 2000L)
                                    durationMs = snapped
                                },
                                valueRange = 200f..2000f,
                                enabled = selectedType != TransitionType.NONE,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accentPrimary,
                                    activeTrackColor = palette.accentPrimary,
                                    inactiveTrackColor = palette.border
                                ),
                                modifier = Modifier.testTag("transition_duration_slider")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onApplyTransition(null)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .weight(0.4f)
                            .height(48.dp)
                            .testTag("clear_transition_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clear", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val result = if (selectedType == TransitionType.NONE) {
                                null
                            } else {
                                ClipTransition(type = selectedType, durationMs = durationMs, easing = selectedEasing)
                            }
                            onApplyTransition(result)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(0.6f)
                            .height(48.dp)
                            .testTag("apply_transition_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.onAccentPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (selectedType == TransitionType.NONE) "Remove Transition" else "Apply Transition",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

