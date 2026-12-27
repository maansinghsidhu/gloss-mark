package com.northfield.glossmark.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.northfield.glossmark.BuildConfig
import com.northfield.glossmark.domain.AiWalkaroundAnalysis
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.domain.VehicleZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.min

@Serializable
internal data class GeminiDefectPayload(
    val damageTags: List<String> = emptyList(),
    val recommendedStage: String = "2-Step Correction",
    val estimatedHours: Double = 6.5,
    val clearcoatCaution: String = "",
    val customerCareNotes: String = "",
)

interface WalkaroundAiAnalyzer {
    suspend fun analyzePhotos(
        photoUris: List<Uri>,
        inspection: VehicleInspection,
        selectedZone: VehicleZone,
    ): AiWalkaroundAnalysis
}

class FirebaseWalkaroundAiAnalyzer(
    context: Context,
) : WalkaroundAiAnalyzer {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun analyzePhotos(
        photoUris: List<Uri>,
        inspection: VehicleInspection,
        selectedZone: VehicleZone,
    ): AiWalkaroundAnalysis =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val boundedUris = photoUris.take(MAX_PHOTOS)
            val bitmaps = boundedUris.mapNotNull { decodeDownsampledBitmap(it) }

            val firebaseReady = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
            if (!firebaseReady || bitmaps.isEmpty()) {
                return@withContext deterministicFallback(
                    photoCount = boundedUris.size,
                    inspection = inspection,
                    selectedZone = selectedZone,
                    nowMs = nowMs,
                    reason = if (!firebaseReady) {
                        "Offline Estimator Preview (Firebase AI offline/unprovisioned)"
                    } else {
                        "Offline Estimator Preview (No readable image attached)"
                    },
                )
            }

            runCatching {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = BuildConfig.GEMINI_MODEL,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                    },
                )
                val prompt = buildPrompt(inspection, selectedZone, bitmaps.size)
                val response = model.generateContent(
                    content {
                        bitmaps.forEach { image(it) }
                        text(prompt)
                    },
                )
                val rawJson = response.text.orEmpty().trim()
                val parsed = json.decodeFromString<GeminiDefectPayload>(rawJson)
                AiWalkaroundAnalysis(
                    damageTags = parsed.damageTags.ifEmpty { listOf("${selectedZone.shortLabel}: Swirl Marks") },
                    recommendedStage = parsed.recommendedStage.ifBlank { "2-Step Correction" },
                    estimatedHours = parsed.estimatedHours.coerceIn(1.5, 32.0),
                    clearcoatCaution = parsed.clearcoatCaution,
                    customerCareNotes = parsed.customerCareNotes,
                    sourceLabel = "Gemini 2.5 Flash (Firebase AI Logic)",
                    analyzedEpochMs = nowMs,
                )
            }.getOrElse {
                deterministicFallback(
                    photoCount = boundedUris.size,
                    inspection = inspection,
                    selectedZone = selectedZone,
                    nowMs = nowMs,
                    reason = "Offline Estimator Preview (Network fallback)",
                )
            }
        }

    private fun buildPrompt(
        inspection: VehicleInspection,
        selectedZone: VehicleZone,
        photoCount: Int,
    ): String {
        val lowestMils = inspection.lowestReadingMils()?.let { String.format(java.util.Locale.US, "%.1f mil", it) } ?: "unmeasured"
        return """
            You are an expert master automotive detailer and paint correction estimator analyzing $photoCount walkaround photos.
            Vehicle: ${inspection.vehicleTitle} (${inspection.bodyStyle.displayName}), focused panel: ${selectedZone.displayName}.
            Lowest recorded paint thickness: $lowestMils. Logged defect count: ${inspection.defects.size}.
            Return strict JSON with keys:
            - "damageTags": array of 2 to 5 concise defect labels (e.g., "Hood: Moderate Wash Swirls", "Bumper: Highway Rock Chips")
            - "recommendedStage": either "1-Step Enhancement" or "2-Step Correction"
            - "estimatedHours": number (e.g., 6.5)
            - "clearcoatCaution": short 1-sentence safety note on clearcoat polishing margin
            - "customerCareNotes": 1-2 sentence client-ready explanation of the recommended correction & ceramic maintenance
        """.trimIndent()
    }

    private fun decodeDownsampledBitmap(uri: Uri): Bitmap? =
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sampleSize = (maxDim / 1024).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = min(sampleSize, 8)
            }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()

    companion object {
        const val MAX_PHOTOS = 4

        fun deterministicFallback(
            photoCount: Int,
            inspection: VehicleInspection,
            selectedZone: VehicleZone,
            nowMs: Long = System.currentTimeMillis(),
            reason: String = "Offline Estimator Preview",
        ): AiWalkaroundAnalysis {
            val thinZones = inspection.thinZones()
            val hasSevereDefects = inspection.defects.any { it.type.defaultMinutes >= 18 } || inspection.defects.size >= 3
            val stage = if (hasSevereDefects) "2-Step Correction" else "1-Step Enhancement"
            val hours = if (hasSevereDefects) 6.5 else 3.5
            val tags = buildList {
                add("${selectedZone.shortLabel}: LED Swirl Inspection ($photoCount photo${if (photoCount == 1) "" else "s"})")
                if (inspection.defects.isEmpty()) {
                    add("Clearcoat Haze / Light Wash Marring")
                } else {
                    inspection.defects.take(3).forEach { add("${it.zone.shortLabel}: ${it.type.displayName}") }
                }
            }
            val caution = if (thinZones.isNotEmpty()) {
                "Caution: ${thinZones.joinToString { it.shortLabel }} measured below 3.0 mil (75 µm) — switch to fine finishing pad only."
            } else {
                "Verify at least 3 readings per panel before aggressive compounding."
            }
            val care = "Recommend $stage followed by SiO2 ceramic protection and pH-neutral two-bucket hand washes."
            return AiWalkaroundAnalysis(
                damageTags = tags,
                recommendedStage = stage,
                estimatedHours = hours,
                clearcoatCaution = caution,
                customerCareNotes = care,
                sourceLabel = reason,
                analyzedEpochMs = nowMs,
            )
        }
    }
}
