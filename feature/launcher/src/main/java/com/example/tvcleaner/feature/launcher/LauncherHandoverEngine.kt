package com.example.tvcleaner.feature.launcher

import com.example.tvcleaner.core.adb.AdbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class HandoverProgress(
    val state: HandoverState,
    val message: String
)

class LauncherHandoverEngine {

    private val _progress = MutableStateFlow<HandoverProgress?>(null)
    val progress: StateFlow<HandoverProgress?> = _progress.asStateFlow()

    suspend fun stageAndInstallLauncher(
        apkPath: String,
        adbTransport: AdbTransport
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(HandoverState.STAGING_APK, "Staging custom launcher APK to TV...")
            val pushResult = adbTransport.push(apkPath, "/data/local/tmp/tvhome.apk")
            if (pushResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(pushResult.exceptionOrNull() ?: Exception("Failed to push launcher APK"))
            }

            _progress.value = HandoverProgress(HandoverState.INSTALLING_LAUNCHER, "Installing custom launcher package...")
            val installResult = adbTransport.shell("pm install -r /data/local/tmp/tvhome.apk")
            if (installResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(installResult.exceptionOrNull() ?: Exception("Failed to install launcher package"))
            }

            _progress.value = null
            Result.success(Unit)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }

    suspend fun setDefaultHomeActivity(
        customLauncherActivity: String = "com.gathin.tvhome/.MainActivity",
        adbTransport: AdbTransport
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(HandoverState.SETTING_DEFAULT_HOME, "Setting $customLauncherActivity as default HOME activity...")
            val setHomeResult = adbTransport.shell("cmd package set-home-activity $customLauncherActivity")
            if (setHomeResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(setHomeResult.exceptionOrNull() ?: Exception("Failed to set home activity"))
            }

            _progress.value = null
            Result.success(Unit)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }

    suspend fun verifyHomeGuard(
        customLauncherPackage: String = "com.gathin.tvhome",
        adbTransport: AdbTransport
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(HandoverState.VERIFYING_HOME_GUARD, "Verifying Home Guard: checking active HOME component...")
            val activeHomeResult = LauncherDetector.detectActiveHome(adbTransport)
            if (activeHomeResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(activeHomeResult.exceptionOrNull() ?: Exception("Failed to query active Home"))
            }

            val activeHome = activeHomeResult.getOrThrow()
            val isCustomActiveHome = activeHome.startsWith(customLauncherPackage)

            _progress.value = null
            Result.success(isCustomActiveHome)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }

    suspend fun safelyDisableStockLauncher(
        stockLauncherPackage: String,
        customLauncherPackage: String = "com.gathin.tvhome",
        adbTransport: AdbTransport
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val guardResult = verifyHomeGuard(customLauncherPackage, adbTransport)
            if (guardResult.isFailure || guardResult.getOrDefault(false) == false) {
                _progress.value = null
                return@withContext Result.failure(
                    IllegalStateException("CRITICAL HOME GUARD FAILURE: Custom launcher $customLauncherPackage is NOT active Home! Stock launcher $stockLauncherPackage cannot be disabled.")
                )
            }

            _progress.value = HandoverProgress(HandoverState.DISABLING_STOCK_LAUNCHER, "Home Guard PASSED. Disabling stock launcher $stockLauncherPackage...")
            val disableResult = adbTransport.shell("pm disable-user --user 0 $stockLauncherPackage")
            if (disableResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(disableResult.exceptionOrNull() ?: Exception("Failed to disable stock launcher"))
            }

            _progress.value = HandoverProgress(HandoverState.HANDOVER_COMPLETE, "Launcher Handover Complete!")
            Result.success(Unit)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }

    suspend fun restoreStockLauncher(
        stockLauncherPackage: String,
        stockLauncherActivity: String,
        adbTransport: AdbTransport
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            _progress.value = HandoverProgress(HandoverState.RESTORING, "Restoring stock launcher $stockLauncherPackage...")
            val enableResult = adbTransport.shell("pm enable $stockLauncherPackage")
            if (enableResult.isFailure) {
                _progress.value = null
                return@withContext Result.failure(enableResult.exceptionOrNull() ?: Exception("Failed to re-enable stock launcher"))
            }

            adbTransport.shell("cmd package set-home-activity $stockLauncherActivity")
            _progress.value = null
            Result.success(Unit)
        } catch (e: Exception) {
            _progress.value = null
            Result.failure(e)
        }
    }
}
