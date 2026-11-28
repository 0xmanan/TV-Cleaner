package com.example.tvcleaner.core.catalog

import com.example.tvcleaner.core.model.PackageAction
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogParserTest {
    @Test
    fun testParsePackageRecommendation() {
        val launcherPkg = CatalogParser.parsePackage("com.google.android.tv.launcher", true)
        assertEquals(PackageAction.PROTECTED, launcherPkg.recommendation)

        val bloatPkg = CatalogParser.parsePackage("com.example.bloatware", true)
        assertEquals(PackageAction.DISABLE, bloatPkg.recommendation)
    }
}
