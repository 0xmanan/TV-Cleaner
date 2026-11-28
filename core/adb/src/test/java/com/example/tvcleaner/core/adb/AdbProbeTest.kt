package com.example.tvcleaner.core.adb

import org.junit.Assert.assertEquals
import org.junit.Test

class AdbProbeTest {
    @Test
    fun testParsePackageList() {
        val raw = """
            package:com.google.android.tv.launcher
            package:com.example.bloatware
            package:android
        """.trimIndent()

        val items = AdbProbeManager.parsePackageListOutput(raw)
        assertEquals(3, items.size)
        assertEquals("com.google.android.tv.launcher", items[0].packageName)
        assertEquals("com.example.bloatware", items[1].packageName)
    }
}
