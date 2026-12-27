package com.northfield.glossmark.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.glossmark.BuildConfig
import com.northfield.glossmark.data.local.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object BillingProducts {
    const val PRO_MONTHLY = "glossmark_pro_monthly"
    const val PRO_YEARLY = "glossmark_pro_yearly"
    const val PRO_LIFETIME = "glossmark_pro_lifetime"

    val SUBS_IDS = listOf(PRO_MONTHLY, PRO_YEARLY)
    val INAPP_IDS = listOf(PRO_LIFETIME)
}

enum class ProPlanTier(
    val productId: String,
    val title: String,
    val fallbackPrice: String,
    val billingPeriodLabel: String,
    val isSubscription: Boolean,
    val isBestValue: Boolean = false,
) {
    MONTHLY(
        productId = BillingProducts.PRO_MONTHLY,
        title = "Pro Monthly",
        fallbackPrice = "$4.99",
        billingPeriodLabel = "/ month",
        isSubscription = true,
    ),
    YEARLY(
        productId = BillingProducts.PRO_YEARLY,
        title = "Pro Annual",
        fallbackPrice = "$34.99",
        billingPeriodLabel = "/ year",
        isSubscription = true,
        isBestValue = true,
    ),
    LIFETIME(
        productId = BillingProducts.PRO_LIFETIME,
        title = "Lifetime Studio",
        fallbackPrice = "$59.99",
        billingPeriodLabel = "one-time",
        isSubscription = false,
    ),
}

data class BillingProductOffer(
    val plan: ProPlanTier,
    val formattedPrice: String,
    val isLiveStoreProduct: Boolean,
)

data class EntitlementState(
    val isProUnlocked: Boolean = false,
    val isBillingConnected: Boolean = false,
    val isPendingPurchase: Boolean = false,
    val isPreviewOverride: Boolean = false,
    val activeProductId: String? = null,
    val statusMessage: String? = null,
    val offers: List<BillingProductOffer> = ProPlanTier.entries.map {
        BillingProductOffer(it, it.fallbackPrice, isLiveStoreProduct = false)
    },
)

interface BillingRepository {
    val entitlementState: StateFlow<EntitlementState>

    fun startConnection()

    fun onResumeReconcile()

    fun launchPurchase(
        activity: Activity,
        plan: ProPlanTier,
    )

    fun restorePurchases()

    fun setDebugPreviewOverride(enabled: Boolean)

    fun clearStatusMessage()
}

