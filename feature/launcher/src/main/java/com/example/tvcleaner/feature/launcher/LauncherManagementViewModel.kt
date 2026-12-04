package com.example.tvcleaner.feature.launcher

import android.app.Application
import android.net.Uri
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
import java.io.File
import java.io.FileOutputStream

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

    fun installLauncher(descriptor: LauncherDescriptor) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val assetFileName = descriptor.bundledAssetFileName
                    if (assetFileName == null) {
                        _operationStatus.value = "Launcher '${descriptor.name}' is unbundled. Official source link: ${descriptor.officialSource}"
                        return@withContext
                    }

                    _operationStatus.value = "Extracting '${descriptor.name}' launcher APK..."
                    val context = getApplication<Application>()
                    val extractRes = AssetUtils.extractAssetToCache(context, assetFileName)
                    if (extractRes.isFailure) {
                        _operationStatus.value = "Failed to extract $assetFileName asset: ${extractRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    val apkFile = extractRes.getOrThrow()
                    val stagedPath = "/data/local/tmp/$assetFileName"

                    _operationStatus.value = "Pushing '${descriptor.name}' launcher (${apkFile.length()} bytes)..."
                    val pushRes = apkFile.inputStream().use { stream ->
                        sessionManager.pushFile(stream, apkFile.length(), stagedPath)
                    }

                    if (pushRes.isFailure) {
                        apkFile.delete()
                        _operationStatus.value = "Failed to transfer $assetFileName to TV: ${pushRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Installing '${descriptor.name}' on TV..."
                    val result = handoverEngine.stageAndInstallLauncher(stagedPath, sessionManager.getTransport())

                    sessionManager.executeCommand("rm -f $stagedPath", isReadOnly = false)
                    apkFile.delete()

                    result.fold(
                        onSuccess = {
                            _operationStatus.value = "SUCCESS: Launcher '${descriptor.name}' installed successfully! Launching..."
                            sessionManager.executeCommand("am start -n ${descriptor.homeActivity}", isReadOnly = false)
                            sessionManager.refreshLivePackageInventory()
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

    fun installLauncherFromPickerUri(uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    _operationStatus.value = "Reading selected APK file from phone storage..."
                    val context = getApplication<Application>()
                    val cacheFile = File(context.cacheDir, "custom_picker_launcher.apk")

                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(cacheFile).use { output ->
                            input.copyTo(output)
                        }
                    }

                    val stagedPath = "/data/local/tmp/custom_picker_launcher.apk"
                    _operationStatus.value = "Transferring user-selected APK (${cacheFile.length()} bytes) to TV..."

                    val pushRes = cacheFile.inputStream().use { stream ->
                        sessionManager.pushFile(stream, cacheFile.length(), stagedPath)
                    }

                    if (pushRes.isFailure) {
                        cacheFile.delete()
                        _operationStatus.value = "Failed to transfer APK to TV: ${pushRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Installing APK on TV..."
                    val result = handoverEngine.stageAndInstallLauncher(stagedPath, sessionManager.getTransport())

                    sessionManager.executeCommand("rm -f $stagedPath", isReadOnly = false)
                    cacheFile.delete()

                    result.fold(
                        onSuccess = {
                            _operationStatus.value = "SUCCESS: Custom APK installed successfully on TV!"
                            sessionManager.refreshLivePackageInventory()
                            refreshLaunchers(sessionManager.connectionState.value)
                        },
                        onFailure = { error ->
                            _operationStatus.value = "APK install failed: ${error.localizedMessage}"
                        }
                    )
                } catch (e: Exception) {
                    _operationStatus.value = "Document picker installation error: ${e.localizedMessage}"
                }
            }
        }
    }

    fun launchOnTv(homeActivity: String) {
        viewModelScope.launch {
            val res = sessionManager.executeCommand("am start -n $homeActivity", isReadOnly = false)
            _operationStatus.value = "Launch on TV output: ${res.getOrDefault("Sent")}"
        }
    }

    fun setAsDefaultHome(targetActivity: String = "com.gathin.tvhome/.MainActivity") {
        viewModelScope.launch {
            val result = handoverEngine.setDefaultHomeActivity(targetActivity, sessionManager.getTransport())
            result.fold(
                onSuccess = { msg ->
                    _operationStatus.value = msg
                    refreshLaunchers(sessionManager.connectionState.value)
                },
                onFailure = { error ->
                    _operationStatus.value = "Set default Home failed: ${error.localizedMessage}"
                }
            )
        }
    }

    fun enableHomeKeyInterceptor(targetPackageName: String = "com.gathin.tvhome", serviceComponent: String = "com.gathin.tvhome/.HomeKeyService") {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    _operationStatus.value = "Configuring Home Key Interceptor on TV over ADB..."

                    // 1. Allow SYSTEM_ALERT_WINDOW for launcher
                    sessionManager.executeCommand("appops set $targetPackageName SYSTEM_ALERT_WINDOW allow", isReadOnly = false)

                    // 2. Read existing accessibility services
                    val currentServicesRes = sessionManager.executeCommand("settings get secure enabled_accessibility_services")
                    val currentServices = currentServicesRes.getOrDefault("").trim()

                    val newServices = if (currentServices.isBlank() || currentServices == "null") {
                        serviceComponent
                    } else if (!currentServices.contains(serviceComponent)) {
                        "$currentServices:$serviceComponent"
                    } else {
                        currentServices
                    }

                    // 3. Put enabled accessibility services
                    sessionManager.executeCommand("settings put secure enabled_accessibility_services $newServices", isReadOnly = false)
                    sessionManager.executeCommand("settings put secure accessibility_enabled 1", isReadOnly = false)

                    // 4. Verify accessibility state
                    val verifyRes = sessionManager.executeCommand("settings get secure enabled_accessibility_services")
                    val activeServices = verifyRes.getOrDefault("")

                    if (activeServices.contains(serviceComponent)) {
                        _operationStatus.value = "SUCCESS: Home Key Interceptor ($serviceComponent) ENABLED on TV! Remote Home button will route to custom launcher."
                    } else {
                        _operationStatus.value = "WARNING: Unable to auto-enable Accessibility Service via ADB. Please enable $serviceComponent on TV under Settings > Accessibility."
                    }
                } catch (e: Exception) {
                    _operationStatus.value = "Enable Home Key Interceptor error: ${e.localizedMessage}"
                }
            }
        }
    }

    fun openTvSettingsScreen(intentAction: String) {
        viewModelScope.launch {
            val res = sessionManager.executeCommand("am start -a $intentAction", isReadOnly = false)
            _operationStatus.value = "Opened settings on TV: $intentAction (${res.getOrDefault("Done")})"
        }
    }

    fun restoreStockLauncher(stockLauncherPkg: String, stockLauncherActivity: String) {
        viewModelScope.launch {
            val result = handoverEngine.restoreStockLauncher(stockLauncherPkg, stockLauncherActivity, sessionManager.getTransport())
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Stock launcher $stockLauncherPkg restored successfully!"
                    refreshLaunchers(sessionManager.connectionState.value)
                },
                onFailure = { error ->
                    _operationStatus.value = "Restore stock launcher failed: ${error.localizedMessage}"
                }
            )
        }
    }
}
