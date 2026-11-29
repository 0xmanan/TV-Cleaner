package com.example.tvcleaner.feature.launcher

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LauncherDetector {

    val KNOWN_STOCK_LAUNCHERS = setOf(
        "com.google.android.tvlauncher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.mitv.tvhome",
        "com.droidlogic.mboxlauncher"
    )

    val CUSTOM_LAUNCHER = "com.gathin.tvhome"

    suspend fun detectActiveHome(adbTransport: AdbTransport): Result<String> = withContext(Dispatchers.IO) {
        val result = adbTransport.shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME")
        result.map { raw ->
            val candidate = raw.lineSequence().lastOrNull()?.trim() ?: ""
            if (candidate.contains("/")) candidate else "Unknown"
        }
    }

    suspend fun detectInstalledLaunchers(
        adbTransport: AdbTransport,
        manufacturer: String
    ): Result<List<LauncherApp>> = withContext(Dispatchers.IO) {
        val activeHomeResult = detectActiveHome(adbTransport)
        val activeHome = activeHomeResult.getOrDefault("")

        val packagesResult = adbTransport.shell("pm list packages")
        packagesResult.map { raw ->
            val pkgList = raw.lineSequence()
                .filter { it.startsWith("package:") }
                .map { it.removePrefix("package:").trim() }
                .toList()

            pkgList.filter { pkg ->
                KNOWN_STOCK_LAUNCHERS.contains(pkg) ||
                        pkg == CUSTOM_LAUNCHER ||
                        pkg.contains("launcher") ||
                        pkg.startsWith("com.cvte.tv.launcher")
            }.map { pkg ->
                val isActive = activeHome.startsWith(pkg)
                val isStock = KNOWN_STOCK_LAUNCHERS.contains(pkg) || pkg.startsWith("com.cvte.tv.launcher")
                val isCustom = pkg == CUSTOM_LAUNCHER

                LauncherApp(
                    packageName = pkg,
                    activityName = if (isCustom) "$pkg/.MainActivity" else "$pkg/.HomeActivity",
                    label = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                    isStockLauncher = isStock,
                    isActiveHome = isActive,
                    isCustomLauncher = isCustom
                )
            }
        }
    }

    fun detectVendorRestriction(manufacturer: String, packageList: List<String>): VendorRestriction {
        if (packageList.any { it.startsWith("com.cvte.") }) {
            return VendorRestriction.CVTE_BOARD
        }
        if (packageList.contains("com.tivo.atom") || packageList.contains("com.tivo.sageservice")) {
            return VendorRestriction.TIVO_SPECIAL
        }
        if (packageList.contains("com.google.android.tungsten.setupwraith")) {
            return VendorRestriction.GOOGLE_TV_SETUPWRAITH
        }
        if (manufacturer.equals("TCL", ignoreCase = true)) {
            return VendorRestriction.TCL_PLACEHOLDER
        }
        return VendorRestriction.NONE
    }
}
