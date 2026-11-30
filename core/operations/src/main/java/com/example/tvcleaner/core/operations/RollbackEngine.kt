package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.adb.AdbTransport
import com.example.tvcleaner.core.data.db.DeviceSnapshotDao
import com.example.tvcleaner.core.data.db.OperationJournalDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RollbackEngine(
    private val snapshotDao: DeviceSnapshotDao,
    private val journalDao: OperationJournalDao
) {
    suspend fun rollbackSnapshot(
        snapshotId: String,
        adbTransport: AdbTransport
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val snapshot = snapshotDao.getSnapshotById(snapshotId)
                ?: return@withContext Result.failure(IllegalArgumentException("Snapshot $snapshotId not found"))

            // Parse snapshot package states (pkgName -> "enabled"/"disabled")
            val targetStates = mutableMapOf<String, String>()
            if (!snapshot.packagesJson.isNullOrBlank()) {
                snapshot.packagesJson.split(";").forEach { entry ->
                    if (entry.contains(":")) {
                        val parts = entry.split(":")
                        targetStates[parts[0]] = parts[1]
                    }
                }
            }

            // Query current disabled packages on TV
            val disabledRes = adbTransport.shell("pm list packages -d")
            if (disabledRes.isFailure) {
                return@withContext Result.failure(IllegalStateException("Failed to query disabled packages on TV: ${disabledRes.exceptionOrNull()?.localizedMessage}"))
            }

            val disabledList = disabledRes.getOrThrow()
            val currentlyDisabledSet = disabledList.lineSequence()
                .filter { it.trim().startsWith("package:") }
                .map { it.trim().removePrefix("package:") }
                .toSet()

            for ((pkgName, targetState) in targetStates) {
                val isCurrentlyDisabled = currentlyDisabledSet.contains(pkgName)
                val shouldBeEnabled = targetState == "enabled"

                if (shouldBeEnabled && isCurrentlyDisabled) {
                    val enableRes = adbTransport.shell("pm enable $pkgName")
                    if (enableRes.isFailure) {
                        return@withContext Result.failure(IllegalStateException("Failed to re-enable package $pkgName during rollback: ${enableRes.exceptionOrNull()?.localizedMessage}"))
                    }
                } else if (!shouldBeEnabled && !isCurrentlyDisabled) {
                    val disableRes = adbTransport.shell("pm disable-user --user 0 $pkgName")
                    if (disableRes.isFailure) {
                        return@withContext Result.failure(IllegalStateException("Failed to disable package $pkgName during rollback: ${disableRes.exceptionOrNull()?.localizedMessage}"))
                    }
                }
            }

            // Verify post-restoration state
            val verifyRes = adbTransport.shell("pm list packages -d")
            if (verifyRes.isFailure) {
                return@withContext Result.failure(IllegalStateException("Post-rollback verification query failed"))
            }

            // Mark journals for this snapshot as ROLLED_BACK
            val journals = journalDao.getJournalsBySnapshot(snapshotId)
            for (j in journals) {
                journalDao.updateJournal(j.copy(status = "ROLLED_BACK"))
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
