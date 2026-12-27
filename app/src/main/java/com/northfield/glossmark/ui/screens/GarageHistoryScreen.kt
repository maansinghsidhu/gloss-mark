package com.northfield.glossmark.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.glossmark.R
import com.northfield.glossmark.domain.PricingEngine
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.ui.GlossMarkAction
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageHistoryScreen(
    state: GlossMarkUiState,
    onBack: () -> Unit,
    onExportJsonBackup: () -> String,
    onAction: (GlossMarkAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showNewDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingDelete = pendingDeleteId?.let { id -> state.inspections.firstOrNull { it.id == id } }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(onExportJsonBackup().toByteArray(Charsets.UTF_8))
                }
                onAction(GlossMarkAction.ShowMessage("JSON backup exported."))
            }.onFailure {
                onAction(GlossMarkAction.ShowMessage("Unable to write backup file."))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                onAction(GlossMarkAction.ImportBackup(content))
            }.onFailure {
                onAction(GlossMarkAction.ShowMessage("Unable to read backup file."))
            }
        }
    }

    val filtered = remember(state.inspections, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            state.inspections
        } else {
            state.inspections.filter { it.vehicleTitle.lowercase().contains(q) || it.clientName.lowercase().contains(q) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("history_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewDialog = true }, modifier = Modifier.testTag("new_walkaround_fab")) {
                Icon(Icons.Default.Add, contentDescription = "New vehicle walkaround")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.history_search_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_field"),
            )

            BackupActionsRow(
                onExport = { exportLauncher.launch("glossmark-backup.json") },
                onImport = { importLauncher.launch(arrayOf("application/json")) },
            )

            if (filtered.isEmpty()) {
                EmptyHistoryCard()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.id }) { item ->
                        WalkaroundHistoryCard(
                            item = item,
                            isActive = item.id == state.activeInspection.id,
                            onSelect = {
                                onAction(GlossMarkAction.SelectWalkaround(item.id))
                                onBack()
                            },
                            onDelete = { pendingDeleteId = item.id },
                        )
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        NewWalkaroundDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { title, style, client ->
                onAction(GlossMarkAction.CreateWalkaround(title, style, client))
                showNewDialog = false
                onBack()
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_desc, target.vehicleTitle)) },
            confirmButton = {
                Button(onClick = {
                    onAction(GlossMarkAction.DeleteWalkaround(target.id))
                    pendingDeleteId = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun BackupActionsRow(onExport: () -> Unit, onImport: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onExport,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("backup_export_button"),
        ) {
            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.history_export_json), modifier = Modifier.padding(start = 6.dp))
        }
        OutlinedButton(
            onClick = onImport,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("backup_import_button"),
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.history_import_json), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.history_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.history_empty_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WalkaroundHistoryCard(
    item: VehicleInspection,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val total = PricingEngine.calculateQuote(item).totalUsd
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.vehicleTitle, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${item.bodyStyle.displayName} • ${item.clientName.ifBlank { "Walk-In" }} • ${item.defects.size} pins",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(PricingEngine.formatUsd(total), style = TabularMetricStyle, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${item.vehicleTitle}")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewWalkaroundDialog(
    onDismiss: () -> Unit,
    onCreate: (String, VehicleBodyStyle, String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var client by rememberSaveable { mutableStateOf("") }
    var style by rememberSaveable { mutableStateOf(VehicleBodyStyle.SEDAN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.history_new_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.history_vehicle_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_walkaround_title_input"),
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.history_client_optional)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleBodyStyle.entries.forEach { opt ->
                        FilterChip(
                            selected = style == opt,
                            onClick = { style = opt },
                            label = { Text(opt.displayName) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, style, client) }, modifier = Modifier.testTag("confirm_new_walkaround_button")) {
                Text(stringResource(R.string.history_create_cta))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
