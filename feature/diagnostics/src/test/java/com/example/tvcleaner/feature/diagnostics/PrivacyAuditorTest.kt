package com.example.tvcleaner.feature.diagnostics

import com.example.tvcleaner.core.adb.FakeAdbTransport
import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyAuditorTest {

    @Test
    fun testPrivacyAuditDetectsTelemetryPackages() {
        val fakeTransport = FakeAdbTransport()
        val packages = listOf(
            PackageItem("com.google.android.gms.analytics", "Analytics", true, true, "system", PackageAction.KEEP),
            PackageItem("com.tcl.telemetry", "TCL Telemetry", true, true, "system", PackageAction.DISABLE),
            PackageItem("com.example.safeapp", "Safe App", false, true, "user", PackageAction.KEEP)
        )

        val report = runBlocking {
            PrivacyAuditor.auditPrivacy(fakeTransport, packages)
        }

        assertEquals(3, report.totalPackagesScanned)
        assertEquals(2, report.telemetryPackagesCount)
        assertTrue(report.telemetryPackages.contains("com.google.android.gms.analytics"))
        assertTrue(report.telemetryPackages.contains("com.tcl.telemetry"))
    }

    @Test
    fun testFirmwareDriftDetection() {
        val baseline = FirmwareProfile("TCL", "55Q650G", "11", 30, "V8-R51MT05-LF1V001", "TCL/55Q650G/11")
        val currentWithDrift = FirmwareProfile("TCL", "55Q650G", "12", 31, "V8-R51MT05-LF1V002", "TCL/55Q650G/12")

        val report = FirmwareDriftDetector.detectDrift(baseline, currentWithDrift)

        assertTrue(report.isDriftDetected)
        assertEquals(3, report.changes.size)
    }
}
