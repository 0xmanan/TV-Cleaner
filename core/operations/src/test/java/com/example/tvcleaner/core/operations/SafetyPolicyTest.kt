package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyPolicyTest {
    @Test
    fun testSafetyPolicyGuards() {
        val setupWizard = PackageItem(
            packageName = "com.google.android.tungsten.setupwizard",
            label = "SetupWizard",
            isSystem = true,
            isEnabled = true,
            category = "system",
            recommendation = PackageAction.PROTECTED
        )
        assertFalse(SafetyPolicy.isSafeToDisable(setupWizard))

        val removableBloat = PackageItem(
            packageName = "com.vendor.bloat.ads",
            label = "Ads",
            isSystem = true,
            isEnabled = true,
            category = "bloat",
            recommendation = PackageAction.DISABLE
        )
        assertTrue(SafetyPolicy.isSafeToDisable(removableBloat))
    }
}
