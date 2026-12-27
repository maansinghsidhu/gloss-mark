package com.northfield.glossmark.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.northfield.glossmark.GlossMarkApplication
import com.northfield.glossmark.data.ai.WalkaroundAiAnalyzer
import com.northfield.glossmark.data.billing.BillingRepository
import com.northfield.glossmark.data.billing.EntitlementState
import com.northfield.glossmark.data.billing.ProPlanTier
import com.northfield.glossmark.data.cloud.CloudAccountState
import com.northfield.glossmark.data.cloud.CloudSyncRepository
import com.northfield.glossmark.data.export.PdfCertificateGenerator
import com.northfield.glossmark.data.export.SignatureStroke
import com.northfield.glossmark.data.local.InspectionRepository
import com.northfield.glossmark.data.local.PreferencesRepository
import com.northfield.glossmark.data.local.StudioPreferences
import com.northfield.glossmark.data.local.ThemeMode
import com.northfield.glossmark.domain.AiWalkaroundAnalysis
import com.northfield.glossmark.domain.CeramicSku
import com.northfield.glossmark.domain.DefectPin
import com.northfield.glossmark.domain.DefectType
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.ExportImportCodec
import com.northfield.glossmark.domain.ExportSanitizer
import com.northfield.glossmark.domain.LaborRateMatrix
import com.northfield.glossmark.domain.PackageTier
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.PanelReading
import com.northfield.glossmark.domain.PricingEngine
import com.northfield.glossmark.domain.QuoteAddOn
import com.northfield.glossmark.domain.QuoteBreakdown
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.domain.VehicleZone
import com.northfield.glossmark.shortcuts.ShortcutSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class GlossMarkUiState(
    val isLoading: Boolean = true,
    val inspections: List<VehicleInspection> = emptyList(),
    val activeInspection: VehicleInspection = VehicleInspection.starterWalkaround(),
    val selectedZone: VehicleZone = VehicleZone.HOOD,
    val pinDropType: DefectType? = null,
    val quoteBreakdown: QuoteBreakdown = PricingEngine.calculateQuote(VehicleInspection.starterWalkaround()),
    val preferences: StudioPreferences = StudioPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val cloudAccount: CloudAccountState = CloudAccountState(),
    val aiAnalyzing: Boolean = false,
    val capturedPhotoUris: List<Uri> = emptyList(),
    val signatureStrokes: List<SignatureStroke> = emptyList(),
    val csvPreviewText: String? = null,
    val snackbarMessage: String? = null,
)

