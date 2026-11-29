package com.example.tvcleaner.core.operations

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyPolicyTest {

    @Test
    fun testCoreAndroidPackagesAreProtected() {
        assertTrue(SafetyPolicy.isProtected("android"))
        assertTrue(SafetyPolicy.isProtected("com.android.systemui"))
        assertTrue(SafetyPolicy.isProtected("com.android.settings"))
        assertTrue(SafetyPolicy.isProtected("com.google.android.packageinstaller"))
        assertTrue(SafetyPolicy.isProtected("com.google.android.tungsten.setupwraith"))
    }

    @Test
    fun testProtectedLaunchersAreProtected() {
        assertTrue(SafetyPolicy.isProtected("com.google.android.tv.launcher"))
        assertTrue(SafetyPolicy.isProtected("com.google.android.tvlauncher"))
        assertTrue(SafetyPolicy.isProtected("com.gathin.tvhome"))
    }

    @Test
    fun testNonProtectedPackages() {
        assertFalse(SafetyPolicy.isProtected("com.vendor.bloatware"))
        assertFalse(SafetyPolicy.isProtected("com.amazon.amazonvideo.livingroom"))
    }
}
