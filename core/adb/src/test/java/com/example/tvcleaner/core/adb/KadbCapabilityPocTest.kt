package com.example.tvcleaner.core.adb

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KadbCapabilityPocTest {

    @Test
    fun testDadbClassAvailable() {
        val dadbClass = Class.forName("dadb.Dadb")
        assertNotNull(dadbClass)
    }

    @Test
    fun testDadbApiSignaturesReflected() {
        val dadbClass = Class.forName("dadb.Dadb")
        val methodNames = dadbClass.methods.map { it.name }
        assertNotNull(methodNames)
        assertTrue(methodNames.contains("shell"))
    }
}