class PlayBillingRepository(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
) : BillingRepository {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _entitlementState = MutableStateFlow(EntitlementState())
    override val entitlementState: StateFlow<EntitlementState> = _entitlementState.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var liveProOwned = false
    private var previewOverride = false

    @Volatile
    private var hasLocalPreviewMutation = false

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handlePurchasesList(purchases.orEmpty(), fromRestore = false)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _entitlementState.update { it.copy(statusMessage = "Purchase cancelled.") }
            }
            else -> {
                _entitlementState.update {
                    it.copy(statusMessage = "Play Billing unavailable (${billingResult.debugMessage}).")
                }
            }
        }
    }

    private val billingClient: BillingClient by lazy {
        val pendingParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .enablePrepaidPlans()
            .build()
        BillingClient.newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(pendingParams)
            .enableAutoServiceReconnection()
            .build()
    }

    init {
        scope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                if (!hasLocalPreviewMutation) {
                    previewOverride = BuildConfig.DEBUG && prefs.proPreviewEnabled
                    recomputeEntitlement()
                }
            }
        }
    }

    override fun startConnection() {
        runCatching {
            if (billingClient.isReady) {
                queryCatalogAndPurchases()
                return
            }
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ready = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _entitlementState.update { it.copy(isBillingConnected = ready) }
                        if (ready) {
                            queryCatalogAndPurchases()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _entitlementState.update { it.copy(isBillingConnected = false) }
                    }
                },
            )
        }.onFailure {
            _entitlementState.update { it.copy(isBillingConnected = false) }
        }
    }

    override fun onResumeReconcile() {
        if (runCatching { billingClient.isReady }.getOrDefault(false)) {
            queryActivePurchases(fromRestore = false)
        } else {
            startConnection()
        }
    }

    override fun launchPurchase(
        activity: Activity,
        plan: ProPlanTier,
    ) {
        val details = productDetailsMap[plan.productId]
        if (!runCatching { billingClient.isReady }.getOrDefault(false) || details == null) {
            _entitlementState.update {
                it.copy(
                    statusMessage = "Google Play billing is currently unavailable. Check Play Store connection and try again.",
                )
            }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (plan.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken == null) {
                _entitlementState.update {
                    it.copy(statusMessage = "Subscription offer unavailable right now.")
                }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _entitlementState.update {
                it.copy(statusMessage = "Unable to open Google Play checkout (${result.responseCode}).")
            }
        }
    }

    override fun restorePurchases() {
        if (!runCatching { billingClient.isReady }.getOrDefault(false)) {
            _entitlementState.update {
                it.copy(statusMessage = "Play Store billing service is offline right now.")
            }
            startConnection()
            return
        }
        queryActivePurchases(fromRestore = true)
    }

    override fun setDebugPreviewOverride(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        hasLocalPreviewMutation = true
        previewOverride = enabled
        recomputeEntitlement()
        scope.launch {
            preferencesRepository.setProPreviewEnabled(enabled)
        }
    }

    override fun clearStatusMessage() {
        _entitlementState.update { it.copy(statusMessage = null) }
    }

    private fun queryCatalogAndPurchases() {
        queryProductsForType(BillingProducts.SUBS_IDS, BillingClient.ProductType.SUBS)
        queryProductsForType(BillingProducts.INAPP_IDS, BillingClient.ProductType.INAPP)
        queryActivePurchases(fromRestore = false)
    }

    private fun queryProductsForType(
        ids: List<String>,
        productType: String,
    ) {
        val productList = ids.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                queryProductDetailsResult.productDetailsList.forEach { detail ->
                    productDetailsMap[detail.productId] = detail
                }
                refreshOffers()
            }
        }
    }

    private fun queryActivePurchases(fromRestore: Boolean) {
        val allPurchases = mutableListOf<Purchase>()
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { subsResult, subsPurchases ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                allPurchases += subsPurchases
            }
            val inAppParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
            billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    allPurchases += inAppPurchases
                }
                handlePurchasesList(allPurchases, fromRestore = fromRestore)
            }
        }
    }

    private fun handlePurchasesList(
        purchases: List<Purchase>,
        fromRestore: Boolean,
    ) {
        val validProIds = ProPlanTier.entries.map { it.productId }.toSet()
        var foundPurchasedId: String? = null
        var hasPending = false

        purchases.forEach { purchase ->
            val matchingProduct = purchase.products.firstOrNull { it in validProIds }
            if (matchingProduct != null && purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                foundPurchasedId = matchingProduct
                acknowledgeIfNeeded(purchase)
            } else if (matchingProduct != null && purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                hasPending = true
            }
        }

        liveProOwned = foundPurchasedId != null
        _entitlementState.update {
            it.copy(
                isPendingPurchase = hasPending,
                activeProductId = foundPurchasedId,
                statusMessage = when {
                    hasPending -> "Purchase is pending Google Play confirmation."
                    fromRestore && liveProOwned -> "Pro entitlement restored from Google Play."
                    fromRestore && !liveProOwned -> "No active GlossMark Pro purchases found on this Google account."
                    else -> it.statusMessage
                },
            )
        }
        recomputeEntitlement()
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { }
        }
    }

    private fun refreshOffers() {
        val updatedOffers = ProPlanTier.entries.map { plan ->
            val detail = productDetailsMap[plan.productId]
            val priceText = if (detail == null) {
                plan.fallbackPrice
            } else if (plan.isSubscription) {
                detail.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.lastOrNull()
                    ?.formattedPrice
                    ?: plan.fallbackPrice
            } else {
                detail.oneTimePurchaseOfferDetails?.formattedPrice ?: plan.fallbackPrice
            }
            BillingProductOffer(
                plan = plan,
                formattedPrice = priceText,
                isLiveStoreProduct = detail != null,
            )
        }
        _entitlementState.update { it.copy(offers = updatedOffers) }
    }

    private fun recomputeEntitlement() {
        _entitlementState.update {
            it.copy(
                isProUnlocked = liveProOwned || previewOverride,
                isPreviewOverride = previewOverride && !liveProOwned,
            )
        }
    }
}
