package com.example.tvcleaner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.data.db.DeviceSnapshotEntity
import com.example.tvcleaner.core.data.db.TvCleanerDatabase
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.PackageAction
import com.example.tvcleaner.core.model.PackageItem
import com.example.tvcleaner.core.operations.BackupManager
import com.example.tvcleaner.core.operations.ChangePlan
import com.example.tvcleaner.core.operations.ChangePlanner
import com.example.tvcleaner.core.operations.DebloatExecutionEngine
import com.example.tvcleaner.core.operations.ExecutionProgress
import com.example.tvcleaner.core.operations.RollbackEngine
import com.example.tvcleaner.core.operations.SafetyPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DebloatViewModel(application: Application) : AndroidViewModel(application) {

    private val db = TvCleanerDatabase.getInstance(application)
    private val snapshotDao = db.deviceSnapshotDao()
    private val journalDao = db.operationJournalDao()

    private val executionEngine = DebloatExecutionEngine(snapshotDao, journalDao)
    private val rollbackEngine = RollbackEngine(snapshotDao, journalDao)
    private val sessionManager = AdbSessionManager.getInstance(application)

    val snapshotsFlow = snapshotDao.getAllSnapshots()

    private val _requestedActions = MutableStateFlow<Map<String, PackageAction>>(emptyMap())
    val requestedActions: StateFlow<Map<String, PackageAction>> = _requestedActions.asStateFlow()

    private val _changePlan = MutableStateFlow<ChangePlan?>(null)
    val changePlan: StateFlow<ChangePlan?> = _changePlan.asStateFlow()

    val executionProgress: StateFlow<ExecutionProgress?> = executionEngine.progress

    private val _operationStatus = MutableStateFlow<String?>(null)
    val operationStatus: StateFlow<String?> = _operationStatus.asStateFlow()

    fun updateAction(packageName: String, action: PackageAction) {
        if (SafetyPolicy.isProtected(packageName)) return
        val current = _requestedActions.value.toMutableMap()
        current[packageName] = action
        _requestedActions.value = current
    }

    fun prepareChangePlan(packages: List<PackageItem>) {
        val plan = ChangePlanner.generateChangePlan(packages, _requestedActions.value)
        _changePlan.value = plan
    }

    fun dismissChangePlan() {
        _changePlan.value = null
    }

    fun executePlan(connectionState: ConnectionState) {
        val connectedState = connectionState as? ConnectionState.Connected ?: return
        val plan = _changePlan.value ?: return

        viewModelScope.launch {
            val result = executionEngine.executePlan(
                deviceInfo = connectedState.deviceInfo,
                allPackages = connectedState.packages,
                plan = plan,
                adbTransport = sessionManager.getTransport()
            )
            result.fold(
                onSuccess = { snapshotId ->
                    _operationStatus.value = "Debloat plan executed successfully! Snapshot ID: $snapshotId"
                    _changePlan.value = null
                    _requestedActions.value = emptyMap()
                },
                onFailure = { error ->
                    _operationStatus.value = "Debloat execution failed: ${error.localizedMessage}"
                }
            )
        }
    }

    fun createManualBackup(connectionState: ConnectionState) {
        val connected = connectionState as? ConnectionState.Connected ?: run {
            _operationStatus.value = "Error: Cannot create manual backup when disconnected"
            return
        }

        viewModelScope.launch {
            val transport = sessionManager.getTransport()
            val freshDisabledRes = transport.shell("pm list packages -d")

            if (freshDisabledRes.isFailure) {
                _operationStatus.value = "Failed to query fresh package states before backup: ${freshDisabledRes.exceptionOrNull()?.localizedMessage}"
                return@launch
            }

            val disabledSet = freshDisabledRes.getOrThrow().lineSequence()
                .filter { it.trim().startsWith("package:") }
                .map { it.trim().removePrefix("package:") }
                .toSet()

            val snapshotId = "manual-snapshot-${System.currentTimeMillis()}"
            val packagesJson = connected.packages.joinToString(";") {
                val isCurrentlyEnabled = !disabledSet.contains(it.packageName)
                "${it.packageName}:${if (isCurrentlyEnabled) "enabled" else "disabled"}"
            }

            val snapshot = DeviceSnapshotEntity(
                snapshotId = snapshotId,
                timestamp = System.currentTimeMillis(),
                deviceId = connected.deviceInfo.endpoint,
                packageCount = connected.packages.size,
                packagesJson = packagesJson,
                homeActivity = null
            )

            snapshotDao.insertSnapshot(snapshot)
            _operationStatus.value = "Manual pre-cleanup snapshot created successfully! (${connected.packages.size} packages backed up)"
        }
    }

    fun rollback(snapshotId: String, currentEndpoint: String) {
        viewModelScope.launch {
            _operationStatus.value = "Rolling back snapshot $snapshotId..."
            val result = rollbackEngine.rollbackSnapshot(snapshotId, sessionManager.getTransport(), currentEndpoint)
            result.fold(
                onSuccess = {
                    _operationStatus.value = "Snapshot $snapshotId rolled back successfully!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Rollback failed: ${error.localizedMessage}"
                }
            )
        }
    }

    fun exportBackup(snapshot: DeviceSnapshotEntity): String {
        return BackupManager.exportSnapshotToJson(snapshot)
    }

    fun importBackup(jsonString: String) {
        viewModelScope.launch {
            val result = BackupManager.importSnapshotFromJson(jsonString)
            result.fold(
                onSuccess = { entity ->
                    snapshotDao.insertSnapshot(entity)
                    _operationStatus.value = "Backup imported successfully!"
                },
                onFailure = { error ->
                    _operationStatus.value = "Import backup failed: ${error.localizedMessage}"
                }
            )
        }
    }
}
