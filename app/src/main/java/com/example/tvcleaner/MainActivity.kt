package com.example.tvcleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.feature.diagnostics.DiagnosticsScreen
import com.example.tvcleaner.feature.diagnostics.DiagnosticsViewModel
import com.example.tvcleaner.feature.launcher.AddonsScreen
import com.example.tvcleaner.feature.launcher.LauncherManagementScreen
import com.example.tvcleaner.feature.launcher.LauncherManagementViewModel
import com.example.tvcleaner.feature.launcher.PersonalizationViewModel
import com.example.tvcleaner.feature.launcher.ThemePersonalizationScreen
import com.example.tvcleaner.ui.ConnectionScreen
import com.example.tvcleaner.ui.ConnectionViewModel
import com.example.tvcleaner.ui.DebloatScreen
import com.example.tvcleaner.ui.DebloatViewModel
import com.example.tvcleaner.ui.DeviceDashboardScreen
import com.example.tvcleaner.ui.RecoveryScreen

class MainActivity : ComponentActivity() {
    private val connectionViewModel: ConnectionViewModel by viewModels()
    private val debloatViewModel: DebloatViewModel by viewModels()
    private val launcherViewModel: LauncherManagementViewModel by viewModels()
    private val personalizationViewModel: PersonalizationViewModel by viewModels()
    private val diagnosticsViewModel: DiagnosticsViewModel by viewModels()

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

                    var selectedTab by remember { mutableStateOf(0) }

                    if (connectionState is ConnectionState.Connected) {
                        Scaffold(
                            bottomBar = {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = selectedTab == 0,
                                        onClick = { selectedTab = 0 },
                                        label = { Text("Dashboard") },
                                        icon = { Text("📺") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 1,
                                        onClick = { selectedTab = 1 },
                                        label = { Text("Debloat") },
                                        icon = { Text("🧹") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 2,
                                        onClick = { selectedTab = 2 },
                                        label = { Text("Launcher") },
                                        icon = { Text("🏠") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 3,
                                        onClick = { selectedTab = 3 },
                                        label = { Text("Themes") },
                                        icon = { Text("🎨") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 4,
                                        onClick = { selectedTab = 4 },
                                        label = { Text("Add-ons") },
                                        icon = { Text("🧩") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 5,
                                        onClick = { selectedTab = 5 },
                                        label = { Text("Diagnostics") },
                                        icon = { Text("🔍") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == 6,
                                        onClick = { selectedTab = 6 },
                                        label = { Text("Recovery") },
                                        icon = { Text("💾") }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.padding(innerPadding)) {
                                when (selectedTab) {
                                    0 -> {
                                        val state = connectionState as ConnectionState.Connected
                                        DeviceDashboardScreen(
                                            deviceInfo = state.deviceInfo,
                                            packages = state.packages,
                                            onDisconnect = { connectionViewModel.disconnect() }
                                        )
                                    }
                                    1 -> {
                                        DebloatScreen(
                                            connectionState = connectionState,
                                            requestedActions = requestedActions,
                                            changePlan = changePlan,
                                            executionProgress = executionProgress,
                                            operationStatus = operationStatus,
                                            onUpdateAction = { pkg, action -> debloatViewModel.updateAction(pkg, action) },
                                            onPreparePlan = { pkgs -> debloatViewModel.prepareChangePlan(pkgs) },
                                            onDismissPlan = { debloatViewModel.dismissChangePlan() },
                                            onExecutePlan = { debloatViewModel.executePlan(connectionState) }
                                        )
                                    }
                                    2 -> {
                                        LauncherManagementScreen(
                                            activeHome = activeHome,
                                            installedLaunchers = installedLaunchers,
                                            vendorRestriction = vendorRestriction,
                                            handoverProgress = handoverProgress,
                                            operationStatus = launcherOpStatus,
                                            onRefresh = { launcherViewModel.refreshLaunchers(connectionState) },
                                            onInstallCustomLauncher = { path -> launcherViewModel.installCustomLauncher(path) },
                                            onSetDefaultHome = { launcherViewModel.setAsDefaultHome() },
                                            onDisableStockLauncher = { pkg -> launcherViewModel.safelyDisableStockLauncher(pkg) },
                                            onRestoreStockLauncher = { pkg, act -> launcherViewModel.restoreStockLauncher(pkg, act) }
                                        )
                                    }
                                    3 -> {
                                        ThemePersonalizationScreen(
                                            availableThemes = availableThemes,
                                            selectedTheme = selectedTheme,
                                            operationStatus = themeOpStatus,
                                            onSelectTheme = { theme -> personalizationViewModel.selectTheme(theme) },
                                            onApplyTheme = { personalizationViewModel.applyThemeToTv() },
                                            onPushWallpaper = { bytes -> personalizationViewModel.pushWallpaperToTv(bytes) }
                                        )
                                    }
                                    4 -> {
                                        AddonsScreen(
                                            availableAddons = availableAddons,
                                            operationStatus = themeOpStatus,
                                            onRefresh = { personalizationViewModel.refreshAddons(connectionState) },
                                            onInstallAddon = { addon -> personalizationViewModel.installAddon(addon) },
                                            onUninstallAddon = { addon -> personalizationViewModel.uninstallAddon(addon) }
                                        )
                                    }
                                    5 -> {
                                        val state = connectionState as ConnectionState.Connected
                                        DiagnosticsScreen(
                                            privacyReport = privacyReport,
                                            benchmarkReport = benchmarkReport,
                                            firmwareProfile = firmwareProfile,
                                            driftReport = driftReport,
                                            networkReport = networkReport,
                                            statusMessage = diagStatus,
                                            onRunPrivacyAudit = { diagnosticsViewModel.runPrivacyAudit(connectionState) },
                                            onRunBenchmark = { diagnosticsViewModel.runBenchmark() },
                                            onCaptureFirmware = { diagnosticsViewModel.captureFirmwareProfile() },
                                            onInspectNetwork = { diagnosticsViewModel.inspectNetworkSecurity(state.deviceInfo.endpoint) }
                                        )
                                    }
                                    6 -> {
                                        RecoveryScreen(
                                            snapshots = snapshots,
                                            operationStatus = operationStatus,
                                            onRollback = { id -> debloatViewModel.rollback(id) },
                                            onExportBackup = { snapshot -> debloatViewModel.exportBackup(snapshot) },
                                            onImportBackup = { json -> debloatViewModel.importBackup(json) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        ConnectionScreen(
                            connectionState = connectionState,
                            discoveredDevices = discoveredDevices,
                            onConnect = { endpoint -> connectionViewModel.connectToTv(endpoint) }
                        )
                    }
                }
            }
        }
    }
}
