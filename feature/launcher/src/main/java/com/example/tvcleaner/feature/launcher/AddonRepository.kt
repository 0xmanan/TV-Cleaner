package com.example.tvcleaner.feature.launcher

object AddonRepository {

    val UPSTREAM_ADDONS = listOf(
        AddonItem(
            name = "ad-blocking",
            packageName = "io.github.maxhayim.adblocking",
            title = "Ad Blocking Tile",
            description = "Local on-device VPN ad blocking filter card for TV Home",
            version = "1.0.0",
            category = "Privacy & Security"
        ),
        AddonItem(
            name = "airplay-status",
            packageName = "io.github.maxhayim.airplaystatus",
            title = "AirPlay Status Tile",
            description = "AirPlay receiver status and connection tile for TV Home",
            version = "1.0.0",
            category = "Connectivity"
        ),
        AddonItem(
            name = "bluetooth-connect",
            packageName = "com.gathin.btconnect",
            title = "Bluetooth Connect Tile",
            description = "One-click Bluetooth device connection shortcut card",
            version = "1.0.0",
            category = "Hardware & Peripherals"
        ),
        AddonItem(
            name = "bluetooth-toggle",
            packageName = "com.gathin.bttoggle",
            title = "Bluetooth Toggle Tile",
            description = "Quick toggle switch card for Bluetooth power status",
            version = "1.0.0",
            category = "Hardware & Peripherals"
        ),
        AddonItem(
            name = "clock-dream",
            packageName = "com.gathin.clockdream",
            title = "Clock Screensaver",
            description = "Ambient OLED/LCD clock screensaver dream service",
            version = "1.0.0",
            category = "Personalization"
        )
    )
}
