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

            val journals = journalDao.getJournalsBySnapshot(snapshotId)
            val successfulJournals = journals.filter { it.status == "SUCCESS" }

            for (journal in successfulJournals) {
                val restoreCmd = if (journal.preState == "enabled") {
                    "pm enable ${journal.packageName}"
                } else {
                    "pm disable-user --user 0 ${journal.packageName}"
                }

                val result = adbTransport.shell(restoreCmd)
                if (result.isFailure) {
                    return@withContext Result.failure(result.exceptionOrNull() ?: Exception("Failed to rollback ${journal.packageName}"))
                }

                journalDao.updateJournal(
                    journal.copy(
                        postState = journal.preState,
                        status = "ROLLED_BACK"
                    )
                )
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
