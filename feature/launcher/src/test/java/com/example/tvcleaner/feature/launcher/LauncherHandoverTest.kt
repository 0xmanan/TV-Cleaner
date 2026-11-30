package com.example.tvcleaner.feature.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherHandoverTest {

    @Test
    fun testDetectVendorRestrictions() {
        val tclRestriction = LauncherDetector.detectVendorRestriction("TCL", listOf("com.tcl.waterfall", "com.google.android.tv.launcher"))
        assertEquals(VendorRestriction.TCL_PLACEHOLDER, tclRestriction)

        val cvteRestriction = LauncherDetector.detectVendorRestriction("Generic", listOf("com.cvte.tv.launcher"))
        assertEquals(VendorRestriction.CVTE_BOARD, cvteRestriction)

        val setupwraithRestriction = LauncherDetector.detectVendorRestriction("Google", listOf("com.google.android.tungsten.setupwraith"))
        assertEquals(VendorRestriction.GOOGLE_TV_SETUPWRAITH, setupwraithRestriction)

        val noneRestriction = LauncherDetector.detectVendorRestriction("Sony", listOf("com.google.android.tv.launcher"))
        assertEquals(VendorRestriction.NONE, noneRestriction)
    }
}
