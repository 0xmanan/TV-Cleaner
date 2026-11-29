package com.example.tvcleaner.feature.diagnostics

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    privacyReport: PrivacyAuditReport?,
    benchmarkReport: BenchmarkReport?,
    firmwareProfile: FirmwareProfile?,
    driftReport: DriftReport?,
    networkReport: NetworkSecurityReport?,
    statusMessage: String?,
    onRunPrivacyAudit: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCaptureFirmware: () -> Unit,
    onInspectNetwork: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Diagnostics & Security") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (statusMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(
                        text = statusMessage,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("1. Privacy & Telemetry Audit", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (privacyReport != null) {
                        Text("Privacy Score: ${privacyReport.privacyScore}/100 (${privacyReport.riskLevel})")
                        Text("Telemetry Trackers Found: ${privacyReport.telemetryPackagesCount}")
                        if (privacyReport.telemetryPackages.isNotEmpty()) {
                            Text("Trackers: ${privacyReport.telemetryPackages.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text("Run privacy audit to scan for telemetry trackers.", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onRunPrivacyAudit) {
                        Text("Run Privacy Audit")
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("2. Performance Benchmark", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (benchmarkReport != null) {
                        Text("Overall Benchmark Score: ${benchmarkReport.overallScore}/100")
                        Text("CPU Frequency: ${benchmarkReport.cpuFrequencyMhz} MHz")
                        Text("RAM: ${benchmarkReport.availableRamMb} MB free / ${benchmarkReport.totalRamMb} MB total")
                        Text("Boot Complete: ${benchmarkReport.isBootComplete}")
                    } else {
                        Text("Run benchmark to evaluate CPU, RAM, and boot performance.", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onRunBenchmark) {
                        Text("Run Benchmark")
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("3. Firmware & Build Drift Check", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (firmwareProfile != null) {
                        Text("Model: ${firmwareProfile.manufacturer} ${firmwareProfile.model}")
                        Text("Android Version: ${firmwareProfile.androidVersion} (SDK ${firmwareProfile.sdkVersion})")
                        Text("Build ID: ${firmwareProfile.buildDisplayId}")

                        if (driftReport != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            if (driftReport.isDriftDetected) {
                                Text("FIRMWARE DRIFT DETECTED!", color = MaterialTheme.colorScheme.error)
                                driftReport.changes.forEach { change ->
                                    Text("• $change", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Text("No firmware drift detected compared to baseline.", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    } else {
                        Text("Capture system build properties to establish a baseline.", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onCaptureFirmware) {
                        Text("Capture Firmware Baseline")
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("4. Network Security & Open Ports", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (networkReport != null) {
                        Text("ADB Port 5555: ${if (networkReport.isPort5555Exposed) "EXPOSED (Network Debugging ON)" else "Closed"}")
                        Text("Philips Companion API: ${if (networkReport.isPhilipsApiPresent) "Present" else "Not Present"}")
                        networkReport.securityWarnings.forEach { warning ->
                            Text("• $warning", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Text("Inspect network ports and security exposure.", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onInspectNetwork) {
                        Text("Inspect Network Security")
                    }
                }
            }
        }
    }
}
