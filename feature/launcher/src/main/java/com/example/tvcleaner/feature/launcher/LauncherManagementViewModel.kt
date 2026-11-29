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

    fun installCustomLauncher(stagedApkPath: String) {
        viewModelScope.launch {
            val result = handoverEngine.stageAndInstallLauncher(stagedApkPath, sessionManager.getTransport())
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Custom launcher installed successfully!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Install launcher failed: ${error.localizedMessage}"
                }
            )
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
```

Let's write `LauncherManagementViewModel.kt` using `write_file`.Focused on writing file: LauncherManagementViewModel.kt.
Now let's build the Theme and Add-on components for Milestone M4!

### 1. Theme Engine & Wallpaper Manager (`:feature:launcher`)
- `ThemeModel.kt`:
  - `ThemeItem`: name, description, configJson, screenshotPath, wallpapersList.
  - `ThemeConfig`: parsed `config.json` properties (`background_color`, `wallpaper`, `wallpaper_rotation_minutes`, `dock_glass`, `dock_opacity`, etc.).
- `ThemeRepository.kt`:
  - Parses theme definitions from assets/themes directory (`aerial`, `ambient-glass`, `aurora`, `blocky`, `christmas`, `diwali`, `dock-glass`, `dussehra`, `family`, `glass`, `halloween`, `istanbul`, `midnight-glass`).
- `WallpaperProcessor.kt`:
  - Downsamples / crops Uri/Bitmap to 16:9 aspect ratio (e.g. 1280x720 JPEG or 1920x1080 JPEG).
- `ThemeManager.kt`:
  - Applies theme configuration to launcher by pushing `config.json` and wallpaper image to TV over `AdbTransport` (`/sdcard/Android/data/com.gathin.tvhome/files/config.json`).

### 2. Add-ons Manager (`:feature:launcher`)
- `AddonModel.kt`:
  - `AddonItem`: name, packageName, description, version, iconRes, isInstalled, category.
- `AddonRepository.kt`:
  - Inventories upstream CleanYourTV add-ons from `.reference/cleanyourtv/addons/`:
    - `ad-blocking` (`io.github.maxhayim.adblocking`): On-device local VPN ad blocker tile.
    - `airplay-status` (`io.github.maxhayim.airplaystatus`): AirPlay status tile.
    - `bluetooth-connect` (`com.gathin.btconnect`): One-click Bluetooth device connection tile.
    - `bluetooth-toggle` (`com.gathin.bttoggle`): Bluetooth power toggle tile.
    - `clock-dream` (`com.gathin.clockdream`): Clock screensaver.
- `AddonManager.kt`:
  - Checks if add-on package is installed on TV (`pm list packages`).
  - Installs add-on APK (`pm install -r /data/local/tmp/<addon>.apk`).
  - Uninstalls add-on (`pm uninstall <addonPkg>`).

### 3. Jetpack Compose UI Screens (`:app` / `:feature:launcher`):
- `ThemePersonalizationScreen.kt`:
  - Theme gallery cards with screenshots & config previews.
  - "Apply Theme to TV" button.
  - Wallpaper manager: wallpaper rotation interval slider, custom 16:9 wallpaper picker, "Push Wallpaper to TV" button.
- `AddonsScreen.kt`:
  - Add-on catalog grid with description cards and compatibility badges.
  - "Install Add-on", "Uninstall Add-on", "Launch Add-on" buttons.

Let's write these files step by step!

First, `ThemeModel.kt` in `feature/launcher/src/main/java/com/example/tvcleaner/feature/launcher/ThemeModel.kt`:
```kotlin
package com.example.tvcleaner.feature.launcher

import kotlinx.serialization.Serializable

@Serializable
data class ThemeConfig(
    val background_color: String = "#000000",
    val wallpaper: Boolean = true,
    val wallpaper_rotation_minutes: Int = 15,
    val wallpaper_order: String = "shuffle",
    val wallpaper_captions: Boolean = true,
    val rows_below_dock: Int = 0,
    val dock_title: Boolean = true,
    val dock_glass: Boolean = true,
    val dock_opacity: Int = 50,
    val dock_even_padding: Boolean = true,
    val ambient_glow: Boolean = false,
    val icon_only_buttons: Boolean = true,
    val icon_only_inputs: Boolean = true,
    val home_idle_clock_minutes: Int = 3,
    val back_opens_clock: Boolean = true,
    val clock_wallpaper: Boolean = true,
    val clock_wallpaper_dim: Int = 25
)

data class ThemeItem(
    val name: String,
    val title: String,
    val description: String,
    val config: ThemeConfig,
    val wallpapers: List<String> = emptyList()
)
```

Let's write `ThemeModel.kt` using `write_file`. decision:default_api:write_file{absolutePath: