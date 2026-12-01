package com.example.tvcleaner.feature.launcher

object LauncherMarketplaceRepository {

    val SUPPORTED_LAUNCHERS = listOf(
        LauncherDescriptor(
            id = "tvhome",
            name = "CleanYourTV Home",
            description = "Minimalist, fast, open-source Android TV launcher with customizable themes & dock",
            packageName = "com.gathin.tvhome",
            homeActivity = "com.gathin.tvhome/.MainActivity",
            settingsActivity = "com.gathin.tvhome/.LauncherSettingsActivity",
            version = "3.6",
            bundledAssetFileName = "tvhome.apk",
            isStock = false,
            supportsThemes = true,
            capabilities = listOf("Theme Engine", "Custom Wallpapers", "Fast Boot", "No Ads"),
            officialSource = "https://github.com/Gathin23/cleanyourtv",
            license = "GPL-3.0"
        ),
        LauncherDescriptor(
            id = "freemytv",
            name = "Free My TV",
            description = "Universal open-source TV launcher with boot-time checks, custom shortcuts & background service support",
            packageName = "io.freemytv",
            homeActivity = "io.freemytv/.HomeActivity",
            settingsActivity = "io.freemytv/.SettingsActivity",
            version = "1.2.0",
            bundledAssetFileName = "freemytv.apk",
            isStock = false,
            capabilities = listOf("Boot Checks", "Accessibility Service", "Shortcut Manager"),
            officialSource = "https://github.com/simbasjungles/free-my-tv",
            license = "MIT"
        ),
        LauncherDescriptor(
            id = "projectivy",
            name = "Projectivy Launcher",
            description = "Feature-rich Android TV launcher with custom categories, parental controls, and display settings",
            packageName = "com.spocky.projmenu",
            homeActivity = "com.spocky.projmenu/.MainActivity",
            version = "4.5.2",
            isStock = false,
            capabilities = listOf("Custom Channels", "Input Switching", "Parental Control"),
            officialSource = "https://play.google.com/store/apps/details?id=com.spocky.projmenu",
            license = "Proprietary / Freemium"
        ),
        LauncherDescriptor(
            id = "flauncher",
            name = "FLauncher",
            description = "Open-source Flutter-based launcher for Android TV with app categorization and wallpaper support",
            packageName = "me.sparker0i.flauncher",
            homeActivity = "me.sparker0i.flauncher/.MainActivity",
            version = "0.10.1",
            isStock = false,
            capabilities = listOf("Open Source", "App Categorization", "Custom Wallpapers"),
            officialSource = "https://gitlab.com/flauncher/flauncher",
            license = "GPL-3.0"
        ),
        LauncherDescriptor(
            id = "tvos",
            name = "tvOS Launcher",
            description = "Apple TV / tvOS styled sleek card layout launcher for Android TV",
            packageName = "com.techgenius.tvoslauncher",
            homeActivity = "com.techgenius.tvoslauncher/.MainActivity",
            version = "2.1.0",
            isStock = false,
            capabilities = listOf("tvOS UI", "Top Shelf Cards"),
            officialSource = "https://github.com/techgenius1/tvOS-Launcher",
            license = "MIT"
        ),
        LauncherDescriptor(
            id = "dispatch",
            name = "Dispatch Launcher",
            description = "Modern media-centric launcher integrating Plex, Jellyfin, and local library metadata",
            packageName = "com.dispatch.launcher",
            homeActivity = "com.dispatch.launcher/.MainActivity",
            version = "1.0.8",
            isStock = false,
            capabilities = listOf("Plex/Jellyfin Sync", "Hero Art", "Media Recommendations"),
            officialSource = "https://dispatchlauncher.com",
            license = "Proprietary"
        )
    )
}
