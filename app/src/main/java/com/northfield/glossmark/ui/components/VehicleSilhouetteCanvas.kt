package com.northfield.glossmark.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.glossmark.domain.ClearcoatStatus
import com.northfield.glossmark.domain.DefectPin
import com.northfield.glossmark.domain.DefectType
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.PanelReading
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.domain.VehicleZone
import com.northfield.glossmark.ui.theme.JetBrainsMonoFamily

private data class ZoneHitBox(
    val zone: VehicleZone,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun toRect(width: Float, height: Float): Rect =
        Rect(left * width, top * height, right * width, bottom * height)
}

private fun zoneLayoutFor(bodyStyle: VehicleBodyStyle): List<ZoneHitBox> =
    when (bodyStyle) {
        VehicleBodyStyle.SEDAN -> listOf(
            ZoneHitBox(VehicleZone.FRONT_BUMPER, 0.23f, 0.04f, 0.77f, 0.13f),
            ZoneHitBox(VehicleZone.HOOD, 0.24f, 0.14f, 0.76f, 0.34f),
            ZoneHitBox(VehicleZone.GLASS_TRIM, 0.27f, 0.35f, 0.73f, 0.44f),
            ZoneHitBox(VehicleZone.ROOF, 0.28f, 0.45f, 0.72f, 0.67f),
            ZoneHitBox(VehicleZone.TRUNK, 0.25f, 0.68f, 0.75f, 0.85f),
            ZoneHitBox(VehicleZone.REAR_BUMPER, 0.23f, 0.86f, 0.77f, 0.95f),
            ZoneHitBox(VehicleZone.FENDER_FL, 0.11f, 0.14f, 0.23f, 0.34f),
            ZoneHitBox(VehicleZone.FENDER_FR, 0.77f, 0.14f, 0.89f, 0.34f),
            ZoneHitBox(VehicleZone.DOOR_FL, 0.11f, 0.35f, 0.26f, 0.52f),
            ZoneHitBox(VehicleZone.DOOR_FR, 0.74f, 0.35f, 0.89f, 0.52f),
            ZoneHitBox(VehicleZone.DOOR_RL, 0.11f, 0.53f, 0.26f, 0.68f),
            ZoneHitBox(VehicleZone.DOOR_RR, 0.74f, 0.53f, 0.89f, 0.68f),
            ZoneHitBox(VehicleZone.QUARTER_RL, 0.11f, 0.69f, 0.24f, 0.85f),
            ZoneHitBox(VehicleZone.QUARTER_RR, 0.76f, 0.69f, 0.89f, 0.85f),
            ZoneHitBox(VehicleZone.ROCKER_L, 0.03f, 0.30f, 0.10f, 0.72f),
            ZoneHitBox(VehicleZone.ROCKER_R, 0.90f, 0.30f, 0.97f, 0.72f),
        )
        VehicleBodyStyle.SUV -> listOf(
            ZoneHitBox(VehicleZone.FRONT_BUMPER, 0.22f, 0.04f, 0.78f, 0.13f),
            ZoneHitBox(VehicleZone.HOOD, 0.24f, 0.14f, 0.76f, 0.31f),
            ZoneHitBox(VehicleZone.GLASS_TRIM, 0.26f, 0.32f, 0.74f, 0.41f),
            ZoneHitBox(VehicleZone.ROOF, 0.26f, 0.42f, 0.74f, 0.75f),
            ZoneHitBox(VehicleZone.TRUNK, 0.25f, 0.76f, 0.75f, 0.86f),
            ZoneHitBox(VehicleZone.REAR_BUMPER, 0.22f, 0.87f, 0.78f, 0.96f),
            ZoneHitBox(VehicleZone.FENDER_FL, 0.10f, 0.14f, 0.23f, 0.31f),
            ZoneHitBox(VehicleZone.FENDER_FR, 0.77f, 0.14f, 0.90f, 0.31f),
            ZoneHitBox(VehicleZone.DOOR_FL, 0.10f, 0.32f, 0.25f, 0.51f),
            ZoneHitBox(VehicleZone.DOOR_FR, 0.75f, 0.32f, 0.90f, 0.51f),
            ZoneHitBox(VehicleZone.DOOR_RL, 0.10f, 0.52f, 0.25f, 0.70f),
            ZoneHitBox(VehicleZone.DOOR_RR, 0.75f, 0.52f, 0.90f, 0.70f),
            ZoneHitBox(VehicleZone.QUARTER_RL, 0.10f, 0.71f, 0.24f, 0.86f),
            ZoneHitBox(VehicleZone.QUARTER_RR, 0.76f, 0.71f, 0.90f, 0.86f),
            ZoneHitBox(VehicleZone.ROCKER_L, 0.02f, 0.28f, 0.09f, 0.74f),
            ZoneHitBox(VehicleZone.ROCKER_R, 0.91f, 0.28f, 0.98f, 0.74f),
        )
        VehicleBodyStyle.TRUCK -> listOf(
            ZoneHitBox(VehicleZone.FRONT_BUMPER, 0.22f, 0.04f, 0.78f, 0.12f),
            ZoneHitBox(VehicleZone.HOOD, 0.24f, 0.13f, 0.76f, 0.30f),
            ZoneHitBox(VehicleZone.GLASS_TRIM, 0.26f, 0.31f, 0.74f, 0.39f),
            ZoneHitBox(VehicleZone.ROOF, 0.26f, 0.40f, 0.74f, 0.57f),
            ZoneHitBox(VehicleZone.TRUNK, 0.25f, 0.59f, 0.75f, 0.86f),
            ZoneHitBox(VehicleZone.REAR_BUMPER, 0.22f, 0.87f, 0.78f, 0.96f),
            ZoneHitBox(VehicleZone.FENDER_FL, 0.10f, 0.13f, 0.23f, 0.30f),
            ZoneHitBox(VehicleZone.FENDER_FR, 0.77f, 0.13f, 0.90f, 0.30f),
            ZoneHitBox(VehicleZone.DOOR_FL, 0.10f, 0.31f, 0.25f, 0.45f),
            ZoneHitBox(VehicleZone.DOOR_FR, 0.75f, 0.31f, 0.90f, 0.45f),
            ZoneHitBox(VehicleZone.DOOR_RL, 0.10f, 0.46f, 0.25f, 0.58f),
            ZoneHitBox(VehicleZone.DOOR_RR, 0.75f, 0.46f, 0.90f, 0.58f),
            ZoneHitBox(VehicleZone.QUARTER_RL, 0.10f, 0.59f, 0.24f, 0.86f),
            ZoneHitBox(VehicleZone.QUARTER_RR, 0.76f, 0.59f, 0.90f, 0.86f),
            ZoneHitBox(VehicleZone.ROCKER_L, 0.02f, 0.28f, 0.09f, 0.76f),
            ZoneHitBox(VehicleZone.ROCKER_R, 0.91f, 0.28f, 0.98f, 0.76f),
        )
    }

