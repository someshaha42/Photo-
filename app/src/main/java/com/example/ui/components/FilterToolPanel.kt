package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class FilterSubTab(val label: String) {
    BLEND("Blend"),
    SHADOW("Shadow"),
    FILL("Fill")
}

private enum class FilterPaletteTarget {
    STROKE,
    SHADOW,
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

            FilterSubTab.SHADOW -> {
                val eff = selectedLayer.effectStyle
                val textLayer = selectedLayer as? TextLayer
                val strokeOn = if (textLayer != null) textLayer.strokeWidth > 0.01f else eff.strokeWidth > 0.01f
                val strokeW = if (textLayer != null) textLayer.strokeWidth else eff.strokeWidth
                val strokeCol = if (textLayer != null) textLayer.strokeColorArgb else eff.strokeColorArgb
                val shadowOn = if (textLayer != null) textLayer.shadowEnabled else eff.shadowEnabled
                val shadowR = if (textLayer != null) textLayer.shadowRadius else eff.shadowRadius
                val shadowCol = if (textLayer != null) textLayer.shadowColorArgb else eff.shadowColorArgb
                val shadowAngle = if (textLayer != null) textLayer.shadowAngleDeg else eff.shadowAngleDeg
                val shadowDist = if (textLayer != null) textLayer.shadowDistance else eff.shadowDistance

                // 1. Stroke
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

                // 2. Shadow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (shadowOn) "Shadow (${shadowR.roundToInt()}px)" else "Shadow",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = shadowOn,
                        onCheckedChange = { checked ->
                            onUpdateEffectStyleTransient { prev ->
                                prev.copy(
                                    shadowEnabled = checked,
                                    shadowRadius = if (checked && prev.shadowRadius <= 0.5f) 10f else prev.shadowRadius
                                )
                            }
                            onEndTransaction()
                        },
                        modifier = Modifier.testTag("filter_shadow_toggle")
                    )
                }
                if (shadowOn) {
                    Slider(
                        value = shadowR.coerceIn(1f, 36f),
                        onValueChange = { r ->
                            onUpdateEffectStyleTransient { it.copy(shadowEnabled = true, shadowRadius = r) }
                        },
                        onValueChangeFinished = onEndTransaction,
                        valueRange = 1f..36f,
                        modifier = Modifier.testTag("filter_shadow_radius_slider")
                    )

                    val isNormalDirection = shadowDist <= 0.1f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isNormalDirection) {
                                "Direction: Normal"
                            } else {
                                "Direction: ${shadowAngle.roundToInt()}° • ${shadowDist.roundToInt()}px"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FilterChip(
                            selected = isNormalDirection,
                            onClick = {
                                onUpdateEffectStyleTransient {
                                    it.copy(
                                        shadowEnabled = true,
                                        shadowAngleDeg = 0f,
                                        shadowDistance = 0f
                                    )
                                }
                                onEndTransaction()
                            },
                            label = { Text("Normal", fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("filter_shadow_normal_chip")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShadowDirectionDial(
                            angleDeg = shadowAngle,
                            distance = shadowDist,
                            onAngleChanged = { deg ->
                                onUpdateEffectStyleTransient { prev ->
                                    prev.copy(
                                        shadowEnabled = true,
                                        shadowAngleDeg = deg,
                                        shadowDistance = if (prev.shadowDistance < 0.5f) 8f else prev.shadowDistance
                                    )
                                }
                            },
                            onGestureEnd = onEndTransaction
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Offset Distance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isNormalDirection) "Normal" else "${shadowDist.roundToInt()}px",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = shadowDist.coerceIn(0f, 48f),
                                onValueChange = { d ->
                                    onUpdateEffectStyleTransient {
                                        it.copy(shadowEnabled = true, shadowDistance = d)
                                    }
                                },
                                onValueChangeFinished = onEndTransaction,
                                valueRange = 0f..48f,
                                modifier = Modifier.testTag("filter_shadow_distance_slider")
                            )
                        }
                    }

                    FilterColorSwatchesRow(
                        selectedArgb = shadowCol,
                        tagPrefix = "filter_shadow_color",
                        onOpenPalette = { activePaletteTarget = FilterPaletteTarget.SHADOW },
                        onLaunchEyedropper = { onLaunchEyedropper(EyedropperTarget.FILTER_SHADOW) },
                        onSelectColor = { c ->
                            onUpdateEffectStyleTransient { it.copy(shadowEnabled = true, shadowColorArgb = c) }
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
            FilterPaletteTarget.SHADOW -> textLayer?.shadowColorArgb ?: eff.shadowColorArgb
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
                    FilterPaletteTarget.SHADOW -> {
                        onUpdateEffectStyleTransient { prev ->
                            prev.copy(
                                shadowEnabled = true,
                                shadowRadius = if (prev.shadowRadius <= 0.5f) 10f else prev.shadowRadius,
                                shadowColorArgb = chosenArgb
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
    onOpenPalette: () -> Unit,
    onLaunchEyedropper: () -> Unit,
    onSelectColor: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterEyedropperButton(
            tag = "${tagPrefix}_eyedropper",
            onClick = onLaunchEyedropper
        )
        FilterPaletteButton(
            tag = "${tagPrefix}_palette",
            onClick = onOpenPalette
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LAYER_COLORS.forEachIndexed { idx, argb ->
                val selected = selectedArgb == argb
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(argb.toInt()))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) StudioEmerald else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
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
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, StudioAzure, CircleShape)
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
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                )
            )
            .border(1.5.dp, Color.White, CircleShape)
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

@Composable
private fun ShadowDirectionDial(
    angleDeg: Float,
    distance: Float,
    onAngleChanged: (Float) -> Unit,
    onGestureEnd: () -> Unit
) {
    val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val fillColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val isNormal = distance <= 0.1f

    fun computeAngle(pos: Offset, sizePx: Float): Float {
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val rawDeg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
        return ((rawDeg % 360f) + 360f) % 360f
    }

    Canvas(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onAngleChanged(computeAngle(offset, size.width.toFloat()))
                    onGestureEnd()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onGestureEnd() },
                    onDragCancel = { onGestureEnd() }
                ) { change, _ ->
                    change.consume()
                    onAngleChanged(computeAngle(change.position, size.width.toFloat()))
                }
            }
            .testTag("filter_shadow_angle_dial")
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) - 4.dp.toPx()

        drawCircle(color = fillColor, radius = radius, center = center)
        drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(width = 1.5.dp.toPx()))

        // 8 compass ticks (45 deg intervals)
        for (i in 0 until 8) {
            val tickRad = i * (PI / 4.0)
            val rIn = radius * 0.80f
            val rOut = radius * 0.94f
            drawLine(
                color = ringColor,
                start = Offset(
                    center.x + (cos(tickRad) * rIn).toFloat(),
                    center.y + (sin(tickRad) * rIn).toFloat()
                ),
                end = Offset(
                    center.x + (cos(tickRad) * rOut).toFloat(),
                    center.y + (sin(tickRad) * rOut).toFloat()
                ),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        if (isNormal) {
            drawCircle(color = StudioAzure, radius = 6.dp.toPx(), center = center)
        } else {
            val rad = Math.toRadians(angleDeg.toDouble())
            val handleDist = radius * 0.68f
            val tip = Offset(
                center.x + (cos(rad) * handleDist).toFloat(),
                center.y + (sin(rad) * handleDist).toFloat()
            )
            drawCircle(color = ringColor, radius = 3.dp.toPx(), center = center)
            drawLine(color = StudioAzure, start = center, end = tip, strokeWidth = 2.5.dp.toPx())
            drawCircle(color = StudioAmber, radius = 6.5.dp.toPx(), center = tip)
        }
    }
}
