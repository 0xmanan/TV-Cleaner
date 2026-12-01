package com.example.tvcleaner.feature.launcher

object AddonRepository {

    val UPSTREAM_ADDONS = listOf(
        AddonItem(
            name = "bluetooth-toggle",
            packageName = "io.github.justinnewman.bluetoothtoggle",
            title = "Bluetooth Toggle Tile",
            description = "Quick toggle switch card for Bluetooth power status on TV Home",
            version = "1.0.0",
            category = "Hardware & Peripherals",
            isInstalled = false,
            isAvailable = true
        ),
        AddonItem(
            name = "clock-dream",
            packageName = "com.gathin.tvhome",
            title = "Clock Screensaver (Built-in)",
            description = "Ambient OLED/LCD clock screensaver dream service built into TV Home",
            version = "3.6.0",
            category = "Personalization",
            isInstalled = false,
            isAvailable = true
        ),
        AddonItem(
            name = "ad-blocking",
            packageName = "io.github.maxhayim.adblocking",
            title = "Ad Blocking Control Tile",
            description = "Configures network-wide DNS ad blocking via Pi-hole or AdGuard Home on your local network (Requires building APK)",
            version = "1.0.0",
            category = "Privacy & Security",
            isInstalled = false,
            isAvailable = false
        ),
        AddonItem(
            name = "airplay-status",
            packageName = "io.github.maxhayim.airplaystatus",
            title = "AirPlay Status Tile",
            description = "AirPlay receiver status and connection tile for TV Home (Requires building APK)",
            version = "1.0.0",
            category = "Connectivity",
            isInstalled = false,
            isAvailable = false
        ),
        AddonItem(
            name = "bluetooth-connect",
            packageName = "com.gathin.btconnect",
            title = "Bluetooth Connect Tile",
            description = "One-click Bluetooth device connection shortcut card (Requires building APK)",
            version = "1.0.0",
            category = "Hardware & Peripherals",
            isInstalled = false,
            isAvailable = false
        )
    )
}
