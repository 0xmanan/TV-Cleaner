package com.example.tvcleaner.feature.diagnostics

import com.example.tvcleaner.core.adb.AdbTransport
import com.example.tvcleaner.core.model.PackageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PrivacyAuditor {

    val KNOWN_TRACKER_PATTERNS = listOf(
        "telemetry",
        "analytics",
        "metrics",
        "tracker",
        "crashlytics",
        "adjust.sdk",
        "mipush",
        "facebook.katana",
        "amazon.device.sale",
        "tcl.telemetry"
    )

    suspend fun auditPrivacy(
        adbTransport: AdbTransport,
        packages: List<PackageItem>
    ): PrivacyAuditReport = withContext(Dispatchers.IO) {
        val telemetryPackages = packages.filter { pkg ->
            val lower = pkg.packageName.lowercase()
            KNOWN_TRACKER_PATTERNS.any { pattern -> lower.contains(pattern) }
        }.map { it.packageName }

        val totalScanned = packages.size
        val telemetryCount = telemetryPackages.size

        val privacyScore = if (totalScanned == 0) 100 else {
            val ratio = telemetryCount.toFloat() / totalScanned.toFloat()
            ((1.0f - ratio) * 100).toInt().coerceIn(0, 100)
        }

        val riskLevel = when {
            privacyScore >= 85 -> "LOW_RISK"
            privacyScore >= 65 -> "MODERATE_RISK"
            else -> "HIGH_RISK"
        }

        PrivacyAuditReport(
            privacyScore = privacyScore,
            totalPackagesScanned = totalScanned,
            telemetryPackagesCount = telemetryCount,
            telemetryPackages = telemetryPackages,
            riskLevel = riskLevel
        )
    }
}
