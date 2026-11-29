package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.data.db.DeviceSnapshotEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun testExportAndImportSnapshotJsonWithoutCredentials() {
        val snapshot = DeviceSnapshotEntity(
            snapshotId = "test-snapshot-123",
            timestamp = 1700000000000L,
            deviceId = "192.168.1.50:5555",
            packageCount = 2,
            packagesJson = "com.google.android.tv.launcher:enabled;com.vendor.bloat:disabled",
            homeActivity = "com.google.android.tv.launcher/.MainActivity"
        )

        val jsonString = BackupManager.exportSnapshotToJson(snapshot)

        assertFalse(jsonString.contains("adbkey"))
        assertFalse(jsonString.contains("privateKey"))

        val importResult = BackupManager.importSnapshotFromJson(jsonString)
        assertTrue(importResult.isSuccess)

        val imported = importResult.getOrThrow()
        assertEquals(snapshot.snapshotId, imported.snapshotId)
        assertEquals(snapshot.packageCount, imported.packageCount)
        assertEquals(snapshot.packagesJson, imported.packagesJson)
    }
}
