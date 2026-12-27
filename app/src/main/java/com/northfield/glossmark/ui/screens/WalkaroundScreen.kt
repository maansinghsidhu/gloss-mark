package com.northfield.glossmark.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.glossmark.domain.DefectType
import com.northfield.glossmark.domain.PaintDepthMath
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.components.FloatingPackageRail
import com.northfield.glossmark.ui.components.MicrometerScrubber
import com.northfield.glossmark.ui.components.VehicleSilhouetteCanvas
import com.northfield.glossmark.ui.components.defectPinColor
import com.northfield.glossmark.ui.theme.TabularMetricStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalkaroundScreen(
    state: GlossMarkUiState,
    onSelectZone: (com.northfield.glossmark.domain.VehicleZone, Float, Float) -> Unit,
    onSetPinDropMode: (DefectType?) -> Unit,
    onAddPinToSelectedZone: (DefectType) -> Unit,
    onRemovePin: (String) -> Unit,
    onDepthChanged: (Double) -> Unit,
    onToggleDepthUnit: () -> Unit,
    onSelectTier: (com.northfield.glossmark.domain.PackageTier) -> Unit,
    onUpdateVehicleMetadata: (String, VehicleBodyStyle, String, String) -> Unit,
    onOpenQuote: () -> Unit,
    onOpenAiInspector: () -> Unit,
    onOpenCameraInspect: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showVehicleEditor by remember { mutableStateOf(false) }
    var selectedDefectType by remember { mutableStateOf(DefectType.SWIRL) }
    val inspection = state.activeInspection
    val selectedZone = state.selectedZone
    val selectedReading = inspection.readings[selectedZone]
    val zonePins = inspection.defects.filter { it.zone == selectedZone }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            StudioTopBar(
                vehicleTitle = inspection.vehicleTitle,
                bodyStyle = inspection.bodyStyle,
                isPro = state.entitlement.isProUnlocked,
                onEditVehicle = { showVehicleEditor = true },
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
            )
        },
        bottomBar = {
            FloatingPackageRail(
                selectedTier = inspection.quoteConfig.tier,
                breakdown = state.quoteBreakdown,
                onSelectTier = onSelectTier,
                onOpenQuote = onOpenQuote,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact KPI Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    label = "Lowest Paint",
                    value = PaintDepthMath.formatDepth(inspection.lowestReadingMils(), state.preferences.depthUnit),
                    isAlert = state.quoteBreakdown.thinPanelWarningsCount > 0,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Defect Pins",
                    value = "${inspection.defects.size}",
                    isAlert = false,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Est. Labor",
                    value = "${state.quoteBreakdown.estimatedCorrectionHours}h",
                    isAlert = false,
                    modifier = Modifier.weight(1f),
                )
            }

            // Body Style Switcher + AI / CameraX Actions
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VehicleBodyStyle.entries.forEach { style ->
                    FilterChip(
                        selected = inspection.bodyStyle == style,
                        onClick = {
                            onUpdateVehicleMetadata(
                                inspection.vehicleTitle,
                                style,
                                inspection.clientName,
                                inspection.vinOrPlate,
                            )
                        },
                        label = { Text(style.displayName) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("body_style_${style.name}"),
                    )
                }
                OutlinedButton(
                    onClick = onOpenAiInspector,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_ai_inspector_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" AI Scan", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = onOpenCameraInspect,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_camera_inspect_button"),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Torch Cam", modifier = Modifier.padding(start = 4.dp))
                }
            }

            // Interactive 16-Zone Top-Down Vehicle Silhouette Canvas
            VehicleSilhouetteCanvas(
                bodyStyle = inspection.bodyStyle,
                selectedZone = selectedZone,
                readings = inspection.readings,
                defects = inspection.defects,
                depthUnit = state.preferences.depthUnit,
                pinDropType = state.pinDropType,
                onZoneTapped = onSelectZone,
            )

            // Pin Drop Palette & 1-Tap Pin Logger
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Zone: ${selectedZone.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = state.pinDropType != null,
                            onClick = {
                                onSetPinDropMode(if (state.pinDropType == null) selectedDefectType else null)
                            },
                            label = {
                                Text(if (state.pinDropType != null) "Tap-to-Drop ON" else "Tap-to-Select")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("toggle_pin_drop_mode"),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DefectType.entries.forEach { defect ->
                            FilterChip(
                                selected = selectedDefectType == defect,
                                onClick = {
                                    selectedDefectType = defect
                                    if (state.pinDropType != null) {
                                        onSetPinDropMode(defect)
                                    }
                                },
                                label = { Text(defect.displayName) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("defect_type_${defect.name}"),
                            )
                        }
                    }

                    Button(
                        onClick = { onAddPinToSelectedZone(selectedDefectType) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_pin_selected_zone"),
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                        Text(
                            text = "Drop ${selectedDefectType.displayName} Pin on ${selectedZone.shortLabel}",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            // Tactile Micrometer Slider with Clearcoat Haptics
            MicrometerScrubber(
                zoneLabel = selectedZone.displayName,
                depthMils = selectedReading?.depthMils,
                unit = state.preferences.depthUnit,
                onDepthChanged = onDepthChanged,
                onToggleUnit = onToggleDepthUnit,
            )

            // Logged Defects for Selected Zone
            if (zonePins.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${selectedZone.shortLabel} Logged Pins (${zonePins.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        zonePins.forEach { pin ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        color = defectPinColor(pin.type),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = pin.type.shortCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = pin.note.ifBlank { pin.type.displayName },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onRemovePin(pin.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("remove_pin_${pin.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove ${pin.type.displayName} pin",
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showVehicleEditor) {
        VehicleEditDialog(
            initialTitle = inspection.vehicleTitle,
            initialStyle = inspection.bodyStyle,
            initialClient = inspection.clientName,
            initialPlate = inspection.vinOrPlate,
            onDismiss = { showVehicleEditor = false },
            onSave = { title, style, client, plate ->
                onUpdateVehicleMetadata(title, style, client, plate)
                showVehicleEditor = false
            },
        )
    }
}

@Composable
private fun StudioTopBar(
    vehicleTitle: String,
    bodyStyle: VehicleBodyStyle,
    isPro: Boolean,
    onEditVehicle: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onEditVehicle,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("vehicle_header_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = vehicleTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${bodyStyle.displayName} • ${if (isPro) "PRO STUDIO" else "OFFLINE FREE"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPro) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit vehicle details",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("nav_history_button"),
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = "Open saved walkarounds")
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("nav_settings_button"),
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Open Studio Settings & Pro")
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isAlert) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAlert) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (isAlert) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = TabularMetricStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    color = if (isAlert) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleEditDialog(
    initialTitle: String,
    initialStyle: VehicleBodyStyle,
    initialClient: String,
    initialPlate: String,
    onDismiss: () -> Unit,
    onSave: (String, VehicleBodyStyle, String, String) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var style by remember { mutableStateOf(initialStyle) }
    var client by remember { mutableStateOf(initialClient) }
    var plate by remember { mutableStateOf(initialPlate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vehicle & Client Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Year / Make / Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text("Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it },
                    label = { Text("Plate / Last 6 VIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleBodyStyle.entries.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { style = option },
                            label = { Text(option.displayName) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, style, client, plate) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
