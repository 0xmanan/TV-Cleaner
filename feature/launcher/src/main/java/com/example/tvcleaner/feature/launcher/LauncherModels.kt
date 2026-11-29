package com.example.tvcleaner.feature.launcher

enum class VendorRestriction {
    NONE,
    CVTE_BOARD,
    TIVO_SPECIAL,
    GOOGLE_TV_SETUPWRAITH,
    TCL_PLACEHOLDER
}

enum class HandoverState {
    IDLE,
    STAGING_APK,
    INSTALLING_LAUNCHER,
    SETTING_DEFAULT_HOME,
    VERIFYING_HOME_GUARD,
    DISABLING_STOCK_LAUNCHER,
    HANDOVER_COMPLETE,
    FAILED,
    RESTORING
}

data class LauncherApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isStockLauncher: Boolean,
    val isActiveHome: Boolean,
    val isCustomLauncher: Boolean
)
