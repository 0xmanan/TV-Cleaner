package com.example.tvcleaner.core.catalog

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem

object CatalogParser {

    private data class PackageMetadata(
        val title: String,
        val category: String,
        val recommendation: PackageAction,
        val description: String,
        val cleanupReason: String,
        val riskAssessment: String
    )

    private val PROTECTED_SYSTEM_PACKAGES = setOf(
        "android",
        "com.android.settings",
        "com.android.systemui",
        "com.android.vending",
        "com.google.android.packageinstaller",
        "com.google.android.inputmethod.latin",
        "com.google.android.tungsten.setupwraith",
        "com.google.android.tv.setupwraith",
        "com.google.android.tv.launcher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.gathin.tvhome"
    )

    private val KNOWN_CATALOG: Map<String, PackageMetadata> = mapOf(
        "com.tcl.telemetry" to PackageMetadata(
            title = "TCL Telemetry Service",
            category = "OEM Telemetry & Analytics",
            recommendation = PackageAction.DISABLE,
            description = "Background telemetry collector for TCL Smart TVs.",
            cleanupReason = "Collects system usage logs and analytics in the background.",
            riskAssessment = "Safe to disable. Does not impact core TV controls, HDMI inputs, or streaming apps."
        ),
        "com.samba.ssm" to PackageMetadata(
            title = "Samba TV Interactive Service",
            category = "ACR & Advertising",
            recommendation = PackageAction.DISABLE,
            description = "Automated Content Recognition (ACR) ad targeting software.",
            cleanupReason = "Scans screen pixels in real-time to serve targeted ads and track viewing habits.",
            riskAssessment = "Safe to disable. Significantly improves TV response time and reduces network tracking."
        ),
        "com.samba.tv" to PackageMetadata(
            title = "Samba TV Analytics",
            category = "ACR & Advertising",
            recommendation = PackageAction.DISABLE,
            description = "Samba TV viewing statistics and ad tracker.",
            cleanupReason = "Background ad tracking and content recognition engine.",
            riskAssessment = "Safe to disable. Prevents viewing habit tracking."
        ),
        "com.tcl.partnercustomizer" to PackageMetadata(
            title = "TCL Partner Customizer",
            category = "OEM Bloatware",
            recommendation = PackageAction.DISABLE,
            description = "Pre-installs promotional third-party partner applications.",
            cleanupReason = "Pushes unwanted app suggestions and sponsored home rows.",
            riskAssessment = "Safe to disable. Prevents automatic installation of bloatware."
        ),
        "com.tcl.waterfall" to PackageMetadata(
            title = "TCL Channel Home Row",
            category = "OEM Launcher Content",
            recommendation = PackageAction.DISABLE,
            description = "TCL Channel free content feed on stock home screen.",
            cleanupReason = "Displays sponsored channel banners and background video previews.",
            riskAssessment = "Safe to disable if you do not watch TCL free ad-supported channels."
        ),
        "com.google.android.gms.analytics" to PackageMetadata(
            title = "Google Play Services Analytics",
            category = "Analytics",
            recommendation = PackageAction.DISABLE,
            description = "Google Play Services background usage statistics gatherer.",
            cleanupReason = "Reports app usage metrics to Google servers.",
            riskAssessment = "Safe to disable."
        ),
        "com.netflix.ninja" to PackageMetadata(
            title = "Netflix for Android TV",
            category = "Streaming & Media",
            recommendation = PackageAction.KEEP,
            description = "Official Netflix video streaming application.",
            cleanupReason = "User video streaming service.",
            riskAssessment = "Disable only if you do not use Netflix."
        ),
        "com.google.android.youtube.tv" to PackageMetadata(
            title = "YouTube for Android TV",
            category = "Streaming & Media",
            recommendation = PackageAction.KEEP,
            description = "Official YouTube video player for TV.",
            cleanupReason = "Primary video entertainment application.",
            riskAssessment = "Disable only if you do not use YouTube."
        ),
        "com.amazon.amazonvideo.livingroom" to PackageMetadata(
            title = "Prime Video",
            category = "Streaming & Media",
            recommendation = PackageAction.KEEP,
            description = "Amazon Prime Video streaming app.",
            cleanupReason = "User video streaming service.",
            riskAssessment = "Disable if unused."
        ),
        "com.android.settings" to PackageMetadata(
            title = "Android Settings",
            category = "System Core",
            recommendation = PackageAction.PROTECTED,
            description = "Core system settings and preferences menu.",
            cleanupReason = "Essential system menu.",
            riskAssessment = "PROTECTED: Disabling will render TV configuration inaccessible!"
        ),
        "com.android.systemui" to PackageMetadata(
            title = "System UI",
            category = "System Core",
            recommendation = PackageAction.PROTECTED,
            description = "Android System User Interface, volume bars, and status overlays.",
            cleanupReason = "Essential system UI layer.",
            riskAssessment = "PROTECTED: Disabling will cause immediate TV UI system crash!"
        )
    )

    fun parsePackage(packageName: String, isSystem: Boolean, isEnabled: Boolean = true): PackageItem {
        val known = KNOWN_CATALOG[packageName]
        if (known != null) {
            return PackageItem(
                packageName = packageName,
                label = known.title,
                isSystem = isSystem,
                isEnabled = isEnabled,
                category = known.category,
                recommendation = known.recommendation,
                description = known.description,
                cleanupReason = known.cleanupReason,
                riskAssessment = known.riskAssessment
            )
        }

        val isProtected = PROTECTED_SYSTEM_PACKAGES.contains(packageName) ||
                packageName.contains("launcher", ignoreCase = true) ||
                packageName.contains(".settings", ignoreCase = true) ||
                packageName.contains(".systemui", ignoreCase = true) ||
                packageName.contains(".packageinstaller", ignoreCase = true)

        val isKnownBloat = packageName.contains("telemetry", ignoreCase = true) ||
                packageName.contains("analytics", ignoreCase = true) ||
                packageName.contains("samba", ignoreCase = true) ||
                packageName.contains("bloat", ignoreCase = true) ||
                packageName.endsWith(".ads", ignoreCase = true)

        val recommendation = when {
            isProtected -> PackageAction.PROTECTED
            isKnownBloat -> PackageAction.DISABLE
            else -> PackageAction.KEEP
        }

        val defaultTitle = packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }

        return PackageItem(
            packageName = packageName,
            label = defaultTitle,
            isSystem = isSystem,
            isEnabled = isEnabled,
            category = if (isSystem) "System Applications" else "User Installed Applications",
            recommendation = recommendation,
            description = if (isSystem) "System application package." else "Third-party application.",
            cleanupReason = if (isKnownBloat) "Matches telemetry or advertisement pattern." else "Untouched by default.",
            riskAssessment = if (isProtected) "CRITICAL: System protected package." else "Review application before disabling."
        )
    }
}
