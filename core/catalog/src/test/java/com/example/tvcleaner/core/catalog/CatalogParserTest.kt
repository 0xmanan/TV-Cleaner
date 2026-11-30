package com.example.tvcleaner.core.catalog

import com.example.tvcleaner.core.model.PackageAction
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogParserTest {
    @Test
    fun testParsePackageRecommendation() {
        val launcherPkg = CatalogParser.parsePackage("com.google.android.tv.launcher", true)
        assertEquals(PackageAction.PROTECTED, launcherPkg.recommendation)

        val telemetryPkg = CatalogParser.parsePackage("com.tcl.telemetry", true)
        assertEquals(PackageAction.DISABLE, telemetryPkg.recommendation)

        val sambaPkg = CatalogParser.parsePackage("com.samba.ssm", true)
        assertEquals(PackageAction.DISABLE, sambaPkg.recommendation)

        val unknownPkg = CatalogParser.parsePackage("com.example.unknown", true)
        assertEquals(PackageAction.UNKNOWN, unknownPkg.recommendation)
    }
}
