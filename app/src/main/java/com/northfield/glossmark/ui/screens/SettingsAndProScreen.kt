package com.northfield.glossmark.ui.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.northfield.glossmark.BuildConfig
import com.northfield.glossmark.data.billing.BillingProductOffer
import com.northfield.glossmark.data.billing.EntitlementState
import com.northfield.glossmark.data.cloud.CloudAccountState
import com.northfield.glossmark.data.local.StudioPreferences
import com.northfield.glossmark.data.local.ThemeMode
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.LaborRateMatrix
import com.northfield.glossmark.ui.GlossMarkAction
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndProScreen(
    state: GlossMarkUiState,
    onBack: () -> Unit,
    onAction: (GlossMarkAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalActivity.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Studio Settings & Pro") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProPaywallCard(
                entitlement = state.entitlement,
                proPreviewEnabled = state.preferences.proPreviewEnabled,
                onSelectOffer = { offer ->
                    if (activity != null) onAction(GlossMarkAction.LaunchPurchase(activity, offer.plan))
                },
                onRestore = { onAction(GlossMarkAction.RestorePurchases) },
                onTogglePreview = { onAction(GlossMarkAction.SetProPreview(it)) },
            )

            CloudSyncCard(
                cloud = state.cloudAccount,
                onSignIn = { if (activity != null) onAction(GlossMarkAction.SignInGoogle(activity)) },
                onSignOut = { onAction(GlossMarkAction.SignOutGoogle) },
                onSyncNow = { onAction(GlossMarkAction.SyncCloud) },
            )

            AppearanceSettingsCard(prefs = state.preferences, onAction = onAction)

            ShopProfileCard(
                prefs = state.preferences,
                isProUnlocked = state.entitlement.isProUnlocked,
                onAction = onAction,
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProPaywallCard(
    entitlement: EntitlementState,
    proPreviewEnabled: Boolean,
    onSelectOffer: (BillingProductOffer) -> Unit,
    onRestore: () -> Unit,
    onTogglePreview: (Boolean) -> Unit,
) {
    val borderColor = if (entitlement.isProUnlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val badgeTint = if (entitlement.isProUnlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = badgeTint)
                Text(
                    text = if (entitlement.isProUnlocked) "GlossMark Pro Active" else "Upgrade to GlossMark Pro",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("pro_status_heading"),
                )
            }
            Text(
                text = "Unlock Gemini 2.5 Flash defect analyzer, multi-device Firestore sync, branded PDFs, and labor matrices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (entitlement.isPendingPurchase) {
                Text(
                    text = "Pending Google Play confirmation...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            entitlement.offers.forEach { offer ->
                ProOfferRow(offer = offer, onClick = { onSelectOffer(offer) })
            }

            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("restore_purchases_button"),
            ) { Text("Restore Purchases") }

            if (BuildConfig.DEBUG) {
                Surface(
                    onClick = { onTogglePreview(!proPreviewEnabled) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("pro_preview_switch"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Debug / Offline Pro Preview", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Test Pro PDF certificates & labor matrix offline in debug builds",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = proPreviewEnabled,
                            onCheckedChange = null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProOfferRow(
    offer: BillingProductOffer,
    onClick: () -> Unit,
) {
    val best = offer.plan.isBestValue
    val container = if (best) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val borderCol = if (best) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val titleCol = if (best) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val priceCol = if (best) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("billing_plan_${offer.plan.productId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (best) "${offer.plan.title} • BEST VALUE" else offer.plan.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleCol,
                )
                Text(
                    text = offer.plan.billingPeriodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(text = offer.formattedPrice, style = TabularMetricStyle, color = priceCol)
        }
    }
}

@Composable
private fun CloudSyncCard(
    cloud: CloudAccountState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Optional Cloud Sync (${BuildConfig.FIRESTORE_DATABASE_ID})", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = if (cloud.isSignedIn) {
                    "Signed in as ${cloud.userEmail ?: cloud.userUid} • Tenant ${BuildConfig.FIREBASE_TENANT_ID}"
                } else {
                    "Local-first mode active. Sign in with Google only if you want multi-tablet cloud sync."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cloud.isSignedIn) {
                    Button(
                        onClick = onSyncNow,
                        enabled = !cloud.isSyncing,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text(if (cloud.isSyncing) "Syncing..." else "Sync Now") }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("Sign Out")
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("google_signin_sync_button"),
                    ) { Text("Sign In with Google for Cloud Sync") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsCard(
    prefs: StudioPreferences,
    onAction: (GlossMarkAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Display & Micrometer Units", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onAction(GlossMarkAction.SetThemeMode(mode)) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("theme_mode_${mode.name}"),
                    )
                }
                FilterChip(
                    selected = prefs.depthUnit == DepthUnit.MICRONS,
                    onClick = { onAction(GlossMarkAction.ToggleDepthUnit) },
                    label = { Text("Unit: ${prefs.depthUnit.shortLabel}") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = prefs.dynamicColor, onCheckedChange = { onAction(GlossMarkAction.SetDynamicColor(it)) })
            }
        }
    }
}

@Composable
private fun ShopProfileCard(
    prefs: StudioPreferences,
    isProUnlocked: Boolean,
    onAction: (GlossMarkAction) -> Unit,
) {
    var shopName by rememberSaveable(prefs.shopName) { mutableStateOf(prefs.shopName) }
    var techName by rememberSaveable(prefs.techName) { mutableStateOf(prefs.techName) }
    var hourlyRateText by rememberSaveable(prefs.defaultHourlyRateUsd) {
        mutableStateOf(prefs.defaultHourlyRateUsd.toInt().toString())
    }
    var sedanRateText by rememberSaveable(prefs.laborMatrix.sedanRateUsd) {
        mutableStateOf(prefs.laborMatrix.sedanRateUsd.toInt().toString())
    }
    var suvRateText by rememberSaveable(prefs.laborMatrix.suvRateUsd) {
        mutableStateOf(prefs.laborMatrix.suvRateUsd.toInt().toString())
    }
    var truckRateText by rememberSaveable(prefs.laborMatrix.truckRateUsd) {
        mutableStateOf(prefs.laborMatrix.truckRateUsd.toInt().toString())
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Shop Identity & Labor Matrix", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                label = { Text("Shop Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = techName,
                onValueChange = { techName = it },
                label = { Text("Technician Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = hourlyRateText,
                onValueChange = { hourlyRateText = it.filter(Char::isDigit) },
                label = { Text("Default Hourly Rate ($/hr)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onAction(GlossMarkAction.SaveShopProfile(shopName, techName, hourlyRateText.toDoubleOrNull() ?: 125.0)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Save Studio Profile") }

            if (isProUnlocked) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sedanRateText,
                        onValueChange = { sedanRateText = it.filter(Char::isDigit) },
                        label = { Text("Sedan $") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = suvRateText,
                        onValueChange = { suvRateText = it.filter(Char::isDigit) },
                        label = { Text("SUV $") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = truckRateText,
                        onValueChange = { truckRateText = it.filter(Char::isDigit) },
                        label = { Text("Truck $") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedButton(
                    onClick = {
                        onAction(
                            GlossMarkAction.SaveLaborMatrix(
                                LaborRateMatrix(
                                    sedanRateUsd = sedanRateText.toDoubleOrNull() ?: 125.0,
                                    suvRateUsd = suvRateText.toDoubleOrNull() ?: 140.0,
                                    truckRateUsd = truckRateText.toDoubleOrNull() ?: 155.0,
                                ),
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Save Pro Labor Rate Matrix") }
            }
        }
    }
}
