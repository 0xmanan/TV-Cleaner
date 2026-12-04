package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceInfoTest {

    @Test
    fun testDeviceInfoAndroidVersionFormatting() {
        val devInfo = DeviceInfo(
            id = "test:5555",
            manufacturer = "TCL",
            model = "Smart TV",
            sdk = 30,
            androidVersion = "11",
            firmware = "RP1A.200622.001",
            endpoint = "127.0.0.1:5555"
        )
        assertEquals("11", devInfo.androidVersion)
        assertEquals(30, devInfo.sdk)
    }
}