fun defectPinColor(type: DefectType): Color =
    when (type) {
        DefectType.SWIRL -> Color(0xFF00C2FF)
        DefectType.RIDS -> Color(0xFFFF5E3A)
        DefectType.CHIP -> Color(0xFFFFB020)
        DefectType.OXIDATION -> Color(0xFFD977FF)
        DefectType.OVERSPRAY -> Color(0xFF2CE69B)
    }

@Composable
fun VehicleSilhouetteCanvas(
    bodyStyle: VehicleBodyStyle,
    selectedZone: VehicleZone,
    readings: Map<VehicleZone, PanelReading>,
    defects: List<DefectPin>,
    depthUnit: DepthUnit,
    pinDropType: DefectType?,
    onZoneTapped: (zone: VehicleZone, normX: Float, normY: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val zones = remember(bodyStyle) { zoneLayoutFor(bodyStyle) }

    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(surfaceContainer)
                .border(1.dp, outlineColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .testTag("vehicle_silhouette_canvas")
                .semantics {
                    contentDescription = "Interactive 16-zone ${bodyStyle.displayName} paint inspection diagram"
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .pointerInput(bodyStyle, pinDropType) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val hit = zones.firstOrNull { box ->
                                box.toRect(w, h).contains(tapOffset)
                            } ?: return@detectTapGestures
                            val rect = hit.toRect(w, h)
                            val nx = ((tapOffset.x - rect.left) / rect.width.coerceAtLeast(1f)).coerceIn(0.12f, 0.88f)
                            val ny = ((tapOffset.y - rect.top) / rect.height.coerceAtLeast(1f)).coerceIn(0.12f, 0.88f)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onZoneTapped(hit.zone, nx, ny)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height

                // Outer vehicle chassis silhouette backdrop
                val chassisPath = Path().apply {
                    moveTo(w * 0.16f, h * 0.08f)
                    quadraticTo(w * 0.50f, h * 0.01f, w * 0.84f, h * 0.08f)
                    lineTo(w * 0.92f, h * 0.25f)
                    lineTo(w * 0.92f, h * 0.78f)
                    lineTo(w * 0.84f, h * 0.95f)
                    quadraticTo(w * 0.50f, h * 0.99f, w * 0.16f, h * 0.95f)
                    lineTo(w * 0.08f, h * 0.78f)
                    lineTo(w * 0.08f, h * 0.25f)
                    close()
                }
                drawPath(
                    path = chassisPath,
                    color = surfaceHigh.copy(alpha = 0.55f),
                )
                drawPath(
                    path = chassisPath,
                    color = outlineColor.copy(alpha = 0.4f),
                    style = Stroke(width = 2f),
                )

                // Draw each of the 16 interactive zones
                zones.forEach { box ->
                    val rect = box.toRect(w, h)
                    val reading = readings[box.zone]
                    val status = PaintDepthMath.clearcoatStatus(reading?.depthMils)
                    val isSelected = box.zone == selectedZone

                    val fillColor = when (status) {
                        ClearcoatStatus.THIN_ALERT -> secondaryColor.copy(alpha = 0.26f)
                        ClearcoatStatus.MODERATE -> primaryColor.copy(alpha = 0.18f)
                        ClearcoatStatus.HEALTHY -> tertiaryColor.copy(alpha = 0.20f)
                        ClearcoatStatus.UNMEASURED -> surfaceHigh.copy(alpha = 0.85f)
                    }

                    val strokeColor = when {
                        isSelected -> primaryColor
                        status == ClearcoatStatus.THIN_ALERT -> secondaryColor
                        else -> outlineColor.copy(alpha = 0.7f)
                    }
                    val strokeWidth = if (isSelected) 4.5f else 1.8f

                    drawRoundRect(
                        color = fillColor,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = strokeWidth),
                    )

                    // Compact panel code / depth readout for wide zones
                    if (rect.width > 72f && rect.height > 26f) {
                        val label = if (reading != null) {
                            "${box.zone.shortLabel} · ${PaintDepthMath.formatDepth(reading.depthMils, depthUnit)}"
                        } else {
                            box.zone.shortLabel
                        }
                        val measured = textMeasurer.measure(
                            text = label,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = onSurface,
                            ),
                        )
                        if (measured.size.width <= rect.width - 6f) {
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(
                                    x = rect.center.x - measured.size.width / 2f,
                                    y = rect.center.y - measured.size.height / 2f,
                                ),
                            )
                        }
                    }

                    // Plot color-coded defect pins inside this zone
                    val zonePins = defects.filter { it.zone == box.zone }
                    zonePins.forEach { pin ->
                        val px = rect.left + rect.width * pin.normX
                        val py = rect.top + rect.height * pin.normY
                        val pinColor = defectPinColor(pin.type)
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.65f),
                            radius = 9f,
                            center = Offset(px, py),
                        )
                        drawCircle(
                            color = pinColor,
                            radius = 6.5f,
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }

        // Accessible 16-Zone Quick Strip (48dp touch height, readable at 150% fontScale)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VehicleZone.entries.forEach { zone ->
                val isSelected = zone == selectedZone
                val reading = readings[zone]
                val isThin = PaintDepthMath.clearcoatStatus(reading?.depthMils) == ClearcoatStatus.THIN_ALERT
                val pinCount = defects.count { it.zone == zone }
                val badge = buildString {
                    append(zone.shortLabel)
                    if (reading != null) {
                        append(" ")
                        append(PaintDepthMath.formatDepth(reading.depthMils, depthUnit))
                    }
                    if (pinCount > 0) {
                        append(" ($pinCount)")
                    }
                }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onZoneTapped(zone, 0.5f, 0.5f)
                    },
                    label = {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    border = if (isThin && !isSelected) {
                        BorderStroke(1.5.dp, secondaryColor)
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("zone_chip_${zone.name}"),
                )
            }
        }
    }
}
