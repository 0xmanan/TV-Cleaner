package com.example.tvcleaner.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "device_snapshots")
data class DeviceSnapshotEntity(
    @PrimaryKey
    val snapshotId: String,
    val timestamp: Long,
    val deviceId: String,
    val packageCount: Int,
    val packagesJson: String,
    val homeActivity: String? = null,
    val animationScalesJson: String = "{}"
)
