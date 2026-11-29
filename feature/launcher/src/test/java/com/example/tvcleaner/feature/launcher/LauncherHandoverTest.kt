package com.example.tvcleaner.feature.launcher

import com.example.tvcleaner.core.adb.FakeAdbTransport
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherHandoverTest {

    @Test
    fun testDetectVendorRestrictions() {
        val cvtePackages = listOf("com.cvte.tv.launcher", "com.google.android.tvlauncher")
        val cvteRes = LauncherDetector.detectVendorRestriction("TCL", cvtePackages)
        assertEquals(VendorRestriction.CVTE_BOARD, cvteRes)

        val tivoPackages = listOf("com.tivo.atom", "com.tivo.sageservice")
        val tivoRes = LauncherDetector.detectVendorRestriction("TiVo", tivoPackages)
        assertEquals(VendorRestriction.TIVO_SPECIAL, tivoRes)
    }

    @Test
    fun testHomeGuardPreventsDisablingWhenNotActive() {
        val fakeTransport = FakeAdbTransport()
        val engine = LauncherHandoverEngine()

        val disableResult = runBlocking {
            engine.safelyDisableStockLauncher("com.google.android.tvlauncher", "com.gathin.tvhome", fakeTransport)
        }

        assertTrue(disableResult.isFailure)
        assertTrue(disableResult.exceptionOrNull() is IllegalStateException)
    }
}
