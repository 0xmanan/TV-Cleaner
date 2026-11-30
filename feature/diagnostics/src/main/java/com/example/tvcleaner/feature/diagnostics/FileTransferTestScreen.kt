package com.example.tvcleaner.feature.diagnostics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileTransferTestScreen(
    viewModel: FileTransferViewModel
) {
    val logs by viewModel.logs.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isTransferring by viewModel.isTransferring.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ADB SYNC File Transfer Test") },
                actions = {
                    TextButton(onClick = { viewModel.clearLogs() }) {
                        Text("Clear Logs")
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
                    Text("Automated Push/Pull Verification", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Executes the genuine ADB SYNC protocol to push a random byte payload, pull it back, and verify the SHA-256 integrity hash.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.runTransferTest(1 * 1024) },
                            enabled = !isTransferring,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("1 KB")
                        }
                        Button(
                            onClick = { viewModel.runTransferTest(1 * 1024 * 1024) },
                            enabled = !isTransferring,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("1 MB")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.runTransferTest(10 * 1024 * 1024) },
                            enabled = !isTransferring,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("10 MB")
                        }
                        Button(
                            onClick = { viewModel.runTransferTest(50 * 1024 * 1024) },
                            enabled = !isTransferring,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("50 MB")
                        }
                    }

                    if (isTransferring || progress > 0f) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Text("Transfer Logs:", style = MaterialTheme.typography.titleSmall)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (logs.isEmpty()) {
                        Text("No logs yet...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    } else {
                        logs.forEach { logLine ->
                            Text(
                                text = logLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (logLine.contains("FAILED") || logLine.contains("Exception")) MaterialTheme.colorScheme.error
                                        else if (logLine.contains("SUCCESS")) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
