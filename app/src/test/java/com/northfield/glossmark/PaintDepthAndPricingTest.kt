package com.northfield.glossmark

import com.northfield.glossmark.domain.CeramicSku
import com.northfield.glossmark.domain.ClearcoatStatus
import com.northfield.glossmark.domain.DefectPin
import com.northfield.glossmark.domain.DefectType
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.ExportImportCodec
import com.northfield.glossmark.domain.ExportSanitizer
import com.northfield.glossmark.domain.PackageTier
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.PanelReading
import com.northfield.glossmark.domain.PricingEngine
import com.northfield.glossmark.domain.QuoteAddOn
import com.northfield.glossmark.domain.QuoteConfig
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.domain.VehicleZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintDepthAndPricingTest {
    @Test
    fun allSixteenVehicleZonesExist() {
        assertEquals(16, VehicleZone.entries.size)
    }

    @Test
    fun paintDepthConversionsAndClearcoatThresholdsWork() {
        assertEquals(76, PaintDepthMath.milsToMicrons(3.0))
        assertEquals(3.0, PaintDepthMath.micronsToMils(76.2), 0.05)
        assertEquals(ClearcoatStatus.THIN_ALERT, PaintDepthMath.clearcoatStatus(2.9))
        assertEquals(ClearcoatStatus.MODERATE, PaintDepthMath.clearcoatStatus(3.0))
        assertEquals(ClearcoatStatus.HEALTHY, PaintDepthMath.clearcoatStatus(4.2))
        assertEquals(ClearcoatStatus.UNMEASURED, PaintDepthMath.clearcoatStatus(null))
        assertEquals("2.8 mil", PaintDepthMath.formatDepth(2.8, DepthUnit.MILS))
        assertEquals("102 µm", PaintDepthMath.formatDepth(4.0, DepthUnit.MICRONS))
    }

    @Test
    fun pricingEngineCalculatesLaborCeramicMarginAndAddOns() {
        val inspection = VehicleInspection(
            id = "test-1",
            vehicleTitle = "2024 BMW X5",
            bodyStyle = VehicleBodyStyle.SUV,
            readings = mapOf(
                VehicleZone.HOOD to PanelReading(VehicleZone.HOOD, 2.7),
            ),
            defects = listOf(
                DefectPin("p1", VehicleZone.HOOD, DefectType.RIDS),
                DefectPin("p2", VehicleZone.ROOF, DefectType.SWIRL),
            ),
            quoteConfig = QuoteConfig(
                tier = PackageTier.BEST_CERAMIC_PRO,
                hourlyRateUsd = 140.0,
                correctionHoursOverride = 8.0,
                ceramicSku = CeramicSku.FLAGSHIP_5YR,
                ceramicMarginPercent = 50.0,
                selectedAddOns = setOf(QuoteAddOn.WHEEL_CERAMIC, QuoteAddOn.GLASS_COAT),
                taxRatePercent = 10.0,
                discountUsd = 50.0,
            ),
        )

        val breakdown = PricingEngine.calculateQuote(inspection)
        // Labor = 8 * 140 = 1120
        assertEquals(1120.0, breakdown.correctionLaborUsd, 0.01)
        // Ceramic retail at 50% margin on $185 wholesale = $370
        assertEquals(370.0, breakdown.ceramicPackageUsd, 0.01)
        // AddOns = 180 + 95 = 275
        assertEquals(275.0, breakdown.addOnsUsd, 0.01)
        // Subtotal = 1120 + 370 + 275 - 50 = 1715
        assertEquals(1715.0, breakdown.subtotalUsd, 0.01)
        // Tax 10% = 171.50; Total = 1886.50
        assertEquals(1886.50, breakdown.totalUsd, 0.01)
        assertEquals(1, breakdown.thinPanelWarningsCount)
    }

    @Test
    fun csvSanitizerNeutralizesFormulaInjectionAndQuotesCommas() {
        assertEquals("'=cmd|' /C calc", ExportSanitizer.sanitizeCsvCell("=cmd|' /C calc"))
        assertEquals("'+SUM(A1:A2)", ExportSanitizer.sanitizeCsvCell("+SUM(A1:A2)"))
        assertEquals("'-1+1", ExportSanitizer.sanitizeCsvCell("-1+1"))
        assertEquals("'@IMPORTXML", ExportSanitizer.sanitizeCsvCell("@IMPORTXML"))
        assertEquals("\"'=1+1,test\"", ExportSanitizer.sanitizeCsvCell("=1+1,test"))
        assertEquals("Safe Note", ExportSanitizer.sanitizeCsvCell("Safe Note"))
    }

    @Test
    fun csvAndBackupCodecHandleRoundTripAndRejectOversizedPayloads() {
        val starter = VehicleInspection.starterWalkaround(1000L)
        val breakdown = PricingEngine.calculateQuote(starter)
        val csv = ExportSanitizer.buildInspectionCsv(starter, breakdown, DepthUnit.MILS)
        assertTrue(csv.contains("Hood"))
        assertTrue(csv.contains("2024 Porsche 911 Carrera"))

        val encoded = ExportImportCodec.encodeBackup(listOf(starter), 2000L)
        val decoded = ExportImportCodec.decodeBackup(encoded)
        assertTrue(decoded.isSuccess)
        assertEquals(1, decoded.getOrThrow().size)

        val giant = "x".repeat(ExportImportCodec.MAX_IMPORT_BYTES + 10)
        assertFalse(ExportImportCodec.decodeBackup(giant).isSuccess)
    }
}
