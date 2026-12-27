package com.northfield.glossmark.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.northfield.glossmark.domain.CeramicSku
import com.northfield.glossmark.domain.PackageTier
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.PricingEngine
import com.northfield.glossmark.domain.QuoteAddOn
import com.northfield.glossmark.domain.QuoteBreakdown
import com.northfield.glossmark.domain.QuoteConfig
import com.northfield.glossmark.ui.GlossMarkAction
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.components.SignaturePadCanvas
import com.northfield.glossmark.ui.theme.TabularMetricStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuoteBuilderScreen(
    state: GlossMarkUiState,
    onBack: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    onBuildPlainText: () -> String,
    onCreateCsvUri: suspend () -> Uri,
    onCreatePdfUri: suspend () -> Uri,
    onAction: (GlossMarkAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val inspection = state.activeInspection
    val config = inspection.quoteConfig
    val breakdown = state.quoteBreakdown
    val isPro = state.entitlement.isProUnlocked
    var showPdfSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Ceramic & Correction Quote") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("quote_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to diagram")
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
            Text("Protection & Correction Tier", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PackageTier.entries.forEach { tier ->
                    FilterChip(
                        selected = config.tier == tier,
                        onClick = { onAction(GlossMarkAction.SelectTier(tier)) },
                        label = { Text("${tier.badgeLabel}: ${tier.shortTitle}") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quote_tier_${tier.name}"),
                    )
                }
            }

            CeramicSkuCard(config = config, onAction = onAction)

            LaborSteppersCard(config = config, breakdown = breakdown, onAction = onAction)

            Text("High-Margin Add-Ons", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuoteAddOn.entries.forEach { addOn ->
                    FilterChip(
                        selected = addOn in config.selectedAddOns,
                        onClick = { onAction(GlossMarkAction.ToggleAddOn(addOn)) },
                        label = { Text("${addOn.displayName} (+${PricingEngine.formatUsd(addOn.priceUsd)})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("addon_${addOn.name}"),
                    )
                }
            }

            QuoteBreakdownCard(config = config, breakdown = breakdown)

            FreeExportButtonsRow(
                vehicleTitle = inspection.vehicleTitle,
                onBuildPlainText = onBuildPlainText,
                onOpenCsvPreview = { onAction(GlossMarkAction.OpenCsvPreview) },
                onShowMessage = { onAction(GlossMarkAction.ShowMessage(it)) },
            )

            ProPdfCertificateCard(
                isPro = isPro,
                onClick = { if (isPro) showPdfSheet = true else onOpenProUpgrade() },
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    state.csvPreviewText?.let { csvText ->
        CsvPreviewDialog(
            csvText = csvText,
            onDismiss = { onAction(GlossMarkAction.CloseCsvPreview) },
            onShareCsv = {
                scope.launch {
                    val uri = onCreateCsvUri()
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Share CSV Report")) }
                        .onFailure { onAction(GlossMarkAction.ShowMessage("CSV saved to exports cache.")) }
                    onAction(GlossMarkAction.CloseCsvPreview)
                }
            },
        )
    }

    if (showPdfSheet) {
        PdfPreviewBottomSheet(
            state = state,
            onDismiss = { showPdfSheet = false },
            onAction = onAction,
            onSharePdf = {
                scope.launch {
                    val pdfUri = onCreatePdfUri()
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, pdfUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Share Branded PDF Certificate")) }
                        .onFailure { onAction(GlossMarkAction.ShowMessage("Branded PDF certificate generated.")) }
                    showPdfSheet = false
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CeramicSkuCard(
    config: QuoteConfig,
    onAction: (GlossMarkAction) -> Unit,
) {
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
            Text("Ceramic Coating SKU", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CeramicSku.entries.forEach { sku ->
                    FilterChip(
                        selected = config.ceramicSku == sku,
                        onClick = { onAction(GlossMarkAction.UpdateSku(sku)) },
                        label = { Text(sku.displayName) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sku_${sku.name}"),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SKU Margin Target", style = MaterialTheme.typography.bodyMedium)
                Text("${config.ceramicMarginPercent.roundToInt()}%", style = TabularMetricStyle)
            }
            Slider(
                value = config.ceramicMarginPercent.toFloat(),
                onValueChange = { onAction(GlossMarkAction.UpdateCeramicMargin(it.toDouble())) },
                valueRange = 20f..85f,
            )
        }
    }
}

@Composable
private fun LaborSteppersCard(
    config: QuoteConfig,
    breakdown: QuoteBreakdown,
    onAction: (GlossMarkAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StepperRow(
                label = "Shop Hourly Rate",
                valueText = PricingEngine.formatUsd(config.hourlyRateUsd) + "/hr",
                onMinus = { onAction(GlossMarkAction.UpdateHourlyRate(config.hourlyRateUsd - 5.0)) },
                onPlus = { onAction(GlossMarkAction.UpdateHourlyRate(config.hourlyRateUsd + 5.0)) },
                minusTag = "rate_minus_button",
                plusTag = "rate_plus_button",
            )
            StepperRow(
                label = "Correction Hours",
                valueText = "${breakdown.estimatedCorrectionHours} hrs",
                onMinus = {
                    onAction(GlossMarkAction.UpdateHoursOverride((breakdown.estimatedCorrectionHours - 0.5).coerceAtLeast(1.0)))
                },
                onPlus = {
                    onAction(GlossMarkAction.UpdateHoursOverride((breakdown.estimatedCorrectionHours + 0.5).coerceAtMost(40.0)))
                },
                minusTag = "hours_minus_button",
                plusTag = "hours_plus_button",
            )
        }
    }
}

@Composable
private fun QuoteBreakdownCard(
    config: QuoteConfig,
    breakdown: QuoteBreakdown,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryLine(
                "Correction Labor (${breakdown.estimatedCorrectionHours}h)",
                PricingEngine.formatUsd(breakdown.correctionLaborUsd),
            )
            SummaryLine("Ceramic Package (${config.ceramicSku.displayName})", PricingEngine.formatUsd(breakdown.ceramicPackageUsd))
            SummaryLine("Add-Ons (${config.selectedAddOns.size})", PricingEngine.formatUsd(breakdown.addOnsUsd))
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Customer Total", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = PricingEngine.formatUsd(breakdown.totalUsd),
                    style = TabularMetricStyle.copy(
                        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                        color = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("quote_total_text"),
                )
            }
            SummaryLine("Est. Gross Profit (excl. SKU cost)", PricingEngine.formatUsd(breakdown.estimatedProfitUsd))
        }
    }
}

@Composable
private fun FreeExportButtonsRow(
    vehicleTitle: String,
    onBuildPlainText: () -> String,
    onOpenCsvPreview: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    Text("Client Share & Inspection Export (Free)", style = MaterialTheme.typography.titleMedium)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "GlossMark Quote: $vehicleTitle")
                    putExtra(Intent.EXTRA_TEXT, onBuildPlainText())
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Inspection Quote")) }
                    .onFailure { onShowMessage("Quote summary ready.") }
            },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("share_text_summary_button"),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(" Text Quote", modifier = Modifier.padding(start = 6.dp))
        }
        OutlinedButton(
            onClick = onOpenCsvPreview,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("export_csv_button"),
        ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(" CSV Report", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun ProPdfCertificateCard(
    isPro: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Branded PDF Certificate & Comparison", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (!isPro) {
                    Icon(Icons.Default.Lock, contentDescription = "Pro feature locked", tint = MaterialTheme.colorScheme.secondary)
                }
            }
            Text(
                text = "Generates a shop-branded PDF condition report, 16-zone clearcoat log, and customer signature.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_pdf_preview_button"),
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Text(
                    text = if (isPro) "Preview & Sign PDF Certificate" else "Unlock Pro for Branded PDFs",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CsvPreviewDialog(
    csvText: String,
    onDismiss: () -> Unit,
    onShareCsv: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CSV Inspection Export") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Sanitized RFC-4180 CSV ready for shop records:", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = csvText,
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    modifier = Modifier.testTag("csv_preview_content"),
                )
            }
        },
        confirmButton = {
            Button(onClick = onShareCsv, modifier = Modifier.testTag("share_csv_confirm_button")) {
                Text("Share CSV")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun PdfPreviewBottomSheet(
    state: GlossMarkUiState,
    onDismiss: () -> Unit,
    onAction: (GlossMarkAction) -> Unit,
    onSharePdf: () -> Unit,
) {
    val inspection = state.activeInspection
    val config = inspection.quoteConfig
    val breakdown = state.quoteBreakdown
    val lowestDepth = PaintDepthMath.formatDepth(inspection.lowestReadingMils(), state.preferences.depthUnit)
    val totalStr = PricingEngine.formatUsd(breakdown.totalUsd)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("pdf_preview_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${state.preferences.shopName} — Certificate",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Vehicle: ${inspection.vehicleTitle} (${inspection.bodyStyle.displayName})",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                "Package: ${config.tier.title} + ${config.ceramicSku.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("Lowest Clearcoat: $lowestDepth • Total: $totalStr", style = TabularMetricStyle)
                            Text(
                                "Before / After Plan: ${inspection.defects.size} pins for ${breakdown.estimatedCorrectionHours}h.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    SignaturePadCanvas(
                        strokes = state.signatureStrokes,
                        onAddStroke = { onAction(GlossMarkAction.AddSignatureStroke(it)) },
                        onClear = { onAction(GlossMarkAction.ClearSignature) },
                    )

                    Button(
                        onClick = onSharePdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("generate_pdf_button"),
                    ) {
                        Text("Generate & Share PDF Certificate")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusTag: String,
    plusTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = TabularMetricStyle)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(onClick = onMinus, modifier = Modifier.size(48.dp).testTag(minusTag)) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }
            FilledTonalIconButton(onClick = onPlus, modifier = Modifier.size(48.dp).testTag(plusTag)) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, amount: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = amount, style = TabularMetricStyle)
    }
}
