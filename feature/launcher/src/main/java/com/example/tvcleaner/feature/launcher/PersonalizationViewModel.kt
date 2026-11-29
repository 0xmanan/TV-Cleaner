package com.example.tvcleaner.feature.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.model.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
            val transport = sessionManager.getTransport()
            val configJson = """
                {
                  "background_color": "${_selectedTheme.value.config.background_color}",
                  "wallpaper": ${_selectedTheme.value.config.wallpaper},
                  "wallpaper_rotation_minutes": ${_selectedTheme.value.config.wallpaper_rotation_minutes},
                  "dock_glass": ${_selectedTheme.value.config.dock_glass},
                  "dock_opacity": ${_selectedTheme.value.config.dock_opacity}
                }
            """.trimIndent()

            val remotePath = "/sdcard/Android/data/com.gathin.tvhome/files/config.json"
            val pushResult = transport.pushString(remotePath, configJson)

            pushResult.fold(
                onSuccess = {
                    _operationStatus.value = "Theme '${_selectedTheme.value.title}' config pushed to $remotePath!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Failed to push theme config to TV: ${error.localizedMessage} (ADB SYNC file push unsupported on TCP transport)"
                }
            )
        }
    }

    fun pushWallpaperToTv(rawImageBytes: ByteArray) {
        viewModelScope.launch {
            try {
                val processedBytes = WallpaperProcessor.processWallpaperTo16By9Jpeg(rawImageBytes)
                val transport = sessionManager.getTransport()
                val remotePath = "/sdcard/Android/data/com.gathin.tvhome/files/wallpaper.jpg"

                val pushResult = transport.pushBytes(remotePath, processedBytes)
                pushResult.fold(
                    onSuccess = {
                        _operationStatus.value = "Wallpaper (16:9 1280x720, ${processedBytes.size} bytes) pushed to $remotePath!"
                    },
                    onFailure = { error ->
                        _operationStatus.value = "Wallpaper transfer failed: ${error.localizedMessage} (ADB SYNC file push unsupported on TCP transport)"
                    }
                )
            } catch (e: Exception) {
                _operationStatus.value = "Wallpaper processing failed: ${e.localizedMessage}"
            }
        }
    }

    fun installAddon(addon: AddonItem) {
        viewModelScope.launch {
            val transport = sessionManager.getTransport()
            val stagedPath = "/data/local/tmp/${addon.name}.apk"
            val installResult = transport.shell("pm install -r $stagedPath")

            installResult.fold(
                onSuccess = { output ->
                    if (output.contains("Success", ignoreCase = true)) {
                        _operationStatus.value = "Add-on ${addon.title} installed successfully!"
                    } else {
                        _operationStatus.value = "Add-on installation failed: $output (Ensure $stagedPath exists on TV)"
                    }
                },
                onFailure = { error ->
                    _operationStatus.value = "Failed to install ${addon.title}: ${error.localizedMessage}"
                }
            )
        }
    }

    fun uninstallAddon(addon: AddonItem) {
        viewModelScope.launch {
            val transport = sessionManager.getTransport()
            val result = transport.shell("pm uninstall ${addon.packageName}")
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
