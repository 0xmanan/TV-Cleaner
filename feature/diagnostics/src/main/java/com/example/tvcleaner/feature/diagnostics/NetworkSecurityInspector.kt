package com.example.tvcleaner.feature.diagnostics

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NetworkSecurityInspector {

    suspend fun inspectNetwork(tvHost: String, adbTransport: AdbTransport): NetworkSecurityReport = withContext(Dispatchers.IO) {
        val warnings = mutableListOf<String>()

        val isPort5555 = tvHost.endsWith(":5555") || !tvHost.contains(":")
        if (isPort5555) {
            warnings.add("SECURITY WARNING: Network Debugging on TCP Port 5555 is enabled. Unauthenticated local network clients can connect.")
        }

        val pkgResult = adbTransport.shell("pm list packages com.tpvision.philipstv")
        val isPhilips = pkgResult.isSuccess && pkgResult.getOrDefault("").contains("com.tpvision.philipstv")

        if (isPhilips) {
            warnings.add("Philips JointSPACE REST API package detected on device.")
        }

        NetworkSecurityReport(
            host = tvHost,
            isPort5555Exposed = isPort5555,
            isPhilipsApiPresent = isPhilips,
            securityWarnings = warnings
        )
    }
}
