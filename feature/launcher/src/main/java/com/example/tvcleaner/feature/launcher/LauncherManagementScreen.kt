package com.example.tvcleaner.feature.launcher

import androidx.compose.foundation.layout.*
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
    onInstallCustomLauncher: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onDisableStockLauncher: (String) -> Unit,
    onRestoreStockLauncher: (String, String) -> Unit
) {
    var showAdvancedRecovery by remember { mutableStateOf(false) }
    val isTvHomeInstalled = installedLaunchers.any { it.packageName == "com.gathin.tvhome" }
    val isTvHomeDefault = activeHome.contains("com.gathin.tvhome")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TV Home Launcher Setup Wizard") },
                actions = {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh Status")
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
            // Active Home Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isTvHomeDefault) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Current Active HOME Owner", style = MaterialTheme.typography.labelSmall)
                    Text(activeHome, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isTvHomeDefault) "✓ TV Home is active as default HOME launcher" else "Default launcher is currently stock / system home",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isTvHomeDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (vendorRestriction != VendorRestriction.NONE) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Hardware Profile: ${vendorRestriction.name}", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "This TV model employs stock launcher retention. Follow the guided steps below to configure TV Home safely without disabling system services.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (handoverProgress != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Progress: ${handoverProgress.message}")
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = operationStatus,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text("Setup Steps", style = MaterialTheme.typography.titleMedium)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Step 1: Installation
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("1. Install TV Home Launcher", style = MaterialTheme.typography.titleSmall)
                            Text(if (isTvHomeInstalled) "Installed on TV" else "Bundled v3.6 APK in app assets", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onInstallCustomLauncher
                        ) {
                            Text(if (isTvHomeInstalled) "Reinstall" else "Install")
                        }
                    }

                    HorizontalDivider()

                    // Step 2: Set Default Home
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2. Configure Default HOME", style = MaterialTheme.typography.titleSmall)
                            Text("Sends 'cmd package set-home-activity com.gathin.tvhome/.MainActivity'", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onSetDefaultHome,
                            enabled = isTvHomeInstalled
                        ) {
                            Text("Set Default")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Emergency Recovery Option
            OutlinedButton(
                onClick = { showAdvancedRecovery = !showAdvancedRecovery },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showAdvancedRecovery) "Hide Recovery Options" else "Show Advanced Recovery Options")
            }

            if (showAdvancedRecovery) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Emergency Launcher Recovery", style = MaterialTheme.typography.titleSmall)
                        Text("If stock launcher was previously disabled or inaccessible, restore it here:", style = MaterialTheme.typography.bodySmall)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onRestoreStockLauncher("com.google.android.apps.tv.launcherx", "com.google.android.apps.tv.launcherx/com.google.android.apps.tv.launcherx.home.HomeActivity") },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Restore Google TV")
                            }
                            OutlinedButton(
                                onClick = { onRestoreStockLauncher("com.google.android.tv.launcher", "com.google.android.tv.launcher/.MainActivity") }
                            ) {
                                Text("Restore Android TV")
                            }
                        }
                    }
                }
            }
        }
    }
}
