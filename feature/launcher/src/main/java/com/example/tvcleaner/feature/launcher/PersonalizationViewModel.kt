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
import java.io.File
import java.util.UUID

class PersonalizationViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)

    private val _availableThemes = MutableStateFlow<List<ThemeItem>>(emptyList())
    val availableThemes: StateFlow<List<ThemeItem>> = _availableThemes.asStateFlow()

    private val _selectedTheme = MutableStateFlow<ThemeItem?>(null)
    val selectedTheme: StateFlow<ThemeItem?> = _selectedTheme.asStateFlow()

    private val _appliedThemeName = MutableStateFlow<String?>(null)
    val appliedThemeName: StateFlow<String?> = _appliedThemeName.asStateFlow()

    private val _availableAddons = MutableStateFlow(AddonRepository.UPSTREAM_ADDONS)
    val availableAddons: StateFlow<List<AddonItem>> = _availableAddons.asStateFlow()

    private val _operationStatus = MutableStateFlow<String?>(null)
    val operationStatus: StateFlow<String?> = _operationStatus.asStateFlow()

    init {
        loadThemesFromAssets()
    }

    private fun loadThemesFromAssets() {
        val context = getApplication<Application>()
        try {
            val themeDirs = context.assets.list("themes")?.filter { !it.contains(".") } ?: emptyList()
            val themeItems = themeDirs.map { dirName ->
                val title = dirName.split("-", "_").joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                val hasWallpapers = context.assets.list("themes/$dirName/wallpapers")?.isNotEmpty() == true
                val desc = if (hasWallpapers) "Includes multi-wallpaper collection rotation" else "Custom color scheme & background overlay"
                ThemeItem(
                    name = dirName,
                    title = title,
                    description = desc,
                    config = ThemeConfig(background_color = "#000000", wallpaper = true)
                )
            }
            if (themeItems.isNotEmpty()) {
                _availableThemes.value = themeItems
                _selectedTheme.value = themeItems.first()
            } else {
                _availableThemes.value = ThemeRepository.UPSTREAM_THEMES
                _selectedTheme.value = ThemeRepository.UPSTREAM_THEMES.first()
            }
        } catch (e: Exception) {
            _availableThemes.value = ThemeRepository.UPSTREAM_THEMES
            _selectedTheme.value = ThemeRepository.UPSTREAM_THEMES.first()
        }
    }

    fun selectTheme(theme: ThemeItem) {
        _selectedTheme.value = theme
    }

    fun refreshAddons(connectionState: ConnectionState) {
        viewModelScope.launch {
            val liveInventoryRes = sessionManager.refreshLivePackageInventory()
            val pkgs = liveInventoryRes.getOrDefault(
                (connectionState as? ConnectionState.Connected)?.packages ?: emptyList()
            )
            val installedPkgs = pkgs.map { it.packageName }.toSet()

            _availableAddons.value = AddonRepository.UPSTREAM_ADDONS.map { addon ->
                val installed = if (addon.name == "clock-dream") {
                    installedPkgs.contains("com.gathin.tvhome")
                } else {
                    installedPkgs.contains(addon.packageName)
                }
                addon.copy(isInstalled = installed)
            }
        }
    }

    fun applyThemeToTv() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val theme = _selectedTheme.value ?: return@withContext
                val themeName = theme.name

                try {
                    _operationStatus.value = "Checking PREREQUISITE: Verifying TV Home launcher installation..."
                    val pkgCheck = sessionManager.executeCommand("pm list packages com.gathin.tvhome")
                    if (pkgCheck.isFailure || !pkgCheck.getOrDefault("").contains("com.gathin.tvhome")) {
                        _operationStatus.value = "ERROR: TV Home launcher (com.gathin.tvhome) is NOT installed on TV! Install TV Home under Style > Launcher first."
                        return@withContext
                    }

                    _operationStatus.value = "Extracting theme '$themeName' assets from phone..."
                    val context = getApplication<Application>()
                    val assets = context.assets

                    // Extract config.json
                    val configAssetPath = "themes/$themeName/config.json"
                    val configExtract = AssetUtils.extractAssetToCache(context, configAssetPath)
                    if (configExtract.isFailure) {
                        _operationStatus.value = "ERROR: Failed to extract config.json for theme '$themeName'"
                        return@withContext
                    }
                    val configFile = configExtract.getOrThrow()

                    // Stage config.json to TV
                    val configStagedPath = "/data/local/tmp/cyt-theme-config.json"
                    _operationStatus.value = "Transferring theme configuration (${configFile.length()} bytes)..."
                    val configPush = configFile.inputStream().use { stream ->
                        sessionManager.pushFile(stream, configFile.length(), configStagedPath)
                    }
                    configFile.delete()

                    if (configPush.isFailure) {
                        _operationStatus.value = "ERROR: Failed to push config.json to TV: ${configPush.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Applying theme configuration to TV Home..."
                    val pkg = "com.gathin.tvhome"
                    val uri = "content://$pkg.theme"
                    val targetDir = "/sdcard/Android/data/$pkg/files"

                    // Try content write via launcher ThemeProvider
                    val providerConfigCmd = "content write --uri $uri/config.json < $configStagedPath"
                    val providerRes = sessionManager.executeCommand(providerConfigCmd, isReadOnly = false)

                    if (providerRes.isFailure || providerRes.getOrDefault("").contains("Unsupported operation") || providerRes.getOrDefault("").contains("Error while accessing provider")) {
                        // Fallback
                        sessionManager.executeCommand("mkdir -p $targetDir", isReadOnly = false)
                        val cpRes = sessionManager.executeCommand("cp $configStagedPath $targetDir/config.json", isReadOnly = false)
                        if (cpRes.isFailure) {
                            sessionManager.executeCommand("rm -f $configStagedPath", isReadOnly = false)
                            _operationStatus.value = "ERROR: Failed to copy config.json to $targetDir: ${cpRes.exceptionOrNull()?.localizedMessage}"
                            return@withContext
                        }
                    }

                    // Check for single wallpaper.jpg
                    val wpAssetPath = "themes/$themeName/wallpaper.jpg"
                    val wpExtract = AssetUtils.extractAssetToCache(context, wpAssetPath)
                    if (wpExtract.isSuccess) {
                        val wpFile = wpExtract.getOrThrow()
                        val wpStagedPath = "/data/local/tmp/cyt-theme-wallpaper.jpg"

                        _operationStatus.value = "Transferring theme wallpaper (${wpFile.length()} bytes)..."
                        val wpPush = wpFile.inputStream().use { stream ->
                            sessionManager.pushFile(stream, wpFile.length(), wpStagedPath)
                        }
                        wpFile.delete()

                        if (wpPush.isSuccess) {
                            val providerWpCmd = "content write --uri $uri/wallpaper.jpg < $wpStagedPath"
                            val wpRes = sessionManager.executeCommand(providerWpCmd, isReadOnly = false)

                            if (wpRes.isFailure || wpRes.getOrDefault("").contains("Unsupported operation")) {
                                sessionManager.executeCommand("cp $wpStagedPath $targetDir/wallpaper.jpg", isReadOnly = false)
                            }
                            sessionManager.executeCommand("rm -f $wpStagedPath", isReadOnly = false)
                        }
                    }

                    // Check for wallpapers/ collection directory
                    val wallpaperFiles = try {
                        assets.list("themes/$themeName/wallpapers") ?: emptyArray()
                    } catch (e: Exception) {
                        emptyArray<String>()
                    }

                    if (wallpaperFiles.isNotEmpty()) {
                        _operationStatus.value = "Clearing previous wallpapers collection on TV..."
                        sessionManager.executeCommand("content delete --uri $uri/wallpapers", isReadOnly = false)
                        sessionManager.executeCommand("rm -f $targetDir/wallpapers/*", isReadOnly = false)
                        sessionManager.executeCommand("mkdir -p $targetDir/wallpapers", isReadOnly = false)

                        for ((idx, wpName) in wallpaperFiles.withIndex()) {
                            _operationStatus.value = "Transferring collection wallpaper ${idx + 1}/${wallpaperFiles.size}: $wpName..."
                            val wpColExtract = AssetUtils.extractAssetToCache(context, "themes/$themeName/wallpapers/$wpName")
                            if (wpColExtract.isSuccess) {
                                val colFile = wpColExtract.getOrThrow()
                                val stagedColPath = "/data/local/tmp/cyt-theme-$wpName"

                                val colPush = colFile.inputStream().use { stream ->
                                    sessionManager.pushFile(stream, colFile.length(), stagedColPath)
                                }
                                colFile.delete()

                                if (colPush.isSuccess) {
                                    val colProviderCmd = "content write --uri $uri/wallpapers/$wpName < $stagedColPath"
                                    val colRes = sessionManager.executeCommand(colProviderCmd, isReadOnly = false)

                                    if (colRes.isFailure || colRes.getOrDefault("").contains("Unsupported operation")) {
                                        sessionManager.executeCommand("cp $stagedColPath $targetDir/wallpapers/$wpName", isReadOnly = false)
                                    }
                                    sessionManager.executeCommand("rm -f $stagedColPath", isReadOnly = false)
                                }
                            }
                        }
                    }

                    // Touch theme_revision to signal launcher update
                    val rev = UUID.randomUUID().toString().take(8)
                    val revFile = File(context.cacheDir, "theme_revision")
                    revFile.writeText(rev)
                    val revStagedPath = "/data/local/tmp/cyt-theme-revision"
                    revFile.inputStream().use { sessionManager.pushFile(it, revFile.length(), revStagedPath) }
                    revFile.delete()

                    sessionManager.executeCommand("content write --uri $uri/theme_revision < $revStagedPath", isReadOnly = false)
                    sessionManager.executeCommand("rm -f $configStagedPath $revStagedPath", isReadOnly = false)

                    _operationStatus.value = "Reloading TV Home launcher to apply theme..."
                    sessionManager.executeCommand("am force-stop $pkg", isReadOnly = false)
                    val startRes = sessionManager.executeCommand("am start -n $pkg/.MainActivity", isReadOnly = false)

                    if (startRes.isFailure) {
                        _operationStatus.value = "ERROR: Failed to restart TV Home launcher: ${startRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _appliedThemeName.value = themeName
                    _operationStatus.value = "SUCCESS: Theme '$themeName' applied visibly to TV Home!"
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
                    if (!addon.isAvailable) {
                        _operationStatus.value = "Add-on '${addon.title}' is not bundled. Build or acquire its APK first."
                        return@withContext
                    }

                    if (addon.name == "clock-dream") {
                        _operationStatus.value = "Clock Screensaver is built into TV Home! Ensure TV Home launcher is installed under Style > Launcher."
                        return@withContext
                    }

                    val context = getApplication<Application>()
                    val assetFileName = when (addon.packageName) {
                        "io.github.justinnewman.bluetoothtoggle" -> "bluetooth-toggle.apk"
                        else -> "${addon.name}.apk"
                    }

                    val extractRes = AssetUtils.extractAssetToCache(context, assetFileName)
                    if (extractRes.isFailure) {
                        _operationStatus.value = "ERROR: Add-on APK '$assetFileName' not found in assets."
                        return@withContext
                    }

                    val apkFile = extractRes.getOrThrow()
                    val stagedPath = "/data/local/tmp/$assetFileName"

                    _operationStatus.value = "Transferring add-on '${addon.title}' (${apkFile.length()} bytes)..."
                    val pushRes = apkFile.inputStream().use { stream ->
                        sessionManager.pushFile(stream, apkFile.length(), stagedPath)
                    }

                    if (pushRes.isFailure) {
                        apkFile.delete()
                        _operationStatus.value = "Failed to push $assetFileName to TV: ${pushRes.exceptionOrNull()?.localizedMessage}"
                        return@withContext
                    }

                    _operationStatus.value = "Installing add-on '${addon.title}'..."
                    val installResult = sessionManager.executeCommand("pm install -r $stagedPath", isReadOnly = false)

                    sessionManager.executeCommand("rm -f $stagedPath", isReadOnly = false)
                    apkFile.delete()

                    installResult.fold(
                        onSuccess = { output ->
                            if (output.contains("Success", ignoreCase = true)) {
                                _operationStatus.value = "SUCCESS: Add-on '${addon.title}' installed successfully!"
                                refreshAddons(sessionManager.connectionState.value)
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
            withContext(Dispatchers.IO) {
                try {
                    // Check if package actually exists on TV first
                    val pkgCheck = sessionManager.executeCommand("pm list packages ${addon.packageName}")
                    if (pkgCheck.isFailure || !pkgCheck.getOrDefault("").contains(addon.packageName)) {
                        _operationStatus.value = "Add-on '${addon.title}' (${addon.packageName}) is not currently installed on TV."
                        refreshAddons(sessionManager.connectionState.value)
                        return@withContext
                    }

                    var result = sessionManager.executeCommand("pm uninstall ${addon.packageName}", isReadOnly = false)
                    if (result.isFailure || result.getOrDefault("").contains("DELETE_FAILED")) {
                        // Fallback attempt with --user 0
                        result = sessionManager.executeCommand("pm uninstall --user 0 ${addon.packageName}", isReadOnly = false)
                    }

                    result.fold(
                        onSuccess = { output ->
                            _operationStatus.value = "Add-on '${addon.title}' uninstall output: ${output.trim()}"
                            refreshAddons(sessionManager.connectionState.value)
                        },
                        onFailure = { error ->
                            _operationStatus.value = "Failed to uninstall ${addon.title}: ${error.localizedMessage}"
                        }
                    )
                } catch (e: Exception) {
                    _operationStatus.value = "Uninstall exception: ${e.localizedMessage}"
                }
            }
        }
    }
}
