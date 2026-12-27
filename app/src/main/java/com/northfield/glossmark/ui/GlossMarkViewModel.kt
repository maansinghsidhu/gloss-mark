package com.northfield.glossmark.ui

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.northfield.glossmark.BuildConfig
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
import com.northfield.glossmark.domain.QuoteConfig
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

sealed interface GlossMarkAction {
    data class SelectZone(val zone: VehicleZone, val normX: Float, val normY: Float) : GlossMarkAction
    data class SetPinDropMode(val type: DefectType?) : GlossMarkAction
    data class AddPin(
        val zone: VehicleZone? = null,
        val type: DefectType,
        val normX: Float = 0.5f,
        val normY: Float = 0.5f,
    ) : GlossMarkAction
    data class RemovePin(val pinId: String) : GlossMarkAction
    data class UpdateDepth(val depthMils: Double) : GlossMarkAction
    data object ToggleDepthUnit : GlossMarkAction
    data class SetThemeMode(val mode: ThemeMode) : GlossMarkAction
    data class SetDynamicColor(val enabled: Boolean) : GlossMarkAction
    data class UpdateVehicle(val title: String, val style: VehicleBodyStyle, val client: String, val plate: String) : GlossMarkAction
    data class SelectTier(val tier: PackageTier) : GlossMarkAction
    data class UpdateSku(val sku: CeramicSku) : GlossMarkAction
    data class UpdateHourlyRate(val rateUsd: Double) : GlossMarkAction
    data class UpdateHoursOverride(val hours: Double?) : GlossMarkAction
    data class UpdateCeramicMargin(val marginPercent: Double) : GlossMarkAction
    data class ToggleAddOn(val addOn: QuoteAddOn) : GlossMarkAction
    data class CreateWalkaround(val title: String, val style: VehicleBodyStyle, val client: String) : GlossMarkAction
    data class SelectWalkaround(val id: String) : GlossMarkAction
    data class DeleteWalkaround(val id: String) : GlossMarkAction
    data class SetPhotos(val uris: List<Uri>) : GlossMarkAction
    data class AddPhoto(val uri: Uri) : GlossMarkAction
    data object RunAiAnalysis : GlossMarkAction
    data class ApplyAiToQuote(val analysis: AiWalkaroundAnalysis) : GlossMarkAction
    data object OpenCsvPreview : GlossMarkAction
    data object CloseCsvPreview : GlossMarkAction
    data class AddSignatureStroke(val stroke: SignatureStroke) : GlossMarkAction
    data object ClearSignature : GlossMarkAction
    data class ImportBackup(val rawJson: String) : GlossMarkAction
    data class SaveShopProfile(val shopName: String, val techName: String, val hourlyRateUsd: Double) : GlossMarkAction
    data class SaveLaborMatrix(val matrix: LaborRateMatrix) : GlossMarkAction
    data class LaunchPurchase(val activity: Activity, val plan: ProPlanTier) : GlossMarkAction
    data object RestorePurchases : GlossMarkAction
    data class SetProPreview(val enabled: Boolean) : GlossMarkAction
    data class SignInGoogle(val activity: Activity) : GlossMarkAction
    data object SignOutGoogle : GlossMarkAction
    data object SyncCloud : GlossMarkAction
    data class ShowMessage(val message: String) : GlossMarkAction
    data object ClearStatusMessages : GlossMarkAction
}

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
    private val localEditsFlow = MutableStateFlow<Map<String, VehicleInspection>>(emptyMap())
    private val localActiveIdFlow = MutableStateFlow<String?>(null)
    private val localProPreviewFlow = MutableStateFlow<Boolean?>(null)

    private val _uiState = MutableStateFlow(GlossMarkUiState())
    val uiState: StateFlow<GlossMarkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { inspectionRepository.ensureStarterSeeded() }
        observeCombinedState()
    }

    private fun observeCombinedState() {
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
            val localOverlayFlow = combine(localEditsFlow, localActiveIdFlow, localProPreviewFlow, snackbarFlow) { a, b, c, d ->
                LocalOverlayTuple(a, b, c, d)
            }
            combine(baseFlow, uiAuxFlow, localOverlayFlow) { base, aux, overlay ->
                val mergedMap = LinkedHashMap<String, VehicleInspection>()
                base.inspections.forEach { mergedMap[it.id] = it }
                overlay.edits.forEach { (id, local) ->
                    val existing = mergedMap[id]
                    if (existing == null || local.updatedEpochMs >= existing.updatedEpochMs) {
                        mergedMap[id] = local
                    }
                }
                val list = mergedMap.values.toList().ifEmpty { listOf(VehicleInspection.starterWalkaround()) }
                val activeId = overlay.activeId ?: base.prefs.lastActiveInspectionId
                val active = list.firstOrNull { it.id == activeId } ?: list.first()
                val effectivePrefs = overlay.proPreview?.let { base.prefs.copy(proPreviewEnabled = it) } ?: base.prefs
                val effectiveEntitlement = when (overlay.proPreview) {
                    true -> base.entitlement.copy(isProUnlocked = true, isPreviewOverride = true)
                    false -> if (base.entitlement.activeProductId == null) {
                        base.entitlement.copy(isProUnlocked = false, isPreviewOverride = false)
                    } else {
                        base.entitlement
                    }
                    null -> base.entitlement
                }
                GlossMarkUiState(
                    isLoading = false,
                    inspections = list,
                    activeInspection = active,
                    selectedZone = base.zone,
                    pinDropType = aux.pinDrop,
                    quoteBreakdown = PricingEngine.calculateQuote(active),
                    preferences = effectivePrefs,
                    entitlement = effectiveEntitlement,
                    cloudAccount = base.cloud,
                    aiAnalyzing = aux.aiBusy,
                    capturedPhotoUris = aux.photos,
                    signatureStrokes = aux.strokes,
                    csvPreviewText = aux.csvPreview,
                    snackbarMessage = overlay.snackbar,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun onAction(action: GlossMarkAction) {
        if (handleWalkaroundAction(action)) return
        if (handleQuoteAction(action)) return
        handleAccountAndPrefsAction(action)
    }

    private fun handleWalkaroundAction(action: GlossMarkAction): Boolean {
        when (action) {
            is GlossMarkAction.SelectZone -> handleSelectZone(action)
            is GlossMarkAction.SetPinDropMode -> pinDropTypeFlow.value = action.type
            is GlossMarkAction.AddPin -> addDefectPin(action.zone ?: selectedZoneFlow.value, action.type, action.normX, action.normY)
            is GlossMarkAction.RemovePin -> removeDefectPin(action.pinId)
            is GlossMarkAction.UpdateDepth -> updateDepth(action.depthMils)
            is GlossMarkAction.UpdateVehicle -> updateVehicleMetadata(action)
            is GlossMarkAction.CreateWalkaround -> createWalkaround(action.title, action.style, action.client)
            is GlossMarkAction.SelectWalkaround -> selectWalkaround(action.id)
            is GlossMarkAction.DeleteWalkaround -> deleteWalkaround(action.id)
            is GlossMarkAction.SetPhotos -> capturedPhotosFlow.value = action.uris.take(4)
            is GlossMarkAction.AddPhoto -> capturedPhotosFlow.update { (it + action.uri).distinct().take(4) }
            GlossMarkAction.RunAiAnalysis -> runAiDefectAnalysis()
            is GlossMarkAction.ApplyAiToQuote -> applyAiToQuote(action.analysis)
            else -> return false
        }
        return true
    }

    private fun handleQuoteAction(action: GlossMarkAction): Boolean {
        when (action) {
            is GlossMarkAction.SelectTier -> updateQuoteConfig {
                it.copy(tier = action.tier, ceramicSku = action.tier.defaultSku, correctionHoursOverride = null)
            }
            is GlossMarkAction.UpdateSku -> updateQuoteConfig { it.copy(ceramicSku = action.sku) }
            is GlossMarkAction.UpdateHourlyRate -> updateQuoteConfig { it.copy(hourlyRateUsd = action.rateUsd.coerceIn(40.0, 400.0)) }
            is GlossMarkAction.UpdateHoursOverride -> updateQuoteConfig {
                it.copy(correctionHoursOverride = action.hours?.coerceIn(1.0, 45.0))
            }
            is GlossMarkAction.UpdateCeramicMargin -> updateQuoteConfig {
                it.copy(ceramicMarginPercent = action.marginPercent.coerceIn(10.0, 88.0))
            }
            is GlossMarkAction.ToggleAddOn -> updateQuoteConfig { config ->
                val next = config.selectedAddOns.toMutableSet().apply { if (!add(action.addOn)) remove(action.addOn) }
                config.copy(selectedAddOns = next)
            }
            GlossMarkAction.OpenCsvPreview -> openCsvPreview()
            GlossMarkAction.CloseCsvPreview -> csvPreviewFlow.value = null
            is GlossMarkAction.AddSignatureStroke -> signatureStrokesFlow.update { it + action.stroke }
            GlossMarkAction.ClearSignature -> signatureStrokesFlow.value = emptyList()
            else -> return false
        }
        return true
    }

    private fun handleAccountAndPrefsAction(action: GlossMarkAction) {
        when (action) {
            GlossMarkAction.ToggleDepthUnit -> toggleDepthUnit()
            is GlossMarkAction.SetThemeMode -> viewModelScope.launch { preferencesRepository.setThemeMode(action.mode) }
            is GlossMarkAction.SetDynamicColor -> viewModelScope.launch { preferencesRepository.setDynamicColor(action.enabled) }
            is GlossMarkAction.ImportBackup -> importBackupJson(action.rawJson)
            is GlossMarkAction.SaveShopProfile -> viewModelScope.launch {
                preferencesRepository.updateShopProfile(action.shopName, action.techName, action.hourlyRateUsd)
                snackbarFlow.value = "Studio profile saved."
            }
            is GlossMarkAction.SaveLaborMatrix -> viewModelScope.launch {
                preferencesRepository.updateLaborMatrix(action.matrix)
                snackbarFlow.value = "Pro labor matrix updated."
            }
            is GlossMarkAction.LaunchPurchase -> billingRepository.launchPurchase(action.activity, action.plan)
            GlossMarkAction.RestorePurchases -> billingRepository.restorePurchases()
            is GlossMarkAction.SetProPreview -> {
                if (!BuildConfig.DEBUG) return
                localProPreviewFlow.value = action.enabled
                billingRepository.setDebugPreviewOverride(action.enabled)
                _uiState.update { state ->
                    state.copy(
                        preferences = state.preferences.copy(proPreviewEnabled = action.enabled),
                        entitlement = state.entitlement.copy(isProUnlocked = action.enabled),
                    )
                }
            }
            is GlossMarkAction.SignInGoogle -> viewModelScope.launch { cloudSyncRepository.signInWithGoogle(action.activity) }
            GlossMarkAction.SignOutGoogle -> viewModelScope.launch { cloudSyncRepository.signOut() }
            GlossMarkAction.SyncCloud -> viewModelScope.launch { cloudSyncRepository.syncNow() }
            is GlossMarkAction.ShowMessage -> snackbarFlow.value = action.message
            GlossMarkAction.ClearStatusMessages -> {
                snackbarFlow.value = null
                billingRepository.clearStatusMessage()
                cloudSyncRepository.clearStatusMessage()
            }
            else -> Unit
        }
    }

    fun buildPlainTextSummary(): String {
        val state = _uiState.value
        return ExportSanitizer.buildPlainTextSummary(state.activeInspection, state.quoteBreakdown, state.preferences.depthUnit)
    }

    suspend fun createCsvShareUri(): Uri {
        val state = _uiState.value
        val csv = ExportSanitizer.buildInspectionCsv(state.activeInspection, state.quoteBreakdown, state.preferences.depthUnit)
        return PdfCertificateGenerator.writeCsvToCacheAndGetUri(appContext, "glossmark-inspection-${state.activeInspection.id}.csv", csv)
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

    fun exportBackupJson(): String = ExportImportCodec.encodeBackup(_uiState.value.inspections)

    private fun handleSelectZone(action: GlossMarkAction.SelectZone) {
        selectedZoneFlow.value = action.zone
        _uiState.update { it.copy(selectedZone = action.zone) }
        val dropType = pinDropTypeFlow.value ?: return
        addDefectPin(action.zone, dropType, action.normX, action.normY)
    }

    private fun addDefectPin(zone: VehicleZone, type: DefectType, normX: Float, normY: Float) {
        val current = _uiState.value.activeInspection
        val now = System.currentTimeMillis()
        val pin = DefectPin(
            id = "pin-${UUID.randomUUID().toString().take(8)}",
            zone = zone,
            type = type,
            normX = normX.coerceIn(0.12f, 0.88f),
            normY = normY.coerceIn(0.12f, 0.88f),
            timestampEpochMs = now,
        )
        persistActive(current.copy(defects = current.defects + pin, updatedEpochMs = now))
    }

    private fun removeDefectPin(pinId: String) {
        val current = _uiState.value.activeInspection
        persistActive(current.copy(defects = current.defects.filterNot { it.id == pinId }, updatedEpochMs = System.currentTimeMillis()))
    }

    private fun updateDepth(depthMils: Double) {
        val current = _uiState.value.activeInspection
        val zone = selectedZoneFlow.value
        val now = System.currentTimeMillis()
        val clamped = PaintDepthMath.clampMils(depthMils)
        val note = current.readings[zone]?.notes.orEmpty()
        val updated = current.readings.toMutableMap().apply { put(zone, PanelReading(zone, clamped, note, now)) }
        persistActive(current.copy(readings = updated, updatedEpochMs = now))
    }

    private fun toggleDepthUnit() {
        viewModelScope.launch {
            val next = if (_uiState.value.preferences.depthUnit == DepthUnit.MILS) DepthUnit.MICRONS else DepthUnit.MILS
            preferencesRepository.setDepthUnit(next)
        }
    }

    private fun updateVehicleMetadata(action: GlossMarkAction.UpdateVehicle) {
        val current = _uiState.value.activeInspection
        val rate = if (_uiState.value.entitlement.isProUnlocked) {
            _uiState.value.preferences.laborMatrix.rateFor(action.style)
        } else {
            current.quoteConfig.hourlyRateUsd
        }
        persistActive(
            current.copy(
                vehicleTitle = action.title.trim().ifBlank { current.vehicleTitle }.take(100),
                bodyStyle = action.style,
                clientName = action.client.trim().take(80),
                vinOrPlate = action.plate.trim().take(32),
                quoteConfig = current.quoteConfig.copy(hourlyRateUsd = rate),
                updatedEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private inline fun updateQuoteConfig(transform: (QuoteConfig) -> QuoteConfig) {
        val current = _uiState.value.activeInspection
        persistActive(current.copy(quoteConfig = transform(current.quoteConfig), updatedEpochMs = System.currentTimeMillis()))
    }

    private fun createWalkaround(title: String, style: VehicleBodyStyle, client: String) {
        val now = System.currentTimeMillis()
        val prefs = _uiState.value.preferences
        val rate = if (_uiState.value.entitlement.isProUnlocked) prefs.laborMatrix.rateFor(style) else prefs.defaultHourlyRateUsd
        val created = VehicleInspection(
            id = "walk-${UUID.randomUUID().toString().take(8)}",
            vehicleTitle = title.trim().ifBlank { "New ${style.displayName}" }.take(100),
            bodyStyle = style,
            clientName = client.trim().take(80),
            quoteConfig = _uiState.value.activeInspection.quoteConfig.copy(hourlyRateUsd = rate, correctionHoursOverride = null),
            updatedEpochMs = now,
            createdEpochMs = now,
        )
        persistActive(created)
    }

    private fun selectWalkaround(id: String) {
        localActiveIdFlow.value = id
        viewModelScope.launch {
            preferencesRepository.setLastActiveInspectionId(id)
            _uiState.value.inspections.firstOrNull { it.id == id }?.let {
                ShortcutSyncManager.updateLastOpenQuoteShortcut(appContext, it.id, it.vehicleTitle)
            }
        }
    }

    private fun deleteWalkaround(id: String) {
        localEditsFlow.update { it - id }
        viewModelScope.launch {
            inspectionRepository.deleteInspection(id)
            val remaining = _uiState.value.inspections.filterNot { it.id == id }
            if (remaining.isEmpty()) {
                val starter = inspectionRepository.ensureStarterSeeded()
                localActiveIdFlow.value = starter.id
                preferencesRepository.setLastActiveInspectionId(starter.id)
            } else if (_uiState.value.activeInspection.id == id) {
                localActiveIdFlow.value = remaining.first().id
                preferencesRepository.setLastActiveInspectionId(remaining.first().id)
            }
            snackbarFlow.value = "Removed walkaround from history."
        }
    }

    private fun runAiDefectAnalysis() {
        if (aiAnalyzingFlow.value) return
        val state = _uiState.value
        aiAnalyzingFlow.value = true
        viewModelScope.launch {
            val result = aiAnalyzer.analyzePhotos(state.capturedPhotoUris, state.activeInspection, state.selectedZone)
            val updated = state.activeInspection.copy(aiAnalysis = result, updatedEpochMs = System.currentTimeMillis())
            persistActive(updated)
            aiAnalyzingFlow.value = false
        }
    }

    private fun applyAiToQuote(analysis: AiWalkaroundAnalysis) {
        val tier = if (analysis.recommendedStage.contains("1-Step", ignoreCase = true)) {
            PackageTier.GOOD_ONE_STEP
        } else {
            PackageTier.BETTER_TWO_STEP
        }
        updateQuoteConfig {
            it.copy(tier = tier, ceramicSku = tier.defaultSku, correctionHoursOverride = analysis.estimatedHours)
        }
        snackbarFlow.value = "Applied ${tier.shortTitle} (${analysis.estimatedHours} hrs) from AI analysis."
    }

    private fun openCsvPreview() {
        val state = _uiState.value
        csvPreviewFlow.value = ExportSanitizer.buildInspectionCsv(
            state.activeInspection,
            state.quoteBreakdown,
            state.preferences.depthUnit,
        )
    }

    private fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            ExportImportCodec.decodeBackup(rawJson)
                .onSuccess { imported ->
                    localEditsFlow.update { current ->
                        current + imported.associateBy { it.id }
                    }
                    inspectionRepository.saveAll(imported)
                    imported.firstOrNull()?.let {
                        localActiveIdFlow.value = it.id
                        preferencesRepository.setLastActiveInspectionId(it.id)
                    }
                    snackbarFlow.value = "Imported ${imported.size} walkaround(s)."
                }
                .onFailure { snackbarFlow.value = it.message ?: "Backup import failed." }
        }
    }

    private fun persistActive(updated: VehicleInspection) {
        localEditsFlow.update { it + (updated.id to updated) }
        localActiveIdFlow.value = updated.id
        _uiState.update { state ->
            val updatedList = state.inspections.map { if (it.id == updated.id) updated else it }
                .let { list -> if (list.any { it.id == updated.id }) list else listOf(updated) + list }
            state.copy(
                inspections = updatedList,
                activeInspection = updated,
                quoteBreakdown = PricingEngine.calculateQuote(updated),
            )
        }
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

    private data class LocalOverlayTuple(
        val edits: Map<String, VehicleInspection>,
        val activeId: String?,
        val proPreview: Boolean?,
        val snackbar: String?,
    )

    class Factory(private val app: GlossMarkApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = GlossMarkViewModel(
            appContext = app,
            inspectionRepository = app.inspectionRepository,
            preferencesRepository = app.preferencesRepository,
            billingRepository = app.billingRepository,
            aiAnalyzer = app.aiAnalyzer,
            cloudSyncRepository = app.cloudSyncRepository,
        ) as T
    }
}
