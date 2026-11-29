package com.example.tvcleaner.core.operations

import com.example.tvcleaner.core.adb.AdbTransport
import com.example.tvcleaner.core.data.db.DeviceSnapshotDao
import com.example.tvcleaner.core.data.db.DeviceSnapshotEntity
import com.example.tvcleaner.core.data.db.OperationJournalDao
import com.example.tvcleaner.core.data.db.OperationJournalEntity
import com.example.tvcleaner.core.model.DeviceInfo
import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

data class ExecutionProgress(
    val currentStep: Int,
    val totalSteps: Int,
    val currentPackage: String,
    val status: String
)

class DebloatExecutionEngine(
    private val snapshotDao: DeviceSnapshotDao,
    private val journalDao: OperationJournalDao
) {
    private val _progress = MutableStateFlow<ExecutionProgress?>(null)
    val progress: StateFlow<ExecutionProgress?> = _progress.asStateFlow()

    suspend fun executePlan(
        deviceInfo: DeviceInfo,
        allPackages: List<PackageItem>,
        plan: ChangePlan,
        adbTransport: AdbTransport
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val snapshotId = UUID.randomUUID().toString()
            val timestamp = System.currentTimeMillis()

            val snapshotEntity = DeviceSnapshotEntity(
                snapshotId = snapshotId,
                timestamp = timestamp,
                deviceId = deviceInfo.id,
                packageCount = allPackages.size,
                packagesJson = allPackages.joinToString(";") { "${it.packageName}:${if (it.isEnabled) "enabled" else "disabled"}" },
                homeActivity = null,
                animationScalesJson = "{}"
            )
            snapshotDao.insertSnapshot(snapshotEntity)

            val executableItems = plan.items.filter { !it.isProtected && (it.requestedAction == PackageAction.DISABLE || it.requestedAction == PackageAction.KEEP) }
            val totalSteps = executableItems.size

            if (totalSteps == 0) {
                return@withContext Result.success(snapshotId)
            }

            for ((index, item) in executableItems.withIndex()) {
                val preState = if (item.isEnabled) "enabled" else "disabled"
                val journal = OperationJournalEntity(
                    snapshotId = snapshotId,
                    timestamp = System.currentTimeMillis(),
                    packageName = item.packageName,
                    action = item.requestedAction.name,
                    preState = preState,
                    postState = "pending",
                    status = "PENDING"
                )
                val journalId = journalDao.insertJournal(journal)

                _progress.value = ExecutionProgress(index + 1, totalSteps, item.packageName, "Executing ${item.requestedAction.name}")

                val cmd = when (item.requestedAction) {
                    PackageAction.DISABLE -> "pm disable-user --user 0 ${item.packageName}"
                    PackageAction.KEEP -> "pm enable ${item.packageName}"
                    else -> continue
                }

                val shellResult = adbTransport.shell(cmd)

                if (shellResult.isFailure) {
                    journalDao.updateJournal(journal.copy(journalId = journalId, status = "FAILED"))
                    _progress.value = null
                    return@withContext Result.failure(shellResult.exceptionOrNull() ?: Exception("ADB command failed on ${item.packageName}"))
                }

                val verifyResult = adbTransport.shell("pm list packages -d")
                val disabledList = verifyResult.getOrDefault("")
                val isDisabledNow = disabledList.contains("package:${item.packageName}")

                val expectedDisabled = item.requestedAction == PackageAction.DISABLE
                if (isDisabledNow != expectedDisabled) {
                    journalDao.updateJournal(journal.copy(journalId = journalId, status = "FAILED"))
                    _progress.value = null
                    return@withContext Result.failure(IllegalStateException("Verification failed for package ${item.packageName}: state on TV did not match requested change!"))
                }

                val postState = if (isDisabledNow) "disabled" else "enabled"
                journalDao.updateJournal(journal.copy(journalId = journalId, postState = postState, status = "SUCCESS"))
            }

            _progress.value = null
            Result.success(snapshotId)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }
}
