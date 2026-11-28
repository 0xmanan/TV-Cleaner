package com.example.tvcleaner.core.catalog

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem

object CatalogParser {
    private val protectedPackages = setOf(
        "android",
        "com.android.settings",
        "com.android.systemui",
        "com.google.android.tv.launcher",
        "com.google.android.katniss",
        "com.google.android.tv.setupwraith",
        "com.google.android.packageinstaller"
    )

    fun parsePackage(packageName: String, isSystem: Boolean, isEnabled: Boolean = true): PackageItem {
        val action = when {
            protectedPackages.contains(packageName) || packageName.contains("launcher") || packageName.contains("settings") -> PackageAction.PROTECTED
            packageName.contains("bloat") || packageName.endsWith(".ads") || packageName.endsWith(".telemetry") -> PackageAction.DISABLE
            else -> PackageAction.KEEP
        }
        return PackageItem(
            packageName = packageName,
            label = packageName.substringAfterLast('.'),
            isSystem = isSystem,
            isEnabled = isEnabled,
            category = if (isSystem) "system" else "third_party",
            recommendation = action
        )
    }
}
