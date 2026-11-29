package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EditorLayer
import com.example.model.LayerBlendMode
import com.example.model.LayerEffectStyle
import com.example.model.TextLayer
import com.example.ui.EyedropperTarget
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAzure
import com.example.ui.theme.StudioEmerald
import kotlin.math.roundToInt

private enum class FilterSubTab(val label: String) {
    BLEND("Blend"),
    GLOW("Glow"),
    FILL("Fill")
}

private enum class FilterPaletteTarget {
    STROKE,
    GLOW,
    FILL
}

@Composable
fun FilterToolPanel(
    selectedLayer: EditorLayer?,
    isEditingFillMedia: Boolean,
    onSetBlendMode: (LayerBlendMode) -> Unit,
    onUpdateEffectStyleTransient: ((LayerEffectStyle) -> LayerEffectStyle) -> Unit,
    onSetOpacityTransient: (Float) -> Unit,
    onSetFillColor: (Long?) -> Unit,
    onPickFillMedia: () -> Unit,
    onSetEditingFillMedia: (Boolean) -> Unit,
    onClearFillMedia: () -> Unit,
    onLaunchEyedropper: (EyedropperTarget) -> Unit = {},
    onEndTransaction: () -> Unit
) {
    var activeTab by remember { mutableStateOf(FilterSubTab.BLEND) }
    var activePaletteTarget by remember { mutableStateOf<FilterPaletteTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selectedLayer == null) {
            Text(
                text = "Select any Photo, Text, or Group layer",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            return
        }

        // Sub-tabs: Blend | Shadow | Fill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = {
                        activeTab = tab
                        if (tab != FilterSubTab.FILL && isEditingFillMedia) {
                            onSetEditingFillMedia(false)
                        }
                    },
                    label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("filter_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            FilterSubTab.BLEND -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LayerBlendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedLayer.blendMode == mode,
                            onClick = { onSetBlendMode(mode) },
                            label = {
                                Text(
                                    text = if (mode == LayerBlendMode.NORMAL) "Normal (Default)" else mode.label,
                                    fontWeight = if (selectedLayer.blendMode == mode) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("blend_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            FilterSubTab.GLOW -> {
                val eff = selectedLayer.effectStyle
                val textLayer = selectedLayer as? TextLayer
                val glowOn = textLayer?.glowEnabled ?: eff.glowEnabled
                val glowCol = textLayer?.glowColorArgb ?: eff.glowColorArgb
                val glowSpread = textLayer?.glowSpread ?: eff.glowSpread
                val glowSize = textLayer?.glowSize ?: eff.glowSize
                val strokeOn = if (textLayer != null) textLayer.strokeWidth > 0.01f else eff.strokeWidth > 0.01f
                val strokeW = if (textLayer != null) textLayer.strokeWidth else eff.strokeWidth
                val strokeCol = if (textLayer != null) textLayer.strokeColorArgb else eff.strokeColorArgb

                // 1. KineMaster-style Glow section (Enable + Color Box/HEX/RGBA + Spread + Size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = glowOn,
                        onCheckedChange = { checked ->
                            onUpdateEffectStyleTransient { prev ->
                                prev.copy(glowEnabled = checked)
                            }
                            onEndTransaction()
                        },
                        modifier = Modifier.testTag("filter_glow_toggle")
                    )
                }

                if (glowOn) {
                    val glowColorInt = glowCol.toInt()
                    val rVal = android.graphics.Color.red(glowColorInt)
                    val gVal = android.graphics.Color.green(glowColorInt)
                    val bVal = android.graphics.Color.blue(glowColorInt)
                    val aVal = android.graphics.Color.alpha(glowColorInt)
                    val hexRgb = String.format("#%02X%02X%02X", rVal, gVal, bVal)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(glowColorInt))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { activePaletteTarget = FilterPaletteTarget.GLOW }
                                .testTag("filter_glow_color_box")
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { activePaletteTarget = FilterPaletteTarget.GLOW },
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = hexRgb,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "R:$rVal G:$gVal B:$bVal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "A:$aVal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilterEyedropperButton(
                            tag = "filter_glow_color_eyedropper",
                            onClick = { onLaunchEyedropper(EyedropperTarget.FILTER_GLOW) }
                        )
                        FilterPaletteButton(
                            tag = "filter_glow_color_palette",
                            onClick = { activePaletteTarget = FilterPaletteTarget.GLOW }
                        )
                    }

                    FilterColorSwatchesRow(
                        selectedArgb = glowCol,
                        tagPrefix = "filter_glow_color",
                        showUtilityButtons = false,
                        extraPresetColors = listOf(0xFFFDFF57L),
                        onOpenPalette = { activePaletteTarget = FilterPaletteTarget.GLOW },
                        onLaunchEyedropper = { onLaunchEyedropper(EyedropperTarget.FILTER_GLOW) },
                        onSelectColor = { c ->
                            onUpdateEffectStyleTransient { it.copy(glowEnabled = true, glowColorArgb = c) }
                            onEndTransaction()
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Spread",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "+${glowSpread.roundToInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = glowSpread.coerceIn(0f, 100f),
                        onValueChange = { s ->
                            onUpdateEffectStyleTransient { it.copy(glowEnabled = true, glowSpread = s) }
                        },
                        onValueChangeFinished = onEndTransaction,
                        valueRange = 0f..100f,
                        modifier = Modifier.testTag("filter_glow_spread_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "+${glowSize.roundToInt()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = glowSize.coerceIn(0f, 100f),
                        onValueChange = { sz ->
                            onUpdateEffectStyleTransient { it.copy(glowEnabled = true, glowSize = sz) }
                        },
                        onValueChangeFinished = onEndTransaction,
                        valueRange = 0f..100f,
                        modifier = Modifier.testTag("filter_glow_size_slider")
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                // 2. Stroke
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strokeOn) "Stroke (${strokeW.roundToInt()}px)" else "Stroke",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = strokeOn,
                        onCheckedChange = { checked ->
                            onUpdateEffectStyleTransient { prev ->
                                prev.copy(
                                    strokeWidth = if (checked) (if (prev.strokeWidth <= 0.5f) 4f else prev.strokeWidth) else 0f
                                )
                            }
                            onEndTransaction()
                        },
                        modifier = Modifier.testTag("filter_stroke_toggle")
                    )
                }
                if (strokeOn) {
                    Slider(
                        value = strokeW.coerceIn(1f, 24f),
                        onValueChange = { w ->
                            onUpdateEffectStyleTransient { it.copy(strokeWidth = w) }
                        },
                        onValueChangeFinished = onEndTransaction,
                        valueRange = 1f..24f,
                        modifier = Modifier.testTag("filter_stroke_width_slider")
                    )
                    FilterColorSwatchesRow(
                        selectedArgb = strokeCol,
                        tagPrefix = "filter_stroke_color",
                        onOpenPalette = { activePaletteTarget = FilterPaletteTarget.STROKE },
                        onLaunchEyedropper = { onLaunchEyedropper(EyedropperTarget.FILTER_STROKE) },
                        onSelectColor = { c ->
                            onUpdateEffectStyleTransient { it.copy(strokeColorArgb = c) }
                            onEndTransaction()
                        }
                    )
                }

                // 3. Opacity
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Opacity", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("${(selectedLayer.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                }
                Slider(
                    value = selectedLayer.opacity.coerceIn(0f, 1f),
                    onValueChange = onSetOpacityTransient,
                    onValueChangeFinished = onEndTransaction,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("filter_opacity_slider")
                )
            }

            FilterSubTab.FILL -> {
                val fill = selectedLayer.fillStyle
                Text(
                    text = "Fill Color",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onSetFillColor(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_fill_color_clear")
                    ) {
                        Text("None")
                    }

                    // Eyedropper Pen button
                    FilterEyedropperButton(
                        tag = "filter_fill_color_eyedropper",
                        onClick = { onLaunchEyedropper(EyedropperTarget.FILTER_FILL) }
                    )

                    // Custom Color Palette button
                    FilterPaletteButton(
                        tag = "filter_fill_color_palette",
                        onClick = { activePaletteTarget = FilterPaletteTarget.FILL }
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LAYER_COLORS.forEachIndexed { idx, argb ->
                            val selected = fill.fillColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) StudioAzure else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { onSetFillColor(argb) }
                                    .testTag("filter_fill_color_$idx")
                            )
                        }
                    }
                }

                Text(
                    text = "Fill Media (Clips Inside Layer)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPickFillMedia,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAzure),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("filter_fill_pick_media")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (fill.fillMediaUri != null) "Replace Media" else "Pick Media")
                    }

                    if (fill.fillMediaUri != null) {
                        FilterChip(
                            selected = isEditingFillMedia,
                            onClick = { onSetEditingFillMedia(!isEditingFillMedia) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = if (isEditingFillMedia) "Done Media Edit" else "Adjust Inside",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier.testTag("filter_fill_edit_media_toggle")
                        )

                        OutlinedButton(
                            onClick = onClearFillMedia,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("filter_fill_media_clear")
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }

                if (fill.fillMediaUri != null) {
                    Text(
                        text = if (isEditingFillMedia) {
                            "Drag, pinch-zoom, or rotate inside canvas to move only the fill photo."
                        } else {
                            "Tap \"Adjust Inside\" to reposition/zoom the fill photo without moving the layer."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isEditingFillMedia) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    val paletteTarget = activePaletteTarget
    if (paletteTarget != null && selectedLayer != null) {
        val textLayer = selectedLayer as? TextLayer
        val eff = selectedLayer.effectStyle
        val seedColor = when (paletteTarget) {
            FilterPaletteTarget.STROKE -> textLayer?.strokeColorArgb ?: eff.strokeColorArgb
            FilterPaletteTarget.GLOW -> textLayer?.glowColorArgb ?: eff.glowColorArgb
            FilterPaletteTarget.FILL -> selectedLayer.fillStyle.fillColorArgb ?: 0xFFFF4D4FL
        }
        ColorPalettePickerDialog(
            initialArgb = seedColor,
            onColorSelected = { chosenArgb ->
                when (paletteTarget) {
                    FilterPaletteTarget.STROKE -> {
                        onUpdateEffectStyleTransient { prev ->
                            prev.copy(
                                strokeWidth = if (prev.strokeWidth <= 0.5f) 4f else prev.strokeWidth,
                                strokeColorArgb = chosenArgb
                            )
                        }
                        onEndTransaction()
                    }
                    FilterPaletteTarget.GLOW -> {
                        onUpdateEffectStyleTransient { prev ->
                            prev.copy(
                                glowEnabled = true,
                                glowColorArgb = chosenArgb
                            )
                        }
                        onEndTransaction()
                    }
                    FilterPaletteTarget.FILL -> {
                        onSetFillColor(chosenArgb)
                    }
                }
                activePaletteTarget = null
            },
            onDismiss = { activePaletteTarget = null }
        )
    }
}

@Composable
private fun FilterColorSwatchesRow(
    selectedArgb: Long,
    tagPrefix: String,
    showUtilityButtons: Boolean = true,
    extraPresetColors: List<Long> = emptyList(),
    onOpenPalette: () -> Unit,
    onLaunchEyedropper: () -> Unit,
    onSelectColor: (Long) -> Unit
) {
    val swatches = remember(extraPresetColors) {
        (extraPresetColors + LAYER_COLORS).distinct()
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showUtilityButtons) {
            FilterEyedropperButton(
                tag = "${tagPrefix}_eyedropper",
                onClick = onLaunchEyedropper
            )
            FilterPaletteButton(
                tag = "${tagPrefix}_palette",
                onClick = onOpenPalette
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEachIndexed { idx, argb ->
                val selected = selectedArgb == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color(argb.toInt()))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) StudioEmerald else MaterialTheme.colorScheme.outline,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .clickable { onSelectColor(argb) }
                        .testTag("${tagPrefix}_$idx")
                )
            }
        }
    }
}

@Composable
private fun FilterEyedropperButton(
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, StudioAzure, androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Colorize,
            contentDescription = "Pick Color from Screen",
            tint = StudioAzure,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun FilterPaletteButton(
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                )
            )
            .border(1.5.dp, Color.White, androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Palette,
            contentDescription = "Custom Color Palette",
            tint = Color.White,
            modifier = Modifier.size(15.dp)
        )
    }
}
