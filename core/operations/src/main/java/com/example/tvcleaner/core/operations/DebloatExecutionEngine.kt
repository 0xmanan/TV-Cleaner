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
            val executableItems = plan.items.filter {
                !it.isProtected && !SafetyPolicy.isProtected(it.packageName) && it.requestedAction == PackageAction.DISABLE && it.isEnabled
            }
            val totalSteps = executableItems.size

            if (totalSteps == 0) {
                return@withContext Result.failure(IllegalArgumentException("No package mutations selected in plan (only KEEP or PROTECTED requested)"))
            }

            // Fetch fresh state immediately prior to snapshot to ensure accuracy
            val freshDisabledRes = adbTransport.shell("pm list packages -d")
            if (freshDisabledRes.isFailure) {
                return@withContext Result.failure(IllegalStateException("Failed to query fresh package states before execution"))
            }
            val disabledSet = freshDisabledRes.getOrThrow().lineSequence()
                .filter { it.trim().startsWith("package:") }
                .map { it.trim().removePrefix("package:") }
                .toSet()

            val snapshotId = UUID.randomUUID().toString()
            val timestamp = System.currentTimeMillis()

            val packagesJson = allPackages.joinToString(";") {
                val isCurrentlyEnabled = !disabledSet.contains(it.packageName)
                "${it.packageName}:${if (isCurrentlyEnabled) "enabled" else "disabled"}"
            }

            val snapshotEntity = DeviceSnapshotEntity(
                snapshotId = snapshotId,
                timestamp = timestamp,
                deviceId = deviceInfo.endpoint,
                packageCount = allPackages.size,
                packagesJson = packagesJson,
                homeActivity = null,
                animationScalesJson = "{}"
            )
            snapshotDao.insertSnapshot(snapshotEntity)

            for ((index, item) in executableItems.withIndex()) {
                // Double check package identifier sanity
                if (!item.packageName.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
                    continue
                }

                val preState = if (disabledSet.contains(item.packageName)) "disabled" else "enabled"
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

                _progress.value = ExecutionProgress(index + 1, totalSteps, item.packageName, "Disabling ${item.label}")

                val cmd = "pm disable-user --user 0 ${item.packageName}"
                val shellResult = adbTransport.shell(cmd)

                if (shellResult.isFailure) {
                    journalDao.updateJournal(journal.copy(journalId = journalId, status = "FAILED"))
                    _progress.value = null
                    return@withContext Result.failure(shellResult.exceptionOrNull() ?: Exception("ADB command failed on ${item.packageName}"))
                }

                val verifyResult = adbTransport.shell("pm list packages -d")
                if (verifyResult.isFailure) {
                    journalDao.updateJournal(journal.copy(journalId = journalId, status = "FAILED"))
                    _progress.value = null
                    return@withContext Result.failure(IllegalStateException("Post-state verification query failed for package ${item.packageName}"))
                }

                val disabledList = verifyResult.getOrThrow()
                val isDisabledNow = disabledList.lineSequence().any { it.trim() == "package:${item.packageName}" }

                if (!isDisabledNow) {
                    journalDao.updateJournal(journal.copy(journalId = journalId, status = "FAILED"))
                    _progress.value = null
                    return@withContext Result.failure(IllegalStateException("Verification failed for package ${item.packageName}: application remained enabled on TV!"))
                }

                journalDao.updateJournal(journal.copy(journalId = journalId, postState = "disabled", status = "SUCCESS"))
            }

            _progress.value = null
            Result.success(snapshotId)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }
}
