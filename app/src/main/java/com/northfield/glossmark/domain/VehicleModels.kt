package com.northfield.glossmark.domain

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class VehicleBodyStyle(val displayName: String) {
    SEDAN("Sedan"),
    SUV("SUV"),
    TRUCK("Truck"),
}

@Serializable
enum class DepthUnit(val shortLabel: String) {
    MILS("mil"),
    MICRONS("µm"),
}

@Serializable
enum class ClearcoatStatus {
    UNMEASURED,
    HEALTHY,
    MODERATE,
    THIN_ALERT,
}

@Serializable
enum class DefectType(
    val displayName: String,
    val shortCode: String,
    val defaultMinutes: Int,
) {
    SWIRL("Swirl Marks", "SWL", 12),
    RIDS("Deep RIDS", "RID", 22),
    CHIP("Rock Chip", "CHP", 15),
    OXIDATION("Oxidation", "OXI", 18),
    OVERSPRAY("Overspray", "OVR", 14),
}

@Serializable
enum class VehicleZone(
    val displayName: String,
    val shortLabel: String,
    val correctionMinutesFactor: Double,
) {
    FRONT_BUMPER("Front Bumper", "F. Bumper", 0.9),
    HOOD("Hood", "Hood", 1.3),
    ROOF("Roof", "Roof", 1.2),
    TRUNK("Trunk / Tailgate", "Trunk", 1.0),
    REAR_BUMPER("Rear Bumper", "R. Bumper", 0.9),
    FENDER_FL("Front Left Fender", "FL Fender", 0.8),
    FENDER_FR("Front Right Fender", "FR Fender", 0.8),
    DOOR_FL("Front Left Door", "FL Door", 0.95),
    DOOR_FR("Front Right Door", "FR Door", 0.95),
    DOOR_RL("Rear Left Door", "RL Door", 0.9),
    DOOR_RR("Rear Right Door", "RR Door", 0.9),
    QUARTER_RL("Rear Left Quarter", "RL Quarter", 0.95),
    QUARTER_RR("Rear Right Quarter", "RR Quarter", 0.95),
    ROCKER_L("Left Rocker Panel", "L. Rocker", 0.7),
    ROCKER_R("Right Rocker Panel", "R. Rocker", 0.7),
    GLASS_TRIM("Glass & Trim", "Glass/Trim", 0.8),
}

@Serializable
data class DefectPin(
    val id: String,
    val zone: VehicleZone,
    val type: DefectType,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val note: String = "",
    val timestampEpochMs: Long = 0L,
)

@Serializable
data class PanelReading(
    val zone: VehicleZone,
    val depthMils: Double,
    val notes: String = "",
    val updatedEpochMs: Long = 0L,
)

object PaintDepthMath {
    const val MIN_MILS = 1.0
    const val MAX_MILS = 8.0
    const val THIN_CLEARCOAT_MILS = 3.0
    const val HEALTHY_CLEARCOAT_MILS = 4.0
    const val MICRONS_PER_MIL = 25.4

    fun milsToMicrons(mils: Double): Int = (mils.coerceIn(MIN_MILS, MAX_MILS) * MICRONS_PER_MIL).roundToInt()

    fun micronsToMils(microns: Double): Double {
        val raw = microns / MICRONS_PER_MIL
        return ((raw * 10.0).roundToInt() / 10.0).coerceIn(MIN_MILS, MAX_MILS)
    }

    fun clampMils(mils: Double): Double = ((mils * 10.0).roundToInt() / 10.0).coerceIn(MIN_MILS, MAX_MILS)

    fun clearcoatStatus(depthMils: Double?): ClearcoatStatus {
        if (depthMils == null) return ClearcoatStatus.UNMEASURED
        return when {
            depthMils < THIN_CLEARCOAT_MILS -> ClearcoatStatus.THIN_ALERT
            depthMils < HEALTHY_CLEARCOAT_MILS -> ClearcoatStatus.MODERATE
            else -> ClearcoatStatus.HEALTHY
        }
    }

    fun formatDepth(
        depthMils: Double?,
        unit: DepthUnit,
    ): String {
        if (depthMils == null) return "--"
        return when (unit) {
            DepthUnit.MILS -> String.format(java.util.Locale.US, "%.1f mil", depthMils)
            DepthUnit.MICRONS -> "${milsToMicrons(depthMils)} µm"
        }
    }
}
