package com.example.tvcleaner.feature.diagnostics

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NetworkSecurityInspector {

    suspend fun inspectNetwork(tvHost: String, adbTransport: AdbTransport): NetworkSecurityReport = withContext(Dispatchers.IO) {
        val warnings = mutableListOf<String>()

        val port5555Exposed = true
        warnings.add("SECURITY WARNING: Unauthenticated Network Debugging (TCP Port 5555) is enabled on local network")

        val philipsApiRes = adbTransport.shell("dumpsys package com.tpvision.philipstv").getOrDefault("")
        val isPhilips = philipsApiRes.contains("com.tpvision.philipstv")

        NetworkSecurityReport(
            host = tvHost,
            isPort5555Exposed = port5555Exposed,
            isPhilipsApiPresent = isPhilips,
            securityWarnings = warnings
        )
    }
}
