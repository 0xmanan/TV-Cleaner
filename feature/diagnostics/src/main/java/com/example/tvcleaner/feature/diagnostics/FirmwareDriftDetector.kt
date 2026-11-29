package com.example.tvcleaner.feature.diagnostics

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FirmwareDriftDetector {

    suspend fun captureProfile(adbTransport: AdbTransport): FirmwareProfile = withContext(Dispatchers.IO) {
        val displayId = adbTransport.shell("getprop ro.build.display.id").getOrDefault("Unknown Build").trim()
        val release = adbTransport.shell("getprop ro.build.version.release").getOrDefault("11").trim()
        val sdk = adbTransport.shell("getprop ro.build.version.sdk").getOrDefault("30").trim().toIntOrNull() ?: 30
        val model = adbTransport.shell("getprop ro.product.model").getOrDefault("Android TV").trim()
        val manu = adbTransport.shell("getprop ro.product.manufacturer").getOrDefault("Unknown").trim()
        val fingerprint = adbTransport.shell("getprop ro.build.fingerprint").getOrDefault("Unknown").trim()

        FirmwareProfile(
            manufacturer = manu,
            model = model,
            androidVersion = release,
            sdkVersion = sdk,
            buildDisplayId = displayId,
            fingerprint = fingerprint
        )
    }

    fun detectDrift(baseline: FirmwareProfile, current: FirmwareProfile): DriftReport {
        val changes = mutableListOf<String>()

        if (baseline.buildDisplayId != current.buildDisplayId) {
            changes.add("Build ID changed from '${baseline.buildDisplayId}' to '${current.buildDisplayId}'")
        }
        if (baseline.fingerprint != current.fingerprint) {
            changes.add("Build Fingerprint updated")
        }
        if (baseline.sdkVersion != current.sdkVersion) {
            changes.add("Android SDK upgraded from ${baseline.sdkVersion} to ${current.sdkVersion}")
        }

        return DriftReport(
            isDriftDetected = changes.isNotEmpty(),
            changes = changes
        )
    }
}
