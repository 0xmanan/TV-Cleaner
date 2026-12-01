package com.example.tvcleaner.feature.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherManagementViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)
    private val handoverEngine = LauncherHandoverEngine()

    private val _activeHome = MutableStateFlow("Unknown")
    val activeHome: StateFlow<String> = _activeHome.asStateFlow()

    private val _installedLaunchers = MutableStateFlow<List<LauncherApp>>(emptyList())
    val installedLaunchers: StateFlow<List<LauncherApp>> = _installedLaunchers.asStateFlow()

    private val _vendorRestriction = MutableStateFlow(VendorRestriction.NONE)
    val vendorRestriction: StateFlow<VendorRestriction> = _vendorRestriction.asStateFlow()

    val handoverProgress: StateFlow<HandoverProgress?> = handoverEngine.progress

    private val _operationStatus = MutableStateFlow<String?>(null)
    val operationStatus: StateFlow<String?> = _operationStatus.asStateFlow()

    fun refreshLaunchers(connectionState: ConnectionState) {
        val state = connectionState as? ConnectionState.Connected ?: return
        viewModelScope.launch {
            val transport = sessionManager.getTransport()
            val activeHomeRes = LauncherDetector.detectActiveHome(transport)
            _activeHome.value = activeHomeRes.getOrDefault("Unknown")

            val launchersRes = LauncherDetector.detectInstalledLaunchers(transport, state.deviceInfo.manufacturer)
            _installedLaunchers.value = launchersRes.getOrDefault(emptyList())

            val pkgNames = state.packages.map { it.packageName }
            _vendorRestriction.value = LauncherDetector.detectVendorRestriction(state.deviceInfo.manufacturer, pkgNames)
        }
    }

    fun installCustomLauncher() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    _operationStatus.value = "Extracting TV Home launcher APK..."
                    val context = getApplication<Application>()
                    val extractRes = AssetUtils.extractAssetToCache(context, "tvhome.apk")
                    if (extractRes.isFailure) {
                        _operationStatus.value = "Failed to extract tvhome.apk asset: ${extractRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    val apkFile = extractRes.getOrThrow()
                    val stagedPath = "/data/local/tmp/tvhome.apk"

                    _operationStatus.value = "Pushing TV Home launcher (${apkFile.length()} bytes)..."
                    val pushRes = apkFile.inputStream().use { stream ->
                        sessionManager.pushFile(stream, apkFile.length(), stagedPath)
                    }

                    if (pushRes.isFailure) {
                        apkFile.delete()
                        _operationStatus.value = "Failed to transfer tvhome.apk to TV: ${pushRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Installing TV Home launcher on TV..."
                    val result = handoverEngine.stageAndInstallLauncher(stagedPath, sessionManager.getTransport())

                    // Cleanup staged APKs
                    sessionManager.executeCommand("rm -f $stagedPath", isReadOnly = false)
                    apkFile.delete()

                    result.fold(
                        onSuccess = {
                            _operationStatus.value = "Custom launcher (TV Home) installed successfully! Opening..."
                            // Launch TV Home
                            val launchRes = sessionManager.executeCommand("am start -n com.gathin.tvhome/.MainActivity", isReadOnly = false)
                            _operationStatus.value = "TV Home started: ${launchRes.getOrDefault("Done")}"
                            refreshLaunchers(sessionManager.connectionState.value)
                        },
                        onFailure = { error ->
                            _operationStatus.value = "Install launcher failed: ${error.localizedMessage}"
                        }
                    )
                } catch (e: Exception) {
                    _operationStatus.value = "Launcher deployment exception: ${e.localizedMessage}"
                }
            }
        }
    }

    fun setAsDefaultHome(customLauncherActivity: String = "com.gathin.tvhome/.MainActivity") {
        viewModelScope.launch {
            val result = handoverEngine.setDefaultHomeActivity(customLauncherActivity, sessionManager.getTransport())
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Set default Home activity request sent!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Set default Home failed: ${error.localizedMessage}"
                }
            )
        }
    }

    fun safelyDisableStockLauncher(stockLauncherPkg: String) {
        viewModelScope.launch {
            val result = handoverEngine.safelyDisableStockLauncher(stockLauncherPkg, "com.gathin.tvhome", sessionManager.getTransport())
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Stock launcher $stockLauncherPkg disabled safely!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Disable stock launcher failed: ${error.localizedMessage}"
                }
            )
        }
    }

    fun restoreStockLauncher(stockLauncherPkg: String, stockLauncherActivity: String) {
        viewModelScope.launch {
            val result = handoverEngine.restoreStockLauncher(stockLauncherPkg, stockLauncherActivity, sessionManager.getTransport())
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Stock launcher $stockLauncherPkg restored successfully!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Restore stock launcher failed: ${error.localizedMessage}"
                }
            )
        }
    }
}
