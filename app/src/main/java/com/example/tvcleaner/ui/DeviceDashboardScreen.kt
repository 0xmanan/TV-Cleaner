package com.example.tvcleaner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.model.DeviceInfo
import com.example.tvcleaner.core.model.PackageItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDashboardScreen(
    deviceInfo: DeviceInfo,
    packages: List<PackageItem>,
    onDisconnect: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TV Dashboard (${deviceInfo.model})") },
                actions = {
                    TextButton(onClick = onDisconnect) {
                        Text("Disconnect")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Connected Endpoint: ${deviceInfo.endpoint}", style = MaterialTheme.typography.titleSmall)
                    Text("Manufacturer: ${deviceInfo.manufacturer}", style = MaterialTheme.typography.bodyMedium)
                    Text("Android SDK: ${deviceInfo.sdk}", style = MaterialTheme.typography.bodyMedium)
                    Text("Firmware: ${deviceInfo.firmware}", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text("Read-Only Package Inventory (${packages.size} packages):", style = MaterialTheme.typography.titleMedium)

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(packages) { pkg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pkg.label, style = MaterialTheme.typography.titleSmall)
                                Text(pkg.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            }
                            Surface(
                                color = when (pkg.recommendation) {
                                    com.example.tvcleaner.core.model.PackageAction.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
                                    com.example.tvcleaner.core.model.PackageAction.DISABLE -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = pkg.recommendation.name,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
