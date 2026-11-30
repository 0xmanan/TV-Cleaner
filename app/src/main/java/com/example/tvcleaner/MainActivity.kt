package com.example.tvcleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.feature.diagnostics.ConnectionDiagnosticsScreen
import com.example.tvcleaner.feature.diagnostics.DiagnosticsScreen
import com.example.tvcleaner.feature.diagnostics.DiagnosticsViewModel
import com.example.tvcleaner.feature.diagnostics.FileTransferTestScreen
import com.example.tvcleaner.feature.diagnostics.FileTransferViewModel
import com.example.tvcleaner.feature.launcher.AddonsScreen
import com.example.tvcleaner.feature.launcher.LauncherManagementScreen
import com.example.tvcleaner.feature.launcher.LauncherManagementViewModel
import com.example.tvcleaner.feature.launcher.PersonalizationViewModel
import com.example.tvcleaner.feature.launcher.ThemePersonalizationScreen
import com.example.tvcleaner.ui.ConnectionScreen
import com.example.tvcleaner.ui.ConnectionViewModel
import com.example.tvcleaner.ui.DebloatScreen
import com.example.tvcleaner.ui.DebloatViewModel
import com.example.tvcleaner.ui.HomeScreen
import com.example.tvcleaner.ui.RecoveryScreen

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val connectionViewModel: ConnectionViewModel by viewModels()
    private val debloatViewModel: DebloatViewModel by viewModels()
    private val launcherViewModel: LauncherManagementViewModel by viewModels()
    private val personalizationViewModel: PersonalizationViewModel by viewModels()
    private val diagnosticsViewModel: DiagnosticsViewModel by viewModels()
    private val fileTransferViewModel: FileTransferViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val connectionState by connectionViewModel.connectionState.collectAsState()
                    val discoveredDevices by connectionViewModel.discoveredDevices.collectAsState()

                    val requestedActions by debloatViewModel.requestedActions.collectAsState()
                    val changePlan by debloatViewModel.changePlan.collectAsState()
                    val executionProgress by debloatViewModel.executionProgress.collectAsState()
                    val operationStatus by debloatViewModel.operationStatus.collectAsState()
                    val snapshots by debloatViewModel.snapshotsFlow.collectAsState(initial = emptyList())

                    val activeHome by launcherViewModel.activeHome.collectAsState()
                    val installedLaunchers by launcherViewModel.installedLaunchers.collectAsState()
                    val vendorRestriction by launcherViewModel.vendorRestriction.collectAsState()
                    val handoverProgress by launcherViewModel.handoverProgress.collectAsState()
                    val launcherOpStatus by launcherViewModel.operationStatus.collectAsState()

                    val availableThemes by personalizationViewModel.availableThemes.collectAsState()
                    val selectedTheme by personalizationViewModel.selectedTheme.collectAsState()
                    val availableAddons by personalizationViewModel.availableAddons.collectAsState()
                    val themeOpStatus by personalizationViewModel.operationStatus.collectAsState()

                    val privacyReport by diagnosticsViewModel.privacyReport.collectAsState()
                    val benchmarkReport by diagnosticsViewModel.benchmarkReport.collectAsState()
                    val firmwareProfile by diagnosticsViewModel.firmwareProfile.collectAsState()
                    val driftReport by diagnosticsViewModel.driftReport.collectAsState()
                    val networkReport by diagnosticsViewModel.networkReport.collectAsState()
                    val diagStatus by diagnosticsViewModel.statusMessage.collectAsState()
                    val testCommandOutput by diagnosticsViewModel.testCommandOutput.collectAsState()

                    var selectedNavTab by remember { mutableStateOf(0) }
                    var customizeSubTab by remember { mutableStateOf(0) }
                    var toolsSubTab by remember { mutableStateOf(0) }
                    var showDiagnosticsStandalone by remember { mutableStateOf(false) }

                    val currentState = connectionState

                    if (showDiagnosticsStandalone) {
                        ConnectionDiagnosticsScreen(
                            connectionState = currentState,
                            discoveredEndpoint = if (currentState is ConnectionState.Connected) currentState.deviceInfo.endpoint else "Unknown",
                            onTestCommand = { cmd -> diagnosticsViewModel.executeTestCommand(cmd) },
                            testCommandOutput = testCommandOutput
                        )
                    } else if (currentState is ConnectionState.Connected) {
                        Scaffold(
                            bottomBar = {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = selectedNavTab == 0,
                                        onClick = { selectedNavTab = 0 },
                                        label = { Text("Home") },
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedNavTab == 1,
                                        onClick = { selectedNavTab = 1 },
                                        label = { Text("Clean") },
                                        icon = { Icon(Icons.Default.Delete, contentDescription = "Clean") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedNavTab == 2,
                                        onClick = { selectedNavTab = 2 },
                                        label = { Text("Style") },
                                        icon = { Icon(Icons.Default.Refresh, contentDescription = "Style") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedNavTab == 3,
                                        onClick = { selectedNavTab = 3 },
                                        label = { Text("Tools") },
                                        icon = { Icon(Icons.Default.Build, contentDescription = "Tools") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedNavTab == 4,
                                        onClick = { selectedNavTab = 4 },
                                        label = { Text("Settings") },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding)) {
                                when (selectedNavTab) {
                                    0 -> {
                                        HomeScreen(
                                            connectionState = currentState,
                                            onNavigateToClean = { selectedNavTab = 1 },
                                            onCreateBackup = { debloatViewModel.createManualBackup(currentState) },
                                            onNavigateToLauncher = { selectedNavTab = 2; customizeSubTab = 0 },
                                            onNavigateToDiagnostics = { selectedNavTab = 3; toolsSubTab = 0 },
                                            onNavigateToStyle = { selectedNavTab = 2; customizeSubTab = 1 },
                                            onOpenSettings = { selectedNavTab = 4 }
                                        )
                                    }
                                    1 -> {
                                        DebloatScreen(
                                            connectionState = currentState,
                                            requestedActions = requestedActions,
                                            changePlan = changePlan,
                                            executionProgress = executionProgress,
                                            operationStatus = operationStatus,
                                            onUpdateAction = { pkg, action -> debloatViewModel.updateAction(pkg, action) },
                                            onPreparePlan = { pkgs -> debloatViewModel.prepareChangePlan(pkgs) },
                                            onDismissPlan = { debloatViewModel.dismissChangePlan() },
                                            onExecutePlan = { debloatViewModel.executePlan(currentState) }
                                        )
                                    }
                                    2 -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            SingleChoiceSegmentedButtonRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp)
                                            ) {
                                                SegmentedButton(
                                                    selected = customizeSubTab == 0,
                                                    onClick = { customizeSubTab = 0 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                                                ) {
                                                    Text("Launcher")
                                                }
                                                SegmentedButton(
                                                    selected = customizeSubTab == 1,
                                                    onClick = { customizeSubTab = 1 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                                                ) {
                                                    Text("Themes")
                                                }
                                                SegmentedButton(
                                                    selected = customizeSubTab == 2,
                                                    onClick = { customizeSubTab = 2 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                                                ) {
                                                    Text("Add-ons")
                                                }
                                            }

                                            when (customizeSubTab) {
                                                0 -> LauncherManagementScreen(
                                                    activeHome = activeHome,
                                                    installedLaunchers = installedLaunchers,
                                                    vendorRestriction = vendorRestriction,
                                                    handoverProgress = handoverProgress,
                                                    operationStatus = launcherOpStatus,
                                                    onRefresh = { launcherViewModel.refreshLaunchers(currentState) },
                                                    onInstallCustomLauncher = { path -> launcherViewModel.installCustomLauncher(path) },
                                                    onSetDefaultHome = { launcherViewModel.setAsDefaultHome() },
                                                    onDisableStockLauncher = { pkg -> launcherViewModel.safelyDisableStockLauncher(pkg) },
                                                    onRestoreStockLauncher = { pkg, act -> launcherViewModel.restoreStockLauncher(pkg, act) }
                                                )
                                                1 -> ThemePersonalizationScreen(
                                                    availableThemes = availableThemes,
                                                    selectedTheme = selectedTheme,
                                                    operationStatus = themeOpStatus,
                                                    onSelectTheme = { theme -> personalizationViewModel.selectTheme(theme) },
                                                    onApplyTheme = { personalizationViewModel.applyThemeToTv() },
                                                    onPushWallpaper = { bytes -> personalizationViewModel.pushWallpaperToTv(bytes) }
                                                )
                                                2 -> AddonsScreen(
                                                    availableAddons = availableAddons,
                                                    operationStatus = themeOpStatus,
                                                    onRefresh = { personalizationViewModel.refreshAddons(currentState) },
                                                    onInstallAddon = { addon -> personalizationViewModel.installAddon(addon) },
                                                    onUninstallAddon = { addon -> personalizationViewModel.uninstallAddon(addon) }
                                                )
                                            }
                                        }
                                    }
                                    3 -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            SingleChoiceSegmentedButtonRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp)
                                            ) {
                                                SegmentedButton(
                                                    selected = toolsSubTab == 0,
                                                    onClick = { toolsSubTab = 0 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4)
                                                ) {
                                                    Text("Diagnostics")
                                                }
                                                SegmentedButton(
                                                    selected = toolsSubTab == 1,
                                                    onClick = { toolsSubTab = 1 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4)
                                                ) {
                                                    Text("Troubleshoot")
                                                }
                                                SegmentedButton(
                                                    selected = toolsSubTab == 2,
                                                    onClick = { toolsSubTab = 2 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4)
                                                ) {
                                                    Text("Recovery")
                                                }
                                                SegmentedButton(
                                                    selected = toolsSubTab == 3,
                                                    onClick = { toolsSubTab = 3 },
                                                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4)
                                                ) {
                                                    Text("Transfers")
                                                }
                                            }

                                            when (toolsSubTab) {
                                                0 -> {
                                                    DiagnosticsScreen(
                                                        privacyReport = privacyReport,
                                                        benchmarkReport = benchmarkReport,
                                                        firmwareProfile = firmwareProfile,
                                                        driftReport = driftReport,
                                                        networkReport = networkReport,
                                                        statusMessage = diagStatus,
                                                        onRunPrivacyAudit = { diagnosticsViewModel.runPrivacyAudit(currentState) },
                                                        onRunBenchmark = { diagnosticsViewModel.runBenchmark() },
                                                        onCaptureFirmware = { diagnosticsViewModel.captureFirmwareProfile() },
                                                        onInspectNetwork = { diagnosticsViewModel.inspectNetworkSecurity(currentState.deviceInfo.endpoint) }
                                                    )
                                                }
                                                1 -> {
                                                    ConnectionDiagnosticsScreen(
                                                        connectionState = currentState,
                                                        discoveredEndpoint = currentState.deviceInfo.endpoint,
                                                        onTestCommand = { cmd -> diagnosticsViewModel.executeTestCommand(cmd) },
                                                        testCommandOutput = testCommandOutput
                                                    )
                                                }
                                                2 -> {
                                                    RecoveryScreen(
                                                        currentEndpoint = currentState.deviceInfo.endpoint,
                                                        snapshots = snapshots,
                                                        operationStatus = operationStatus,
                                                        onCreateManualBackup = { debloatViewModel.createManualBackup(currentState) },
                                                        onRollback = { id, endpoint -> debloatViewModel.rollback(id, endpoint) },
                                                        onExportBackup = { snapshot -> debloatViewModel.exportBackup(snapshot) },
                                                        onImportBackup = { json -> debloatViewModel.importBackup(json) }
                                                    )
                                                }
                                                3 -> {
                                                    FileTransferTestScreen(viewModel = fileTransferViewModel)
                                                }
                                            }
                                        }
                                    }
                                    4 -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp)
                                        ) {
                                            Text("TV Cleaner Settings & Endpoint Info", style = MaterialTheme.typography.titleMedium)
                                            Card(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 8.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp)) {
                                                    Text("Active Endpoint: ${currentState.deviceInfo.endpoint}")
                                                    Text("Device Model: ${currentState.deviceInfo.manufacturer} ${currentState.deviceInfo.model}")
                                                    val androidVer = when (currentState.deviceInfo.sdk) {
                                                        28 -> "Android 9"
                                                        29 -> "Android 10"
                                                        30 -> "Android 11"
                                                        31, 32 -> "Android 12"
                                                        33 -> "Android 13"
                                                        34 -> "Android 14"
                                                        else -> "Android SDK ${currentState.deviceInfo.sdk}"
                                                    }
                                                    Text("Android Version: $androidVer")
                                                    Text("Firmware: ${currentState.deviceInfo.firmware}")
                                                    Text("ADB Protocol: Pure Kotlin Binary Engine / RSA Auth")

                                                    Spacer(modifier = Modifier.height(16.dp))
                                                    Button(
                                                        onClick = { connectionViewModel.disconnect() },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                                    ) {
                                                        Text("Disconnect Device")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        ConnectionScreen(
                            connectionState = currentState,
                            discoveredDevices = discoveredDevices,
                            onConnect = { endpoint -> connectionViewModel.connectToTv(endpoint) },
                            onOpenDiagnostics = { showDiagnosticsStandalone = true }
                        )
                    }
                }
            }
        }
    }
}
