package com.northfield.glossmark.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ExportSanitizer {
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCsvCell(raw: String): String {
        val trimmedStart = raw.trimStart { it == ' ' }
        val neutralized = if (trimmedStart.isNotEmpty() && trimmedStart.first() in FORMULA_PREFIXES) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun buildInspectionCsv(
        inspection: VehicleInspection,
        breakdown: QuoteBreakdown,
        unit: DepthUnit,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Section,Zone,Depth,ClearcoatStatus,DefectsCount,Notes,AmountUSD")
        sb.appendLine(
            listOf(
                "Vehicle",
                inspection.vehicleTitle,
                inspection.bodyStyle.displayName,
                inspection.clientName.ifBlank { "Walk-in" },
                inspection.defects.size.toString(),
                inspection.vinOrPlate,
                String.format(java.util.Locale.US, "%.2f", breakdown.totalUsd),
            ).joinToString(",") { sanitizeCsvCell(it) },
        )

        VehicleZone.entries.forEach { zone ->
            val reading = inspection.readings[zone]
            val defectsInZone = inspection.defects.filter { it.zone == zone }
            val defectSummary = defectsInZone.joinToString("; ") { pin ->
                val notePart = if (pin.note.isNotBlank()) " (${pin.note})" else ""
                "${pin.type.displayName}$notePart"
            }
            val status = PaintDepthMath.clearcoatStatus(reading?.depthMils).name
            val depthText = PaintDepthMath.formatDepth(reading?.depthMils, unit)
            val combinedNote = listOfNotNull(
                reading?.notes?.takeIf { it.isNotBlank() },
                defectSummary.takeIf { it.isNotBlank() },
            ).joinToString(" | ")
            sb.appendLine(
                listOf(
                    "Panel",
                    zone.displayName,
                    depthText,
                    status,
                    defectsInZone.size.toString(),
                    combinedNote,
                    "",
                ).joinToString(",") { sanitizeCsvCell(it) },
            )
        }

        sb.appendLine(
            listOf(
                "Quote",
                inspection.quoteConfig.tier.title,
                "${breakdown.estimatedCorrectionHours} hrs",
                inspection.quoteConfig.ceramicSku.displayName,
                inspection.quoteConfig.selectedAddOns.size.toString(),
                "Thin panels: ${breakdown.thinPanelWarningsCount}",
                String.format(java.util.Locale.US, "%.2f", breakdown.totalUsd),
            ).joinToString(",") { sanitizeCsvCell(it) },
        )
        return sb.toString()
    }

    fun buildPlainTextSummary(
        inspection: VehicleInspection,
        breakdown: QuoteBreakdown,
        unit: DepthUnit,
    ): String {
        val thinZones = inspection.thinZones()
        val addOnList = if (inspection.quoteConfig.selectedAddOns.isEmpty()) {
            "None"
        } else {
            inspection.quoteConfig.selectedAddOns.joinToString(", ") { it.displayName }
        }
        return buildString {
            appendLine("GlossMark Inspection & Quote")
            appendLine("Vehicle: ${inspection.vehicleTitle} (${inspection.bodyStyle.displayName})")
            if (inspection.clientName.isNotBlank()) {
                appendLine("Client: ${inspection.clientName}")
            }
            appendLine("Package: ${inspection.quoteConfig.tier.title} + ${inspection.quoteConfig.ceramicSku.displayName}")
            val rateText = PricingEngine.formatUsd(inspection.quoteConfig.hourlyRateUsd)
            appendLine("Est. Correction: ${breakdown.estimatedCorrectionHours} hrs @ $rateText/hr")
            appendLine("Lowest Paint Reading: ${PaintDepthMath.formatDepth(inspection.lowestReadingMils(), unit)}")
            if (thinZones.isNotEmpty()) {
                appendLine("Thin Clearcoat Caution (<3.0 mil): ${thinZones.joinToString { it.shortLabel }}")
            }
            appendLine("Defects Logged: ${inspection.defects.size}")
            appendLine("Add-Ons: $addOnList")
            appendLine("Total Estimate: ${PricingEngine.formatUsd(breakdown.totalUsd)}")
        }
    }
}

@Serializable
data class BackupEnvelope(
    val schemaVersion: Int = 1,
    val exportedEpochMs: Long,
    val inspections: List<VehicleInspection>,
)

object ExportImportCodec {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_RECORDS = 500
    const val MAX_DEFECTS_PER_RECORD = 250

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encodeBackup(inspections: List<VehicleInspection>, nowMs: Long = System.currentTimeMillis()): String {
        val bounded = inspections.take(MAX_IMPORT_RECORDS)
        return json.encodeToString(
            BackupEnvelope(
                schemaVersion = 1,
                exportedEpochMs = nowMs,
                inspections = bounded,
            ),
        )
    }

    fun decodeBackup(rawJson: String): Result<List<VehicleInspection>> = runCatching {
        val byteCount = rawJson.toByteArray(Charsets.UTF_8).size
        require(byteCount <= MAX_IMPORT_BYTES) {
            "Backup file exceeds ${MAX_IMPORT_BYTES / (1024 * 1024)} MB safety limit."
        }
        val envelope = json.decodeFromString<BackupEnvelope>(rawJson)
        require(envelope.inspections.size <= MAX_IMPORT_RECORDS) {
            "Backup contains more than $MAX_IMPORT_RECORDS inspection records."
        }
        envelope.inspections.map { item ->
            require(item.id.isNotBlank() && item.vehicleTitle.isNotBlank()) {
                "Invalid inspection record in backup."
            }
            item.copy(
                vehicleTitle = item.vehicleTitle.take(120),
                clientName = item.clientName.take(100),
                defects = item.defects.take(MAX_DEFECTS_PER_RECORD),
            )
        }
    }
}
