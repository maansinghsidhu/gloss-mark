package com.northfield.glossmark.domain

import kotlinx.serialization.Serializable

@Serializable
data class AiWalkaroundAnalysis(
    val damageTags: List<String> = emptyList(),
    val recommendedStage: String = "2-Step Correction",
    val estimatedHours: Double = 6.5,
    val clearcoatCaution: String = "",
    val customerCareNotes: String = "",
    val sourceLabel: String = "Offline Estimator Preview",
    val analyzedEpochMs: Long = 0L,
)

@Serializable
data class VehicleInspection(
    val id: String,
    val vehicleTitle: String,
    val bodyStyle: VehicleBodyStyle = VehicleBodyStyle.SEDAN,
    val clientName: String = "",
    val clientPhone: String = "",
    val vinOrPlate: String = "",
    val readings: Map<VehicleZone, PanelReading> = emptyMap(),
    val defects: List<DefectPin> = emptyList(),
    val quoteConfig: QuoteConfig = QuoteConfig(),
    val aiAnalysis: AiWalkaroundAnalysis? = null,
    val updatedEpochMs: Long = 0L,
    val createdEpochMs: Long = 0L,
) {
    fun lowestReadingMils(): Double? = readings.values.minOfOrNull { it.depthMils }

    fun averageReadingMils(): Double? {
        if (readings.isEmpty()) return null
        return readings.values.map { it.depthMils }.average()
    }

    fun thinZones(): List<VehicleZone> =
        readings.values
            .filter { PaintDepthMath.clearcoatStatus(it.depthMils) == ClearcoatStatus.THIN_ALERT }
            .map { it.zone }

    companion object {
        fun starterWalkaround(nowMs: Long = System.currentTimeMillis()): VehicleInspection =
            VehicleInspection(
                id = "walkaround-starter-1",
                vehicleTitle = "2024 Porsche 911 Carrera",
                bodyStyle = VehicleBodyStyle.SEDAN,
                clientName = "Alex Rivera",
                clientPhone = "",
                vinOrPlate = "992-BLK",
                readings = mapOf(
                    VehicleZone.HOOD to PanelReading(VehicleZone.HOOD, 4.4, "Factory clearcoat", nowMs),
                    VehicleZone.ROOF to PanelReading(VehicleZone.ROOF, 4.1, "", nowMs),
                    VehicleZone.DOOR_FL to PanelReading(VehicleZone.DOOR_FL, 3.6, "Light prior polish", nowMs),
                ),
                defects = listOf(
                    DefectPin(
                        id = "pin-init-1",
                        zone = VehicleZone.HOOD,
                        type = DefectType.SWIRL,
                        normX = 0.52f,
                        normY = 0.44f,
                        note = "Wash marring under LED",
                        timestampEpochMs = nowMs,
                    ),
                ),
                quoteConfig = QuoteConfig(
                    tier = PackageTier.BETTER_TWO_STEP,
                    hourlyRateUsd = 125.0,
                    ceramicSku = CeramicSku.PRO_3YR,
                ),
                updatedEpochMs = nowMs,
                createdEpochMs = nowMs,
            )
    }
}
