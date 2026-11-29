package com.example.tvcleaner.feature.diagnostics

data class PrivacyAuditReport(
    val privacyScore: Int,
    val totalPackagesScanned: Int,
    val telemetryPackagesCount: Int,
    val telemetryPackages: List<String>,
    val riskLevel: String
)

data class BenchmarkReport(
    val overallScore: Int,
    val cpuFrequencyMhz: Int,
    val totalRamMb: Int,
    val availableRamMb: Int,
    val freeStorageMb: Long,
    val uptimeSeconds: Long,
    val isBootComplete: Boolean
)

data class FirmwareProfile(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkVersion: Int,
    val buildDisplayId: String,
    val fingerprint: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DriftReport(
    val isDriftDetected: Boolean,
    val changes: List<String>
)

data class NetworkSecurityReport(
    val host: String,
    val isPort5555Exposed: Boolean,
    val isPhilipsApiPresent: Boolean,
    val securityWarnings: List<String>
)
