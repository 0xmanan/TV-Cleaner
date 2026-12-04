package com.example.tvcleaner.feature.diagnostics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.model.ConnectionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionDiagnosticsScreen(
    connectionState: ConnectionState,
    discoveredEndpoint: String,
    onTestCommand: (String) -> Unit,
    testCommandOutput: String?
) {
    var commandInput by remember { mutableStateOf("getprop ro.product.model") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Connection Diagnostics & Troubleshooting") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("1. Connection Status & Endpoint", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Discovered Endpoint: $discoveredEndpoint")
                    Text("Connection Method: Legacy ADB over TCP (Port 5555)")
                    Text("Current State: ${connectionState::class.simpleName}")

                    if (connectionState is ConnectionState.Connected) {
                        val connected = connectionState
                        Text("Device: ${connected.deviceInfo.manufacturer} ${connected.deviceInfo.model}")
                        Text("Android Version: ${connected.deviceInfo.androidVersion} (API ${connected.deviceInfo.sdk})")
                        Text("Build: ${connected.deviceInfo.firmware}")
                        Text("Package Inventory Count: ${connected.packages.size}")
                    } else if (connectionState is ConnectionState.Error) {
                        Text("Transport Error: ${connectionState.message}", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("2. ADB Protocol Capabilities", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• Shell Commands (`CNXN`, `OPEN`, `WRTE`): SUPPORTED")
                    Text("• Authentication (`AUTH` PKCS#1 v1.5 RSA): SUPPORTED")
                    Text("• Stream Mutex Concurrency Serialization: SUPPORTED")
                    Text("• Base64 Stream File Push/Pull: SUPPORTED")
                    Text("• Wireless Debugging TLS Pairing (Port 30000+): ISOLATED IN POC MODULE")
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("3. Interactive ADB Shell Console", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        label = { Text("ADB Shell Command") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { onTestCommand(commandInput) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Execute Shell Command")
                    }

                    if (testCommandOutput != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Output for Command: '$commandInput'", style = MaterialTheme.typography.labelMedium)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = testCommandOutput,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
