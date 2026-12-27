package com.northfield.glossmark.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.northfield.glossmark.data.local.StudioPreferences
import com.northfield.glossmark.domain.ClearcoatStatus
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.PricingEngine
import com.northfield.glossmark.domain.QuoteBreakdown
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.domain.VehicleZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SignatureStroke(
    val points: List<Pair<Float, Float>>,
)

object PdfCertificateGenerator {
    suspend fun generateCertificatePdf(
        context: Context,
        inspection: VehicleInspection,
        breakdown: QuoteBreakdown,
        preferences: StudioPreferences,
        signatureStrokes: List<SignatureStroke>,
    ): android.net.Uri =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = inspection.vehicleTitle
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .ifBlank { "vehicle" }
            val outFile = File(exportDir, "glossmark-certificate-$safeName.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            drawCertificate(page.canvas, inspection, breakdown, preferences, signatureStrokes)
            document.finishPage(page)

            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
            document.close()

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
        }

    suspend fun writeCsvToCacheAndGetUri(
        context: Context,
        fileName: String,
        csvContent: String,
    ): android.net.Uri =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, fileName)
            outFile.writeText(csvContent, Charsets.UTF_8)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
        }

    private fun drawCertificate(
        canvas: Canvas,
        inspection: VehicleInspection,
        breakdown: QuoteBreakdown,
        preferences: StudioPreferences,
        signatureStrokes: List<SignatureStroke>,
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#0C0E12") }
        canvas.drawRect(0f, 0f, 595f, 118f, bgPaint)

        val accentPaint = Paint().apply { color = Color.parseColor("#00C2FF") }
        canvas.drawRect(0f, 114f, 595f, 118f, accentPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A5B0C4")
            textSize = 11f
        }
        canvas.drawText(preferences.shopName, 36f, 44f, headerPaint)
        canvas.drawText("VEHICLE CONDITION & CERAMIC WARRANTY CERTIFICATE", 36f, 66f, subHeaderPaint)
        val dateText = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        canvas.drawText("Issued $dateText • Technician: ${preferences.techName}", 36f, 88f, subHeaderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111622")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B3445")
            textSize = 10.5f
        }
        val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C43414")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D5DCE6")
            strokeWidth = 1f
        }

        var y = 148f
        canvas.drawText("VEHICLE & CLIENT", 36f, y, labelPaint)
        y += 18f
        val plateText = inspection.vinOrPlate.ifBlank { "N/A" }
        canvas.drawText(
            "Vehicle: ${inspection.vehicleTitle} (${inspection.bodyStyle.displayName}) | Plate/VIN: $plateText",
            36f,
            y,
            bodyPaint,
        )
        y += 16f
        canvas.drawText("Client: ${inspection.clientName.ifBlank { "Walk-In Owner" }}", 36f, y, bodyPaint)

        y += 26f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 20f
        canvas.drawText("16-ZONE PAINT THICKNESS & DEFECT LOG", 36f, y, labelPaint)
        y += 18f

        VehicleZone.entries.chunked(2).forEach { pair ->
            pair.forEachIndexed { idx, zone ->
                val x = if (idx == 0) 36f else 305f
                val reading = inspection.readings[zone]
                val defects = inspection.defects.count { it.zone == zone }
                val depthStr = PaintDepthMath.formatDepth(reading?.depthMils, preferences.depthUnit)
                val status = PaintDepthMath.clearcoatStatus(reading?.depthMils)
                val textPaint = if (status == ClearcoatStatus.THIN_ALERT) warnPaint else bodyPaint
                val suffix = if (status == ClearcoatStatus.THIN_ALERT) " [THIN]" else ""
                canvas.drawText("${zone.shortLabel}: $depthStr ($defects pins)$suffix", x, y, textPaint)
            }
            y += 16f
        }

        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f
        canvas.drawText("CORRECTION PACKAGE & ESTIMATE", 36f, y, labelPaint)
        y += 18f
        canvas.drawText(
            "Tier: ${inspection.quoteConfig.tier.title} (${breakdown.estimatedCorrectionHours} hrs)",
            36f,
            y,
            bodyPaint,
        )
        y += 16f
        val sku = inspection.quoteConfig.ceramicSku
        canvas.drawText(
            "Protection: ${sku.displayName} (${sku.warrantyYears}-Yr Warranty)",
            36f,
            y,
            bodyPaint,
        )
        y += 16f
        canvas.drawText(
            "Total Estimate: ${PricingEngine.formatUsd(breakdown.totalUsd)}",
            36f,
            y,
            labelPaint,
        )

        y += 28f
        canvas.drawText("CUSTOMER AUTHORIZATION & SIGNATURE", 36f, y, labelPaint)
        y += 12f
        val boxBorder = Paint().apply {
            color = Color.parseColor("#B6C0D0")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRect(36f, y, 310f, y + 72f, boxBorder)
        drawSignatureStrokes(canvas, y, signatureStrokes, bodyPaint)
    }

    private fun drawSignatureStrokes(
        canvas: Canvas,
        boxTopY: Float,
        signatureStrokes: List<SignatureStroke>,
        bodyPaint: Paint,
    ) {
        if (signatureStrokes.isEmpty()) {
            canvas.drawText("Signed electronically / in bay", 48f, boxTopY + 40f, bodyPaint)
            return
        }
        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F131A")
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        signatureStrokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val path = Path()
                path.moveTo(36f + stroke.points.first().first * 274f, boxTopY + stroke.points.first().second * 72f)
                stroke.points.drop(1).forEach { pt ->
                    path.lineTo(36f + pt.first * 274f, boxTopY + pt.second * 72f)
                }
                canvas.drawPath(path, sigPaint)
            }
        }
    }
}
