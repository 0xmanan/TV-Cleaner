package com.example.tvcleaner.feature.launcher

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
    onInstallLauncher: (LauncherDescriptor) -> Unit,
    onInstallApkUri: (Uri) -> Unit,
    onLaunchOnTv: (String) -> Unit,
    onSetDefaultHome: (String) -> Unit,
    onEnableHomeKeyInterceptor: (String, String) -> Unit,
    onOpenTvSettings: (String) -> Unit,
    onRestoreStockLauncher: (String, String) -> Unit
) {
    var showAdvancedRecovery by remember { mutableStateOf(false) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onInstallApkUri(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Universal Launcher Manager") },
                actions = {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh Status")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active Home Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Current Active HOME Owner", style = MaterialTheme.typography.labelSmall)
                        Text(activeHome, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            // Vendor Restriction Alert
            if (vendorRestriction != VendorRestriction.NONE) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("TV Hardware Profile: ${vendorRestriction.name}", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "Your TV firmware restricts direct default HOME overrides. Use the Guided TV Settings buttons below to authorize your launcher on TV.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Status or Progress
            if (operationStatus != null) {
                item {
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
            }

            // Custom Local APK Picker Option
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sideload Custom APK File", style = MaterialTheme.typography.titleSmall)
                            Text("Pick any launcher APK from phone storage to install over ADB", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { apkPickerLauncher.launch("application/vnd.android.package-archive") }) {
                            Text("Pick APK")
                        }
                    }
                }
            }

            // Guided TV Settings Section
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Guided TV Settings Navigation & Key Interceptor", style = MaterialTheme.typography.titleSmall)
                        Text("Launch settings directly on your TV or enable Home button redirection:", style = MaterialTheme.typography.bodySmall)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onEnableHomeKeyInterceptor("com.gathin.tvhome", "com.gathin.tvhome/.HomeKeyService") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Enable Home Key Fix")
                            }
                            OutlinedButton(
                                onClick = { onOpenTvSettings("android.settings.HOME_SETTINGS") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("TV Home Settings")
                            }
                        }
                    }
                }
            }

            // Marketplace Gallery Title
            item {
                Text("Launcher Marketplace Gallery", style = MaterialTheme.typography.titleMedium)
            }

            // Marketplace Items
            items(LauncherMarketplaceRepository.SUPPORTED_LAUNCHERS) { descriptor ->
                val installedApp = installedLaunchers.find { it.packageName == descriptor.packageName }
                val isInstalled = installedApp != null
                val isActiveHome = activeHome.contains(descriptor.packageName)

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(descriptor.name, style = MaterialTheme.typography.titleMedium)
                                Text("v${descriptor.version} • ${descriptor.packageName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }
                            if (isActiveHome) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text("ACTIVE HOME", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                                }
                            } else if (isInstalled) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text("INSTALLED", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Text(descriptor.description, style = MaterialTheme.typography.bodyMedium)

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(descriptor.capabilities) { cap ->
                                SuggestionChip(onClick = {}, label = { Text(cap, style = MaterialTheme.typography.labelSmall) })
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (descriptor.bundledAssetFileName != null) {
                                Button(
                                    onClick = { onInstallLauncher(descriptor) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isInstalled) "Reinstall" else "Install")
                                }
                            }

                            if (isInstalled) {
                                OutlinedButton(
                                    onClick = { onLaunchOnTv(descriptor.homeActivity) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Open on TV")
                                }
                                Button(
                                    onClick = { onSetDefaultHome(descriptor.homeActivity) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Set Default")
                                }
                            }
                        }
                    }
                }
            }

            // Advanced Recovery Section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showAdvancedRecovery = !showAdvancedRecovery },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showAdvancedRecovery) "Hide Emergency Recovery" else "Emergency Recovery Options")
                }

                if (showAdvancedRecovery) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Emergency Launcher Recovery", style = MaterialTheme.typography.titleSmall)
                            Text("Restore stock TV launcher in case of issues:", style = MaterialTheme.typography.bodySmall)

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
}
