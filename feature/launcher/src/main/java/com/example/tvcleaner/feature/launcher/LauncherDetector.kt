package com.example.tvcleaner.feature.launcher

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LauncherApp(
    val packageName: String,
    val label: String,
    val isStock: Boolean = false
)

enum class VendorRestriction {
    NONE,
    CVTE_BOARD,
    TCL_PLACEHOLDER,
    TIVO_SPECIAL,
    GOOGLE_TV_SETUPWRAITH
}

object LauncherDetector {

    private val STOCK_LAUNCHERS = setOf(
        "com.google.android.tv.launcher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher"
    )

    suspend fun detectActiveHome(adbTransport: AdbTransport): Result<String> = withContext(Dispatchers.IO) {
        val res = adbTransport.shell("cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME")
        res.map { output ->
            val lines = output.lineSequence().toList()
            val nameLine = lines.find { it.trim().startsWith("name=") }
            nameLine?.substringAfter("name=")?.trim() ?: "Unknown"
        }
    }

    suspend fun detectInstalledLaunchers(adbTransport: AdbTransport, manufacturer: String = ""): Result<List<LauncherApp>> = withContext(Dispatchers.IO) {
        val res = adbTransport.shell("pm list packages")
        res.map { output ->
            val allPkgs = output.lineSequence()
                .filter { it.startsWith("package:") }
                .map { it.removePrefix("package:").trim() }
                .toList()

            val found = mutableListOf<LauncherApp>()

            // Check for stock
            STOCK_LAUNCHERS.forEach { stockPkg ->
                if (allPkgs.contains(stockPkg)) {
                    val label = when (stockPkg) {
                        "com.google.android.apps.tv.launcherx" -> "Google TV Launcher"
                        "com.google.android.tv.launcher" -> "Android TV Launcher"
                        else -> "Stock Leanback Launcher"
                    }
                    found.add(LauncherApp(stockPkg, label, true))
                }
            }

            // Check for custom
            if (allPkgs.contains("com.gathin.tvhome")) {
                found.add(LauncherApp("com.gathin.tvhome", "Custom TV Home Launcher", false))
            }

            found
        }
    }

    fun detectVendorRestriction(manufacturer: String, installedPackages: List<String>): VendorRestriction {
        val m = manufacturer.lowercase()
        val pkgs = installedPackages.toSet()

        return when {
            pkgs.any { it.startsWith("com.cvte.") } -> VendorRestriction.CVTE_BOARD
            m.contains("tcl") && pkgs.contains("com.tcl.waterfall") -> VendorRestriction.TCL_PLACEHOLDER
            pkgs.contains("com.tivo.tv.launcher") -> VendorRestriction.TIVO_SPECIAL
            pkgs.contains("com.google.android.tv.setupwraith") || pkgs.contains("com.google.android.tungsten.setupwraith") -> VendorRestriction.GOOGLE_TV_SETUPWRAITH
            else -> VendorRestriction.NONE
        }
    }
}
