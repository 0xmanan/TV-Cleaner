package com.example.tvcleaner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.data.db.DeviceSnapshotEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecoveryScreen(
    currentEndpoint: String,
    snapshots: List<DeviceSnapshotEntity>,
    operationStatus: String?,
    onCreateManualBackup: () -> Unit = {},
    onRollback: (String, String) -> Unit,
    onExportBackup: (DeviceSnapshotEntity) -> String,
    onImportBackup: (String) -> Unit
) {
    var backupJsonExported by remember { mutableStateOf<String?>(null) }
    var importJsonText by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Backup & Recovery") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateManualBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Create Snapshot")
                }

                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import Backup JSON")
                }
            }

            if (operationStatus != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = operationStatus,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (backupJsonExported != null) {
                AlertDialog(
                    onDismissRequest = { backupJsonExported = null },
                    title = { Text("Exported Backup JSON") },
                    text = {
                        OutlinedTextField(
                            value = backupJsonExported ?: "",
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { backupJsonExported = null }) {
                            Text("Close")
                        }
                    }
                )
            }

            if (showImportDialog) {
                AlertDialog(
                    onDismissRequest = { showImportDialog = false },
                    title = { Text("Paste Backup JSON") },
                    text = {
                        OutlinedTextField(
                            value = importJsonText,
                            onValueChange = { importJsonText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            placeholder = { Text("Paste JSON snapshot backup string here...") }
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                onImportBackup(importJsonText)
                                showImportDialog = false
                                importJsonText = ""
                            }
                        ) {
                            Text("Import")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showImportDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Text("Device Snapshots History (${snapshots.size}):", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(snapshots) { snapshot ->
                    val dateStr = remember(snapshot.timestamp) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(snapshot.timestamp))
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Snapshot ID: ${snapshot.snapshotId.take(8)}...", style = MaterialTheme.typography.titleSmall)
                            Text("Device ID: ${snapshot.deviceId}", style = MaterialTheme.typography.bodySmall)
                            Text("Created: $dateStr", style = MaterialTheme.typography.bodySmall)
                            Text("Package Count: ${snapshot.packageCount}", style = MaterialTheme.typography.bodySmall)

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRollback(snapshot.snapshotId, currentEndpoint) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Rollback")
                                }

                                OutlinedButton(
                                    onClick = { backupJsonExported = onExportBackup(snapshot) }
                                ) {
                                    Text("Export JSON")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