class GlossMarkViewModel(
    private val appContext: Context,
    private val inspectionRepository: InspectionRepository,
    private val preferencesRepository: PreferencesRepository,
    private val billingRepository: BillingRepository,
    private val aiAnalyzer: WalkaroundAiAnalyzer,
    private val cloudSyncRepository: CloudSyncRepository,
) : ViewModel() {
    private val selectedZoneFlow = MutableStateFlow(VehicleZone.HOOD)
    private val pinDropTypeFlow = MutableStateFlow<DefectType?>(null)
    private val capturedPhotosFlow = MutableStateFlow<List<Uri>>(emptyList())
    private val aiAnalyzingFlow = MutableStateFlow(false)
    private val signatureStrokesFlow = MutableStateFlow<List<SignatureStroke>>(emptyList())
    private val csvPreviewFlow = MutableStateFlow<String?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(GlossMarkUiState())
    val uiState: StateFlow<GlossMarkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            inspectionRepository.ensureStarterSeeded()
        }

        viewModelScope.launch {
            val baseFlow = combine(
                inspectionRepository.inspections,
                preferencesRepository.preferencesFlow,
                billingRepository.entitlementState,
                cloudSyncRepository.accountState,
                selectedZoneFlow,
            ) { inspections, prefs, entitlement, cloud, zone ->
                BaseStateTuple(inspections, prefs, entitlement, cloud, zone)
            }
            val uiAuxFlow = combine(
                pinDropTypeFlow,
                capturedPhotosFlow,
                aiAnalyzingFlow,
                signatureStrokesFlow,
                csvPreviewFlow,
            ) { pinDrop, photos, aiBusy, strokes, csvPreview ->
                AuxStateTuple(pinDrop, photos, aiBusy, strokes, csvPreview)
            }
            combine(baseFlow, uiAuxFlow, snackbarFlow) { base, aux, snackbar ->
                val list = base.inspections.ifEmpty { listOf(VehicleInspection.starterWalkaround()) }
                val active = list.firstOrNull { it.id == base.prefs.lastActiveInspectionId } ?: list.first()
                GlossMarkUiState(
                    isLoading = false,
                    inspections = list,
                    activeInspection = active,
                    selectedZone = base.zone,
                    pinDropType = aux.pinDrop,
                    quoteBreakdown = PricingEngine.calculateQuote(active),
                    preferences = base.prefs,
                    entitlement = base.entitlement,
                    cloudAccount = base.cloud,
                    aiAnalyzing = aux.aiBusy,
                    capturedPhotoUris = aux.photos,
                    signatureStrokes = aux.strokes,
                    csvPreviewText = aux.csvPreview,
                    snackbarMessage = snackbar,
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun selectZoneAndMaybeDropPin(
        zone: VehicleZone,
        normX: Float,
        normY: Float,
    ) {
        selectedZoneFlow.value = zone
        val dropType = pinDropTypeFlow.value
        if (dropType != null) {
            addDefectPin(zone = zone, type = dropType, normX = normX, normY = normY, note = "")
        }
    }

    fun setPinDropMode(type: DefectType?) {
        pinDropTypeFlow.value = type
    }

    fun addDefectPin(
        zone: VehicleZone = selectedZoneFlow.value,
        type: DefectType,
        normX: Float = 0.5f,
        normY: Float = 0.5f,
        note: String = "",
    ) {
        val current = _uiState.value.activeInspection
        val now = System.currentTimeMillis()
        val newPin = DefectPin(
            id = "pin-${UUID.randomUUID().toString().take(8)}",
            zone = zone,
            type = type,
            normX = normX.coerceIn(0.12f, 0.88f),
            normY = normY.coerceIn(0.12f, 0.88f),
            note = note.trim().take(120),
            timestampEpochMs = now,
        )
        persistActive(current.copy(defects = current.defects + newPin, updatedEpochMs = now))
    }

    fun removeDefectPin(pinId: String) {
        val current = _uiState.value.activeInspection
        val now = System.currentTimeMillis()
        persistActive(current.copy(defects = current.defects.filterNot { it.id == pinId }, updatedEpochMs = now))
    }

    fun updateSelectedZoneDepth(depthMils: Double) {
        val current = _uiState.value.activeInspection
        val zone = selectedZoneFlow.value
        val now = System.currentTimeMillis()
        val clamped = PaintDepthMath.clampMils(depthMils)
        val existingNote = current.readings[zone]?.notes.orEmpty()
        val updatedReadings = current.readings.toMutableMap().apply {
            put(zone, PanelReading(zone = zone, depthMils = clamped, notes = existingNote, updatedEpochMs = now))
        }
        persistActive(current.copy(readings = updatedReadings, updatedEpochMs = now))
    }

    fun toggleDepthUnit() {
        viewModelScope.launch {
            val next = if (_uiState.value.preferences.depthUnit == DepthUnit.MILS) {
                DepthUnit.MICRONS
            } else {
                DepthUnit.MILS
            }
            preferencesRepository.setDepthUnit(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun updateVehicleMetadata(
        title: String,
        bodyStyle: VehicleBodyStyle,
        clientName: String,
        vinOrPlate: String,
    ) {
        val current = _uiState.value.activeInspection
        val now = System.currentTimeMillis()
        val matrixRate = if (_uiState.value.entitlement.isProUnlocked) {
            _uiState.value.preferences.laborMatrix.rateFor(bodyStyle)
        } else {
            current.quoteConfig.hourlyRateUsd
        }
        persistActive(
            current.copy(
                vehicleTitle = title.trim().ifBlank { current.vehicleTitle }.take(100),
                bodyStyle = bodyStyle,
                clientName = clientName.trim().take(80),
                vinOrPlate = vinOrPlate.trim().take(32),
                quoteConfig = current.quoteConfig.copy(hourlyRateUsd = matrixRate),
                updatedEpochMs = now,
            ),
        )
    }

    fun selectPackageTier(tier: PackageTier) {
        val current = _uiState.value.activeInspection
        val now = System.currentTimeMillis()
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(
                    tier = tier,
                    ceramicSku = tier.defaultSku,
                    correctionHoursOverride = null,
                ),
                updatedEpochMs = now,
            ),
        )
    }

    fun updateCeramicSku(sku: CeramicSku) {
        val current = _uiState.value.activeInspection
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(ceramicSku = sku),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun updateHourlyRate(rateUsd: Double) {
        val current = _uiState.value.activeInspection
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(hourlyRateUsd = rateUsd.coerceIn(40.0, 400.0)),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun updateCorrectionHoursOverride(hours: Double?) {
        val current = _uiState.value.activeInspection
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(correctionHoursOverride = hours?.coerceIn(1.0, 45.0)),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun updateCeramicMargin(marginPercent: Double) {
        val current = _uiState.value.activeInspection
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(ceramicMarginPercent = marginPercent.coerceIn(10.0, 88.0)),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun toggleAddOn(addOn: QuoteAddOn) {
        val current = _uiState.value.activeInspection
        val nextSet = current.quoteConfig.selectedAddOns.toMutableSet().apply {
            if (!add(addOn)) remove(addOn)
        }
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(selectedAddOns = nextSet),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    fun createWalkaround(
        vehicleTitle: String,
        bodyStyle: VehicleBodyStyle,
        clientName: String,
    ) {
        val now = System.currentTimeMillis()
        val prefs = _uiState.value.preferences
        val rate = if (_uiState.value.entitlement.isProUnlocked) {
            prefs.laborMatrix.rateFor(bodyStyle)
        } else {
            prefs.defaultHourlyRateUsd
        }
        val created = VehicleInspection(
            id = "walk-${UUID.randomUUID().toString().take(8)}",
            vehicleTitle = vehicleTitle.trim().ifBlank { "New ${bodyStyle.displayName}" }.take(100),
            bodyStyle = bodyStyle,
            clientName = clientName.trim().take(80),
            quoteConfig = _uiState.value.activeInspection.quoteConfig.copy(
                hourlyRateUsd = rate,
                correctionHoursOverride = null,
            ),
            updatedEpochMs = now,
            createdEpochMs = now,
        )
        viewModelScope.launch {
            inspectionRepository.saveInspection(created)
            preferencesRepository.setLastActiveInspectionId(created.id)
            ShortcutSyncManager.updateLastOpenQuoteShortcut(appContext, created.id, created.vehicleTitle)
        }
    }

    fun selectWalkaround(id: String) {
        viewModelScope.launch {
            preferencesRepository.setLastActiveInspectionId(id)
            _uiState.value.inspections.firstOrNull { it.id == id }?.let {
                ShortcutSyncManager.updateLastOpenQuoteShortcut(appContext, it.id, it.vehicleTitle)
            }
        }
    }

    fun deleteWalkaround(id: String) {
        viewModelScope.launch {
            inspectionRepository.deleteInspection(id)
            val remaining = _uiState.value.inspections.filterNot { it.id == id }
            if (remaining.isEmpty()) {
                val starter = inspectionRepository.ensureStarterSeeded()
                preferencesRepository.setLastActiveInspectionId(starter.id)
            } else if (_uiState.value.activeInspection.id == id) {
                preferencesRepository.setLastActiveInspectionId(remaining.first().id)
            }
            snackbarFlow.value = "Removed walkaround from history."
        }
    }

    fun setCapturedPhotos(uris: List<Uri>) {
        capturedPhotosFlow.value = uris.take(4)
    }

    fun addCapturedPhoto(uri: Uri) {
        capturedPhotosFlow.update { existing -> (existing + uri).distinct().take(4) }
    }

    fun runAiDefectAnalysis() {
        if (aiAnalyzingFlow.value) return
        val state = _uiState.value
        aiAnalyzingFlow.value = true
        viewModelScope.launch {
            val result = aiAnalyzer.analyzePhotos(
                photoUris = state.capturedPhotoUris,
                inspection = state.activeInspection,
                selectedZone = state.selectedZone,
            )
            val updated = state.activeInspection.copy(
                aiAnalysis = result,
                updatedEpochMs = System.currentTimeMillis(),
            )
            inspectionRepository.saveInspection(updated)
            aiAnalyzingFlow.value = false
        }
    }

    fun applyAiRecommendationToQuote(analysis: AiWalkaroundAnalysis) {
        val current = _uiState.value.activeInspection
        val tier = if (analysis.recommendedStage.contains("1-Step", ignoreCase = true)) {
            PackageTier.GOOD_ONE_STEP
        } else {
            PackageTier.BETTER_TWO_STEP
        }
        val now = System.currentTimeMillis()
        persistActive(
            current.copy(
                quoteConfig = current.quoteConfig.copy(
                    tier = tier,
                    ceramicSku = tier.defaultSku,
                    correctionHoursOverride = analysis.estimatedHours,
                ),
                updatedEpochMs = now,
            ),
        )
        snackbarFlow.value = "Applied ${tier.shortTitle} (${analysis.estimatedHours} hrs) from AI analysis."
    }

    fun buildPlainTextSummary(): String {
        val state = _uiState.value
        return ExportSanitizer.buildPlainTextSummary(
            inspection = state.activeInspection,
            breakdown = state.quoteBreakdown,
            unit = state.preferences.depthUnit,
        )
    }

    fun openCsvPreview() {
        val state = _uiState.value
        csvPreviewFlow.value = ExportSanitizer.buildInspectionCsv(
            inspection = state.activeInspection,
            breakdown = state.quoteBreakdown,
            unit = state.preferences.depthUnit,
        )
    }

    fun closeCsvPreview() {
        csvPreviewFlow.value = null
    }

    suspend fun createCsvShareUri(): Uri {
        val state = _uiState.value
        val csv = ExportSanitizer.buildInspectionCsv(
            inspection = state.activeInspection,
            breakdown = state.quoteBreakdown,
            unit = state.preferences.depthUnit,
        )
        return PdfCertificateGenerator.writeCsvToCacheAndGetUri(
            context = appContext,
            fileName = "glossmark-inspection-${state.activeInspection.id}.csv",
            csvContent = csv,
        )
    }

    suspend fun createPdfCertificateUri(): Uri {
        val state = _uiState.value
        return PdfCertificateGenerator.generateCertificatePdf(
            context = appContext,
            inspection = state.activeInspection,
            breakdown = state.quoteBreakdown,
            preferences = state.preferences,
            signatureStrokes = state.signatureStrokes,
        )
    }

    fun addSignatureStroke(stroke: SignatureStroke) {
        signatureStrokesFlow.update { it + stroke }
    }

    fun clearSignature() {
        signatureStrokesFlow.value = emptyList()
    }

    fun exportBackupJson(): String = ExportImportCodec.encodeBackup(_uiState.value.inspections)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            ExportImportCodec.decodeBackup(rawJson)
                .onSuccess { imported ->
                    inspectionRepository.saveAll(imported)
                    imported.firstOrNull()?.let {
                        preferencesRepository.setLastActiveInspectionId(it.id)
                    }
                    snackbarFlow.value = "Imported ${imported.size} walkaround(s)."
                }
                .onFailure { err ->
                    snackbarFlow.value = err.message ?: "Backup import failed."
                }
        }
    }

    fun updateShopProfile(
        shopName: String,
        techName: String,
        hourlyRateUsd: Double,
    ) {
        viewModelScope.launch {
            preferencesRepository.updateShopProfile(shopName, techName, hourlyRateUsd)
            snackbarFlow.value = "Studio profile saved."
        }
    }

    fun updateLaborMatrix(matrix: LaborRateMatrix) {
        viewModelScope.launch {
            preferencesRepository.updateLaborMatrix(matrix)
            snackbarFlow.value = "Pro labor matrix updated."
        }
    }

    fun launchPurchase(
        activity: Activity,
        plan: ProPlanTier,
    ) {
        billingRepository.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        billingRepository.restorePurchases()
    }

    fun setProPreview(enabled: Boolean) {
        billingRepository.setDebugPreviewOverride(enabled)
    }

    fun clearBillingStatus() {
        billingRepository.clearStatusMessage()
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch { cloudSyncRepository.signInWithGoogle(activity) }
    }

    fun signOut() {
        viewModelScope.launch { cloudSyncRepository.signOut() }
    }

    fun syncCloudNow() {
        viewModelScope.launch { cloudSyncRepository.syncNow() }
    }

    fun clearCloudStatus() {
        cloudSyncRepository.clearStatusMessage()
    }

    fun showMessage(msg: String) {
        snackbarFlow.value = msg
    }

    fun clearMessage() {
        snackbarFlow.value = null
    }

    private fun persistActive(updated: VehicleInspection) {
        viewModelScope.launch {
            inspectionRepository.saveInspection(updated)
            preferencesRepository.setLastActiveInspectionId(updated.id)
            ShortcutSyncManager.updateLastOpenQuoteShortcut(appContext, updated.id, updated.vehicleTitle)
        }
    }

    private data class BaseStateTuple(
        val inspections: List<VehicleInspection>,
        val prefs: StudioPreferences,
        val entitlement: EntitlementState,
        val cloud: CloudAccountState,
        val zone: VehicleZone,
    )

    private data class AuxStateTuple(
        val pinDrop: DefectType?,
        val photos: List<Uri>,
        val aiBusy: Boolean,
        val strokes: List<SignatureStroke>,
        val csvPreview: String?,
    )

    class Factory(private val app: GlossMarkApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GlossMarkViewModel(
                appContext = app,
                inspectionRepository = app.inspectionRepository,
                preferencesRepository = app.preferencesRepository,
                billingRepository = app.billingRepository,
                aiAnalyzer = app.aiAnalyzer,
                cloudSyncRepository = app.cloudSyncRepository,
            ) as T
    }
}
