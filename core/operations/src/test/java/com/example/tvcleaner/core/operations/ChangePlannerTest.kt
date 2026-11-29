package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangePlannerTest {

    @Test
    fun testProtectedPackageOverridesUserDisableRequest() {
        val packages = listOf(
            PackageItem("com.android.settings", "Settings", true, true, "system", PackageAction.PROTECTED),
            PackageItem("com.vendor.bloat", "Vendor Bloat", true, true, "bloat", PackageAction.DISABLE)
        )

        val userRequests = mapOf(
            "com.android.settings" to PackageAction.DISABLE,
            "com.vendor.bloat" to PackageAction.DISABLE
        )

        val plan = ChangePlanner.generateChangePlan(packages, userRequests)

        val settingsItem = plan.items.first { it.packageName == "com.android.settings" }
        assertTrue(settingsItem.isProtected)
        assertEquals(PackageAction.PROTECTED, settingsItem.requestedAction)

        val bloatItem = plan.items.first { it.packageName == "com.vendor.bloat" }
        assertEquals(PackageAction.DISABLE, bloatItem.requestedAction)
    }

    @Test
    fun testUnknownPackagesDefaultToKeep() {
        val packages = listOf(
            PackageItem("com.unknown.app", "Unknown App", false, true, "general", PackageAction.KEEP)
        )

        val plan = ChangePlanner.generateChangePlan(packages, emptyMap())
        assertEquals(0, plan.totalChangesCount)
    }
}
