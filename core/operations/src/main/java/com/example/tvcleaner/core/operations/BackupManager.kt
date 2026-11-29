package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.data.db.DeviceSnapshotEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SnapshotBackupDto(
    val snapshotId: String,
    val timestamp: Long,
    val deviceId: String,
    val packageCount: Int,
    val packagesJson: String,
    val homeActivity: String? = null,
    val animationScalesJson: String = "{}"
)

object BackupManager {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    fun exportSnapshotToJson(entity: DeviceSnapshotEntity): String {
        val dto = SnapshotBackupDto(
            snapshotId = entity.snapshotId,
            timestamp = entity.timestamp,
            deviceId = entity.deviceId,
            packageCount = entity.packageCount,
            packagesJson = entity.packagesJson,
            homeActivity = entity.homeActivity,
            animationScalesJson = entity.animationScalesJson
        )
        return json.encodeToString(SnapshotBackupDto.serializer(), dto)
    }

    fun importSnapshotFromJson(jsonString: String): Result<DeviceSnapshotEntity> {
        return try {
            val dto = json.decodeFromString(SnapshotBackupDto.serializer(), jsonString)
            require(dto.snapshotId.isNotBlank()) { "Invalid backup JSON: snapshotId is blank" }
            require(dto.packagesJson.isNotBlank()) { "Invalid backup JSON: packagesJson is blank" }

            val entity = DeviceSnapshotEntity(
                snapshotId = dto.snapshotId,
                timestamp = dto.timestamp,
                deviceId = dto.deviceId,
                packageCount = dto.packageCount,
                packagesJson = dto.packagesJson,
                homeActivity = dto.homeActivity,
                animationScalesJson = dto.animationScalesJson
            )
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
