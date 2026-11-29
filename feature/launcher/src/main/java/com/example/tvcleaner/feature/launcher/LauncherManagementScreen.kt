package com.example.tvcleaner.feature.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
    var showVendorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Launcher Management") },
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Active HOME Activity:", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = activeHome,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (vendorRestriction != VendorRestriction.NONE) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vendor Restriction Detected: ${vendorRestriction.name}", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { showVendorDialog = true }) {
                            Text("Details")
                        }
                    }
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

            if (handoverProgress != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${handoverProgress.state.name}: ${handoverProgress.message}", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onInstallCustomLauncher("/data/local/tmp/tvhome.apk") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("1. Install TV Home")
                }

                Button(
                    onClick = onSetDefaultHome,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("2. Set as Default")
                }
            }

            Text("Installed TV Launchers (${installedLaunchers.size}):", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(installedLaunchers) { launcher ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(launcher.label, style = MaterialTheme.typography.titleMedium)
                                    Text(launcher.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                                Surface(
                                    color = if (launcher.isActiveHome) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = if (launcher.isActiveHome) "ACTIVE HOME" else if (launcher.isStockLauncher) "STOCK" else "CUSTOM",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (launcher.isStockLauncher) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onDisableStockLauncher(launcher.packageName) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Disable Stock (Home Guard)")
                                    }

                                    OutlinedButton(
                                        onClick = { onRestoreStockLauncher(launcher.packageName, launcher.activityName) }
                                    ) {
                                        Text("Restore Stock")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVendorDialog) {
        AlertDialog(
            onDismissRequest = { showVendorDialog = false },
            title = { Text("Vendor Restriction Details") },
            text = {
                Text(
                    text = when (vendorRestriction) {
                        VendorRestriction.CVTE_BOARD -> "CVTE Board Detected: Keep stock launcher enabled until TV Home is set as default Home. Reboot once before disabling stock launcher."
                        VendorRestriction.TIVO_SPECIAL -> "TiVo Device Detected: Firmware refuses pm disable-user for core services. Use Home handover rules."
                        VendorRestriction.GOOGLE_TV_SETUPWRAITH -> "Google TV SetupWraith Detected: Ensure setupwraith does not own Wi-Fi settings before modifying."
                        VendorRestriction.TCL_PLACEHOLDER -> "TCL TV Detected: Placeholder launcher active. Ensure custom launcher is set before disabling."
                        else -> "No special vendor restrictions detected."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showVendorDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}
