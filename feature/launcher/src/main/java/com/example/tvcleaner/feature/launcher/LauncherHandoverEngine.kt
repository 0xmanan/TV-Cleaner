package com.example.tvcleaner.feature.launcher

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class HandoverProgress(
    val step: Int,
    val totalSteps: Int,
    val message: String
)

class LauncherHandoverEngine {

    private val _progress = MutableStateFlow<HandoverProgress?>(null)
    val progress: StateFlow<HandoverProgress?> = _progress.asStateFlow()

    suspend fun stageAndInstallLauncher(stagedApkPath: String, adbTransport: AdbTransport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 4, "Staging launcher APK...")

            // Wait, we need to push it here ideally. But if it's already staged by the VM, we just install it.
            // M6.1: The caller is passing stagedApkPath. Let's just install it.
            _progress.value = HandoverProgress(2, 4, "Installing custom launcher...")
            val installRes = adbTransport.shell("pm install -r $stagedApkPath")
            if (installRes.isFailure || !installRes.getOrDefault("").contains("Success")) {
                return@withContext Result.failure(Exception("Installation failed: ${installRes.getOrDefault("")}"))
            }

            _progress.value = HandoverProgress(4, 4, "Launcher installed successfully!")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }

    suspend fun setDefaultHomeActivity(customActivityPath: String, adbTransport: AdbTransport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 2, "Setting default HOME activity...")
            val res = adbTransport.shell("cmd package set-home-activity $customActivityPath")
            if (res.isFailure) {
                return@withContext Result.failure(res.exceptionOrNull() ?: Exception("Failed to set home activity"))
            }

            _progress.value = HandoverProgress(2, 2, "Default HOME set.")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }

    suspend fun safelyDisableStockLauncher(stockLauncherPkg: String, customLauncherPkg: String, adbTransport: AdbTransport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 3, "Verifying Home Guard...")

            val activeHomeRes = LauncherDetector.detectActiveHome(adbTransport)
            if (activeHomeRes.isFailure || !activeHomeRes.getOrDefault("").contains(customLauncherPkg)) {
                return@withContext Result.failure(IllegalStateException("HOME GUARD BLOCK: Custom launcher is not the active default home. Stock launcher cannot be disabled."))
            }

            _progress.value = HandoverProgress(2, 3, "Disabling stock launcher...")
            val disableRes = adbTransport.shell("pm disable-user --user 0 $stockLauncherPkg")
            if (disableRes.isFailure) {
                return@withContext Result.failure(disableRes.exceptionOrNull() ?: Exception("Failed to disable stock launcher"))
            }

            _progress.value = HandoverProgress(3, 3, "Stock launcher disabled safely.")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }

    suspend fun restoreStockLauncher(stockLauncherPkg: String, stockLauncherActivity: String, adbTransport: AdbTransport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 3, "Re-enabling stock launcher...")
            val enableRes = adbTransport.shell("pm enable $stockLauncherPkg")
            if (enableRes.isFailure) {
                return@withContext Result.failure(enableRes.exceptionOrNull() ?: Exception("Failed to enable stock launcher"))
            }

            _progress.value = HandoverProgress(2, 3, "Restoring default HOME activity...")
            val homeRes = adbTransport.shell("cmd package set-home-activity $stockLauncherActivity")
            if (homeRes.isFailure) {
                return@withContext Result.failure(homeRes.exceptionOrNull() ?: Exception("Failed to restore home activity"))
            }

            _progress.value = HandoverProgress(3, 3, "Stock launcher restored successfully.")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }
}
