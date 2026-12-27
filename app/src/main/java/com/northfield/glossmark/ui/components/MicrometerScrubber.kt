package com.northfield.glossmark.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.glossmark.domain.ClearcoatStatus
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.ui.theme.TabularMetricStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MicrometerScrubber(
    zoneLabel: String,
    depthMils: Double?,
    unit: DepthUnit,
    onDepthChanged: (Double) -> Unit,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val effectiveMils = depthMils ?: 4.2
    val status = PaintDepthMath.clearcoatStatus(depthMils)
    var lastHapticStep by remember(zoneLabel) { mutableStateOf((effectiveMils * 10).roundToInt()) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline

    fun emitDepth(rawFraction: Float) {
        val span = PaintDepthMath.MAX_MILS - PaintDepthMath.MIN_MILS
        val clamped = PaintDepthMath.clampMils(PaintDepthMath.MIN_MILS + (rawFraction.coerceIn(0f, 1f) * span))
        val step = (clamped * 10).roundToInt()
        if (step != lastHapticStep) {
            val wasAbove = lastHapticStep >= 30
            lastHapticStep = step
            if (wasAbove && step < 30) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        onDepthChanged(clamped)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
        ) {
            Column {
                Text(
                    text = "$zoneLabel Paint Depth",
                    style = MaterialTheme.typography.titleSmall,
                    color = onSurface,
                )
                Text(
                    text = if (depthMils == null) {
                        "Tap track or + / - to log reading"
                    } else {
                        "${PaintDepthMath.formatDepth(depthMils, DepthUnit.MILS)} • ${PaintDepthMath.formatDepth(depthMils, DepthUnit.MICRONS)}"
                    },
                    style = TabularMetricStyle.copy(
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        color = when (status) {
                            ClearcoatStatus.THIN_ALERT -> secondary
                            ClearcoatStatus.HEALTHY -> tertiary
                            else -> primary
                        },
                    ),
                    modifier = Modifier.testTag("micrometer_readout"),
                )
            }
            TextButton(
                onClick = onToggleUnit,
                modifier = Modifier.testTag("micrometer_unit_toggle"),
            ) {
                Text("Unit: ${unit.shortLabel}")
            }
        }

        if (status == ClearcoatStatus.THIN_ALERT) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("thin_clearcoat_alert"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Thin clearcoat warning",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = "Thin clearcoat (<3.0 mil / <75 µm) — avoid heavy compounding",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = {
                    val next = PaintDepthMath.clampMils(effectiveMils - 0.1)
                    if (next < PaintDepthMath.THIN_CLEARCOAT_MILS) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onDepthChanged(next)
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("micrometer_step_down"),
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease paint depth by 0.1 mil")
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(surfaceHigh)
                    .testTag("micrometer_canvas_track")
                    .semantics {
                        contentDescription = "Paint micrometer depth scrubber for $zoneLabel"
                    },
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(zoneLabel) {
                            detectTapGestures { offset ->
                                emitDepth(offset.x / size.width.toFloat().coerceAtLeast(1f))
                            }
                        }
                        .pointerInput(zoneLabel) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                emitDepth(change.position.x / size.width.toFloat().coerceAtLeast(1f))
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val span = (PaintDepthMath.MAX_MILS - PaintDepthMath.MIN_MILS).toFloat()
                    val thinEndFrac = ((PaintDepthMath.THIN_CLEARCOAT_MILS - PaintDepthMath.MIN_MILS) / span).toFloat()
                    val healthyStartFrac = ((PaintDepthMath.HEALTHY_CLEARCOAT_MILS - PaintDepthMath.MIN_MILS) / span).toFloat()

                    // Semantic zone bands
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.25f),
                        topLeft = Offset(0f, h * 0.25f),
                        size = Size(w * thinEndFrac, h * 0.5f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    drawRect(
                        color = primary.copy(alpha = 0.22f),
                        topLeft = Offset(w * thinEndFrac, h * 0.25f),
                        size = Size(w * (healthyStartFrac - thinEndFrac), h * 0.5f),
                    )
                    drawRoundRect(
                        color = tertiary.copy(alpha = 0.22f),
                        topLeft = Offset(w * healthyStartFrac, h * 0.25f),
                        size = Size(w * (1f - healthyStartFrac), h * 0.5f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )

                    // Vernier ticks
                    for (step in 10..80 step 5) {
                        val frac = (step / 10f - PaintDepthMath.MIN_MILS.toFloat()) / span
                        val x = frac * w
                        val major = step % 10 == 0
                        drawLine(
                            color = onSurface.copy(alpha = if (major) 0.55f else 0.25f),
                            start = Offset(x, if (major) h * 0.14f else h * 0.28f),
                            end = Offset(x, if (major) h * 0.86f else h * 0.72f),
                            strokeWidth = if (major) 2f else 1.2f,
                        )
                    }

                    // Active thumb needle
                    val thumbFrac = ((effectiveMils - PaintDepthMath.MIN_MILS) / span).toFloat().coerceIn(0f, 1f)
                    val thumbX = thumbFrac * w
                    val thumbColor = when (status) {
                        ClearcoatStatus.THIN_ALERT -> secondary
                        ClearcoatStatus.HEALTHY -> tertiary
                        else -> primary
                    }
                    drawLine(
                        color = thumbColor,
                        start = Offset(thumbX, 4f),
                        end = Offset(thumbX, h - 4f),
                        strokeWidth = 5f,
                    )
                    drawCircle(
                        color = thumbColor,
                        radius = 10f,
                        center = Offset(thumbX, h / 2f),
                    )
                }
            }

            FilledTonalIconButton(
                onClick = {
                    val next = PaintDepthMath.clampMils(effectiveMils + 0.1)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDepthChanged(next)
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("micrometer_step_up"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase paint depth by 0.1 mil")
            }
        }
    }
}
