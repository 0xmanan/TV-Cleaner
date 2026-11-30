package com.example.tvcleaner.feature.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherManagementScreen(
    activeHome: String,
    installedLaunchers: List<LauncherApp>,
    vendorRestriction: VendorRestriction,
    handoverProgress: HandoverProgress?,
    operationStatus: String?,
    onRefresh: () -> Unit,
    onInstallCustomLauncher: (String) -> Unit,
    onSetDefaultHome: () -> Unit,
    onDisableStockLauncher: (String) -> Unit,
    onRestoreStockLauncher: (String, String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TV Launcher Manager") },
                actions = {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Active HOME Activity", style = MaterialTheme.typography.titleMedium)
                    Text(activeHome, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (vendorRestriction == VendorRestriction.NONE) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Vendor Restriction Status", style = MaterialTheme.typography.titleMedium)
                    Text(vendorRestriction.name, style = MaterialTheme.typography.bodyMedium)
                    if (vendorRestriction != VendorRestriction.NONE) {
                        Text("This TV manufacturer employs strict launcher blocking. Handover requires special circumvention.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (handoverProgress != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Handover Step ${handoverProgress.step}/${handoverProgress.totalSteps}: ${handoverProgress.message}")
                        LinearProgressIndicator(
                            progress = { handoverProgress.step.toFloat() / handoverProgress.totalSteps.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (operationStatus != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        text = operationStatus,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text("Installed Launchers", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(installedLaunchers) { launcher ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(launcher.label, style = MaterialTheme.typography.titleMedium)
                            Text(launcher.packageName, style = MaterialTheme.typography.bodySmall)

                            Spacer(modifier = Modifier.height(8.dp))

                            if (launcher.isStock) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onDisableStockLauncher(launcher.packageName) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Disable Stock Launcher")
                                    }
                                    OutlinedButton(
                                        onClick = { onRestoreStockLauncher(launcher.packageName, "${launcher.packageName}/.MainActivity") }
                                    ) {
                                        Text("Restore")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onSetDefaultHome,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Set as Default HOME")
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onInstallCustomLauncher("/data/local/tmp/tvhome.apk") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Install Custom Launcher (TV Home)")
            }
        }
    }
}
