package com.example.tvcleaner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.DiscoveredDevice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionScreen(
    connectionState: ConnectionState,
    discoveredDevices: List<DiscoveredDevice>,
    onConnect: (String) -> Unit,
    onOpenDiagnostics: () -> Unit = {}
) {
    var ipAddress by remember {
        mutableStateOf(
            if (discoveredDevices.isNotEmpty()) "${discoveredDevices.first().host}:${discoveredDevices.first().port}" else ""
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("TV Cleaner — Connect Controller") })
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Connect to your Android TV via Local Network ADB",
                    style = MaterialTheme.typography.titleMedium
                )

                if (discoveredDevices.isNotEmpty()) {
                    Text("Discovered Network TVs:", style = MaterialTheme.typography.titleSmall)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(discoveredDevices) { device ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        ipAddress = "${device.host}:${device.port}"
                                        onConnect("${device.host}:${device.port}")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(device.name, style = MaterialTheme.typography.bodyMedium)
                                    Text("${device.host}:${device.port}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = ipAddress,
                    onValueChange = { ipAddress = it },
                    label = { Text("TV IP Address & Port (e.g. 192.168.1.50:5555)") },
                    placeholder = { Text("192.168.1.x:5555") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Button(
                    onClick = { onConnect(ipAddress) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = ipAddress.isNotBlank() && connectionState !is ConnectionState.Connecting
                ) {
                    if (connectionState is ConnectionState.Connecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Connect to Television")
                    }
                }

                OutlinedButton(
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Connection Diagnostics & Shell Console")
                }

                if (connectionState is ConnectionState.Error) {
                    Text(
                        text = "Error: ${connectionState.message}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Instructions for TV Setup:", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("1. On TV, go to Settings > System > About > Build (click 7 times).", style = MaterialTheme.typography.bodySmall)
                        Text("2. Enable Developer Options > Network Debugging.", style = MaterialTheme.typography.bodySmall)
                        Text("3. Note the IP address and enter it above.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
