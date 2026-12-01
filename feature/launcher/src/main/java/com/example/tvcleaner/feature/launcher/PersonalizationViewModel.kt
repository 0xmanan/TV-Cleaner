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
import java.io.InputStream
import java.util.UUID

class PersonalizationViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)

    private val _availableThemes = MutableStateFlow(ThemeRepository.UPSTREAM_THEMES)
    val availableThemes: StateFlow<List<ThemeItem>> = _availableThemes.asStateFlow()

    private val _selectedTheme = MutableStateFlow(ThemeRepository.UPSTREAM_THEMES.first())
    val selectedTheme: StateFlow<ThemeItem> = _selectedTheme.asStateFlow()

    private val _availableAddons = MutableStateFlow(AddonRepository.UPSTREAM_ADDONS)
    val availableAddons: StateFlow<List<AddonItem>> = _availableAddons.asStateFlow()

    private val _operationStatus = MutableStateFlow<String?>(null)
    val operationStatus: StateFlow<String?> = _operationStatus.asStateFlow()

    fun selectTheme(theme: ThemeItem) {
        _selectedTheme.value = theme
    }

    fun refreshAddons(connectionState: ConnectionState) {
        val state = connectionState as? ConnectionState.Connected ?: return
        val installedPkgs = state.packages.map { it.packageName }.toSet()

        _availableAddons.value = AddonRepository.UPSTREAM_ADDONS.map { addon ->
            addon.copy(isInstalled = installedPkgs.contains(addon.packageName))
        }
    }

    fun applyThemeToTv() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val themeName = _selectedTheme.value.name
                    _operationStatus.value = "Staging theme '$themeName' from phone assets..."

                    val context = getApplication<Application>()
                    val assets = context.assets

                    val themeAssetPath = "themes/$themeName"
                    val configAssetPath = "$themeAssetPath/config.json"

                    val configStream = try {
                        assets.open(configAssetPath)
                    } catch (e: Exception) {
                        null
                    }

                    if (configStream == null) {
                        _operationStatus.value = "Error: Theme $themeName config.json not found in assets"
                        return@withContext
                    }

                    val configBytes = configStream.readBytes()
                    val configStagedPath = "/data/local/tmp/cyt-theme-config.json"
                    val configPush = sessionManager.pushFile(configBytes.inputStream(), configBytes.size.toLong(), configStagedPath)

                    if (configPush.isFailure) {
                        _operationStatus.value = "Failed to push theme config to TV: ${configPush.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Applying theme config to TV Home via ThemeProvider..."

                    val pkg = "com.gathin.tvhome"
                    val uri = "content://$pkg.theme"
                    val targetDir = "/sdcard/Android/data/$pkg/files"

                    // Try content write via launcher ThemeProvider first
                    val providerConfigCmd = "content write --uri $uri/config.json < $configStagedPath"
                    val providerRes = sessionManager.executeCommand(providerConfigCmd, isReadOnly = false)

                    if (providerRes.isFailure || providerRes.getOrDefault("").contains("Unsupported operation") || providerRes.getOrDefault("").contains("Error while accessing provider")) {
                        // Fallback to direct directory copy
                        _operationStatus.value = "ThemeProvider write unverified, attempting file fallback..."
                        sessionManager.executeCommand("mkdir -p $targetDir", isReadOnly = false)
                        sessionManager.executeCommand("cp $configStagedPath $targetDir/config.json", isReadOnly = false)
                    }

                    // Check for wallpaper.jpg in theme asset directory
                    val wallpaperAssetPath = "$themeAssetPath/wallpaper.jpg"
                    var hasWallpaper = false
                    try {
                        val wpStream = assets.open(wallpaperAssetPath)
                        val wpBytes = wpStream.readBytes()
                        val wpStagedPath = "/data/local/tmp/cyt-theme-wallpaper.jpg"

                        _operationStatus.value = "Pushing theme wallpaper..."
                        sessionManager.pushFile(wpBytes.inputStream(), wpBytes.size.toLong(), wpStagedPath)

                        val providerWpCmd = "content write --uri $uri/wallpaper.jpg < $wpStagedPath"
                        val wpRes = sessionManager.executeCommand(providerWpCmd, isReadOnly = false)

                        if (wpRes.isFailure || wpRes.getOrDefault("").contains("Unsupported operation")) {
                            sessionManager.executeCommand("cp $wpStagedPath $targetDir/wallpaper.jpg", isReadOnly = false)
                        }

                        sessionManager.executeCommand("rm -f $wpStagedPath", isReadOnly = false)
                        hasWallpaper = true
                    } catch (_: Exception) {
                        // Theme does not have a static wallpaper.jpg
                    }

                    // Write theme_revision to signal TV Home
                    val rev = UUID.randomUUID().toString().take(8)
                    sessionManager.executeCommand("echo $rev > /data/local/tmp/cyt-theme-revision", isReadOnly = false)
                    sessionManager.executeCommand("content write --uri $uri/theme_revision < /data/local/tmp/cyt-theme-revision", isReadOnly = false)

                    // Clean up staging files
                    sessionManager.executeCommand("rm -f $configStagedPath /data/local/tmp/cyt-theme-revision", isReadOnly = false)

                    _operationStatus.value = "Reloading TV Home launcher to apply theme..."
                    // Reload TV Home
                    sessionManager.executeCommand("am force-stop $pkg", isReadOnly = false)
                    sessionManager.executeCommand("am start -n $pkg/.MainActivity", isReadOnly = false)

                    _operationStatus.value = "Theme '$themeName' applied successfully to TV Home!"
                } catch (e: Exception) {
                    _operationStatus.value = "Apply theme exception: ${e.localizedMessage}"
                }
            }
        }
    }

    fun pushWallpaperToTv(rawImageBytes: ByteArray) {
        viewModelScope.launch {
            try {
                val processedBytes = WallpaperProcessor.processWallpaperTo16By9Jpeg(rawImageBytes)
                val remotePath = "/data/local/tmp/cyt-custom-wallpaper.jpg"

                val pushResult = sessionManager.pushFile(processedBytes.inputStream(), processedBytes.size.toLong(), remotePath)
                if (pushResult.isFailure) {
                    _operationStatus.value = "Wallpaper transfer failed: ${pushResult.exceptionOrNull()?.localizedMessage}"
                    return@launch
                }

                val pkg = "com.gathin.tvhome"
                val uri = "content://$pkg.theme"
                val targetDir = "/sdcard/Android/data/$pkg/files"

                sessionManager.executeCommand("content write --uri $uri/wallpaper.jpg < $remotePath", isReadOnly = false)
                sessionManager.executeCommand("mkdir -p $targetDir && cp $remotePath $targetDir/wallpaper.jpg", isReadOnly = false)
                sessionManager.executeCommand("rm -f $remotePath", isReadOnly = false)

                // Reload TV Home
                sessionManager.executeCommand("am force-stop $pkg", isReadOnly = false)
                sessionManager.executeCommand("am start -n $pkg/.MainActivity", isReadOnly = false)

                _operationStatus.value = "Custom wallpaper (16:9 1280x720, ${processedBytes.size} bytes) applied to TV!"
            } catch (e: Exception) {
                _operationStatus.value = "Wallpaper processing failed: ${e.localizedMessage}"
            }
        }
    }

    fun installAddon(addon: AddonItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val context = getApplication<Application>()
                    val assetFileName = when (addon.packageName) {
                        "io.github.justinnewman.bluetoothtoggle" -> "bluetooth-toggle.apk"
                        else -> "${addon.name}.apk"
                    }

                    val assetStream = try {
                        context.assets.open(assetFileName)
                    } catch (e: Exception) {
                        null
                    }

                    if (assetStream == null) {
                        _operationStatus.value = "Add-on APK '$assetFileName' not found in assets."
                        return@withContext
                    }

                    val assetSize = context.assets.openFd(assetFileName).length
                    val stagedPath = "/data/local/tmp/$assetFileName"

                    _operationStatus.value = "Transferring add-on '${addon.title}' to TV..."
                    val pushRes = sessionManager.pushFile(assetStream, assetSize, stagedPath)

                    if (pushRes.isFailure) {
                        _operationStatus.value = "Failed to push $assetFileName to TV: ${pushRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Installing add-on '${addon.title}'..."
                    val installResult = sessionManager.executeCommand("pm install -r $stagedPath", isReadOnly = false)

                    sessionManager.executeCommand("rm -f $stagedPath", isReadOnly = false)

                    installResult.fold(
                        onSuccess = { output ->
                            if (output.contains("Success", ignoreCase = true)) {
                                _operationStatus.value = "Add-on '${addon.title}' installed successfully!"
                            } else {
                                _operationStatus.value = "Add-on installation result: $output"
                            }
                        },
                        onFailure = { error ->
                            _operationStatus.value = "Failed to install '${addon.title}': ${error.localizedMessage}"
                        }
                    )
                } catch (e: Exception) {
                    _operationStatus.value = "Add-on installation exception: ${e.localizedMessage}"
                }
            }
        }
    }

    fun uninstallAddon(addon: AddonItem) {
        viewModelScope.launch {
            val result = sessionManager.executeCommand("pm uninstall ${addon.packageName}", isReadOnly = false)
            result.fold(
                onSuccess = { output ->
                    _operationStatus.value = "Add-on ${addon.title} uninstall result: ${output.trim()}"
                },
                onFailure = { error ->
                    _operationStatus.value = "Failed to uninstall ${addon.title}: ${error.localizedMessage}"
                }
            )
        }
    }
}
