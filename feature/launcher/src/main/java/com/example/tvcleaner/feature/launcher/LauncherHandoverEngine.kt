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
            _progress.value = HandoverProgress(1, 3, "Staging launcher APK...")
            _progress.value = HandoverProgress(2, 3, "Installing custom launcher...")
            val installRes = adbTransport.shell("pm install -r $stagedApkPath")
            if (installRes.isFailure || !installRes.getOrDefault("").contains("Success", ignoreCase = true)) {
                return@withContext Result.failure(Exception("Installation failed: ${installRes.getOrDefault("")}"))
            }

            _progress.value = HandoverProgress(3, 3, "Launcher installed successfully!")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }

    suspend fun setDefaultHomeActivity(targetComponent: String, adbTransport: AdbTransport): Result<String> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 3, "Sending default HOME configuration...")
            val res = adbTransport.shell("cmd package set-home-activity $targetComponent")

            _progress.value = HandoverProgress(2, 3, "Verifying resolved HOME activity...")
            val currentHomeRes = LauncherDetector.detectActiveHome(adbTransport)
            val activeHome = currentHomeRes.getOrDefault("Unknown")

            val targetPkg = targetComponent.substringBefore("/")

            _progress.value = HandoverProgress(3, 3, "Verification complete.")
            if (activeHome.contains(targetPkg)) {
                Result.success("VERIFIED: $targetPkg is now active as default HOME on TV!")
            } else {
                Result.success("RESTRICTION DETECTED: Command sent, but TV retained $activeHome as default. Follow setup instructions on TV or grant HomeKeyService accessibility permission.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _progress.value = null
        }
    }

    suspend fun restoreStockLauncher(stockLauncherPkg: String, stockLauncherActivity: String, adbTransport: AdbTransport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(1, 3, "Re-enabling stock launcher...")
            adbTransport.shell("pm enable $stockLauncherPkg")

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
