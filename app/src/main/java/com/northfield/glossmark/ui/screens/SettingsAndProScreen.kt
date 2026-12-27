package com.northfield.glossmark.ui.screens

import android.app.Activity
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.northfield.glossmark.BuildConfig
import com.northfield.glossmark.data.billing.ProPlanTier
import com.northfield.glossmark.data.local.ThemeMode
import com.northfield.glossmark.domain.DepthUnit
import com.northfield.glossmark.domain.LaborRateMatrix
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsAndProScreen(
    state: GlossMarkUiState,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onToggleDepthUnit: () -> Unit,
    onSaveShopProfile: (String, String, Double) -> Unit,
    onSaveLaborMatrix: (LaborRateMatrix) -> Unit,
    onPurchasePlan: (Activity, ProPlanTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onSetProPreview: (Boolean) -> Unit,
    onGoogleSignIn: (Activity) -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    val prefs = state.preferences
    val entitlement = state.entitlement
    val cloud = state.cloudAccount

    var shopName by remember(prefs.shopName) { mutableStateOf(prefs.shopName) }
    var techName by remember(prefs.techName) { mutableStateOf(prefs.techName) }
    var hourlyRateText by remember(prefs.defaultHourlyRateUsd) { mutableStateOf(prefs.defaultHourlyRateUsd.toInt().toString()) }
    var sedanRateText by remember(prefs.laborMatrix.sedanRateUsd) { mutableStateOf(prefs.laborMatrix.sedanRateUsd.toInt().toString()) }
    var suvRateText by remember(prefs.laborMatrix.suvRateUsd) { mutableStateOf(prefs.laborMatrix.suvRateUsd.toInt().toString()) }
    var truckRateText by remember(prefs.laborMatrix.truckRateUsd) { mutableStateOf(prefs.laborMatrix.truckRateUsd.toInt().toString()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Studio Settings & Pro") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button"),
                    ) {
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
            // GlossMark Pro Paywall (Google Play Billing v8)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.5.dp,
                    if (entitlement.isProUnlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = if (entitlement.isProUnlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (entitlement.isProUnlocked) "GlossMark Pro Active" else "Upgrade to GlossMark Pro",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("pro_status_heading"),
                        )
                    }
                    Text(
                        text = "Unlock Gemini 2.5 Flash walkaround photo defect classification, multi-device Firestore sync, branded PDF warranty certificates, and custom vehicle-class labor rate matrices.",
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
                        Surface(
                            onClick = {
                                if (activity != null) {
                                    onPurchasePlan(activity, offer.plan)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (offer.plan.isBestValue) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (offer.plan.isBestValue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            ),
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
                                        text = if (offer.plan.isBestValue) "${offer.plan.title} • BEST VALUE" else offer.plan.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (offer.plan.isBestValue) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    Text(
                                        text = offer.plan.billingPeriodLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = offer.formattedPrice,
                                    style = TabularMetricStyle,
                                    color = if (offer.plan.isBestValue) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("restore_purchases_button"),
                    ) {
                        Text("Restore Purchases")
                    }

                    if (BuildConfig.DEBUG) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                checked = prefs.proPreviewEnabled,
                                onCheckedChange = onSetProPreview,
                                modifier = Modifier.testTag("pro_preview_switch"),
                            )
                        }
                    }
                }
            }

            // Optional Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (cloud.isSignedIn) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !cloud.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(if (cloud.isSyncing) "Syncing..." else "Sync Now")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Sign Out")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    if (activity != null) onGoogleSignIn(activity)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("google_signin_sync_button"),
                            ) {
                                Text("Sign In with Google for Cloud Sync")
                            }
                        }
                    }
                }
            }

            // Appearance & Units
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Display & Micrometer Units", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_mode_${mode.name}"),
                            )
                        }
                        FilterChip(
                            selected = prefs.depthUnit == DepthUnit.MICRONS,
                            onClick = onToggleDepthUnit,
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
                        Switch(
                            checked = prefs.dynamicColor,
                            onCheckedChange = onSetDynamicColor,
                        )
                    }
                }
            }

            // Studio Profile & Pro Labor Rate Matrix
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                        onValueChange = { hourlyRateText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Default Hourly Rate ($/hr)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onSaveShopProfile(
                                shopName,
                                techName,
                                hourlyRateText.toDoubleOrNull() ?: 125.0,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Save Studio Profile")
                    }

                    if (entitlement.isProUnlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = sedanRateText,
                                onValueChange = { sedanRateText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Sedan $") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = suvRateText,
                                onValueChange = { suvRateText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("SUV $") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = truckRateText,
                                onValueChange = { truckRateText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Truck $") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveLaborMatrix(
                                    LaborRateMatrix(
                                        sedanRateUsd = sedanRateText.toDoubleOrNull() ?: 125.0,
                                        suvRateUsd = suvRateText.toDoubleOrNull() ?: 140.0,
                                        truckRateUsd = truckRateText.toDoubleOrNull() ?: 155.0,
                                    ),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("Save Pro Labor Rate Matrix")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
