package com.northfield.glossmark.domain

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
enum class PackageTier(
    val title: String,
    val shortTitle: String,
    val badgeLabel: String,
    val baseStageHours: Double,
    val defaultSku: CeramicSku,
) {
    GOOD_ONE_STEP(
        title = "1-Step Gloss Enhancement",
        shortTitle = "1-Step",
        badgeLabel = "GOOD",
        baseStageHours = 3.5,
        defaultSku = CeramicSku.STANDARD_1YR,
    ),
    BETTER_TWO_STEP(
        title = "2-Step Paint Correction",
        shortTitle = "2-Step",
        badgeLabel = "BETTER",
        baseStageHours = 6.5,
        defaultSku = CeramicSku.PRO_3YR,
    ),
    BEST_CERAMIC_PRO(
        title = "2-Step + 5-Yr Ceramic Coat",
        shortTitle = "Ceramic Pro",
        badgeLabel = "BEST",
        baseStageHours = 8.0,
        defaultSku = CeramicSku.FLAGSHIP_5YR,
    ),
}

@Serializable
enum class CeramicSku(
    val displayName: String,
    val warrantyYears: Int,
    val wholesaleCostUsd: Double,
) {
    NONE("No Ceramic Coating", 0, 0.0),
    STANDARD_1YR("SiO2 1-Yr Sealant", 1, 45.0),
    PRO_3YR("Pro 3-Yr Ceramic", 3, 110.0),
    FLAGSHIP_5YR("Flagship 5-Yr Dual-Layer", 5, 185.0),
}

@Serializable
enum class QuoteAddOn(
    val displayName: String,
    val priceUsd: Double,
) {
    WHEEL_CERAMIC("Wheel & Caliper Ceramic", 180.0),
    GLASS_COAT("Hydrophobic Glass Coat", 95.0),
    HEADLIGHT_RESTORE("Headlight Restoration", 120.0),
    ENGINE_BAY("Engine Bay Detail", 85.0),
    LEATHER_SHIELD("Interior Leather Shield", 150.0),
}

@Serializable
data class QuoteConfig(
    val tier: PackageTier = PackageTier.BETTER_TWO_STEP,
    val hourlyRateUsd: Double = 125.0,
    val correctionHoursOverride: Double? = null,
    val ceramicSku: CeramicSku = PackageTier.BETTER_TWO_STEP.defaultSku,
    val ceramicMarginPercent: Double = 65.0,
    val selectedAddOns: Set<QuoteAddOn> = emptySet(),
    val taxRatePercent: Double = 0.0,
    val discountUsd: Double = 0.0,
)

@Serializable
data class LaborRateMatrix(
    val sedanRateUsd: Double = 125.0,
    val suvRateUsd: Double = 140.0,
    val truckRateUsd: Double = 155.0,
) {
    fun rateFor(bodyStyle: VehicleBodyStyle): Double =
        when (bodyStyle) {
            VehicleBodyStyle.SEDAN -> sedanRateUsd
            VehicleBodyStyle.SUV -> suvRateUsd
            VehicleBodyStyle.TRUCK -> truckRateUsd
        }
}

data class QuoteBreakdown(
    val estimatedCorrectionHours: Double,
    val correctionLaborUsd: Double,
    val ceramicPackageUsd: Double,
    val ceramicCostUsd: Double,
    val addOnsUsd: Double,
    val discountUsd: Double,
    val subtotalUsd: Double,
    val taxUsd: Double,
    val totalUsd: Double,
    val estimatedProfitUsd: Double,
    val thinPanelWarningsCount: Int,
)

object PricingEngine {
    fun recommendCorrectionHours(
        inspection: VehicleInspection,
        tier: PackageTier,
    ): Double {
        val bodyMultiplier = when (inspection.bodyStyle) {
            VehicleBodyStyle.SEDAN -> 1.0
            VehicleBodyStyle.SUV -> 1.2
            VehicleBodyStyle.TRUCK -> 1.3
        }
        val stageScale = when (tier) {
            PackageTier.GOOD_ONE_STEP -> 0.55
            PackageTier.BETTER_TWO_STEP -> 1.0
            PackageTier.BEST_CERAMIC_PRO -> 1.15
        }
        val defectHours = inspection.defects.sumOf { pin ->
            (pin.type.defaultMinutes / 60.0) * pin.zone.correctionMinutesFactor * stageScale
        }
        val raw = (tier.baseStageHours * bodyMultiplier) + defectHours
        return ((raw * 4.0).roundToInt() / 4.0).coerceIn(1.5, 40.0)
    }

    fun calculateQuote(
        inspection: VehicleInspection,
        config: QuoteConfig = inspection.quoteConfig,
    ): QuoteBreakdown {
        val hours = (config.correctionHoursOverride ?: recommendCorrectionHours(inspection, config.tier))
            .coerceIn(0.5, 60.0)
        val safeRate = config.hourlyRateUsd.coerceIn(25.0, 500.0)
        val laborUsd = roundCurrency(hours * safeRate)

        val marginFraction = (config.ceramicMarginPercent.coerceIn(0.0, 90.0)) / 100.0
        val skuCost = config.ceramicSku.wholesaleCostUsd
        val ceramicRetail = if (skuCost <= 0.0) {
            0.0
        } else {
            val divisor = max(0.10, 1.0 - marginFraction)
            roundCurrency(skuCost / divisor)
        }

        val addOnsUsd = roundCurrency(config.selectedAddOns.sumOf { it.priceUsd })
        val gross = laborUsd + ceramicRetail + addOnsUsd
        val safeDiscount = config.discountUsd.coerceIn(0.0, gross)
        val subtotal = roundCurrency(max(0.0, gross - safeDiscount))
        val taxUsd = roundCurrency(subtotal * (config.taxRatePercent.coerceIn(0.0, 25.0) / 100.0))
        val total = roundCurrency(subtotal + taxUsd)
        val profit = roundCurrency(max(0.0, subtotal - skuCost))
        val thinCount = inspection.readings.values.count {
            PaintDepthMath.clearcoatStatus(it.depthMils) == ClearcoatStatus.THIN_ALERT
        }

        return QuoteBreakdown(
            estimatedCorrectionHours = hours,
            correctionLaborUsd = laborUsd,
            ceramicPackageUsd = ceramicRetail,
            ceramicCostUsd = skuCost,
            addOnsUsd = addOnsUsd,
            discountUsd = safeDiscount,
            subtotalUsd = subtotal,
            taxUsd = taxUsd,
            totalUsd = total,
            estimatedProfitUsd = profit,
            thinPanelWarningsCount = thinCount,
        )
    }

    private fun roundCurrency(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun formatUsd(amount: Double): String = String.format(java.util.Locale.US, "$%,.2f", amount)
}
