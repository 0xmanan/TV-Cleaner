package com.example.tvcleaner.core.adb

import android.content.Context
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.DeviceInfo
import com.example.tvcleaner.core.model.PackageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

class AdbSessionManager(context: Context) {

    private val adbClient = AdbClient(context.applicationContext)
    private val sessionMutex = Mutex()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var activeEndpoint: String? = null

    fun getTransport(): AdbTransport = adbClient

    suspend fun executeCommand(command: String, isReadOnly: Boolean = true): Result<String> = sessionMutex.withLock {
        withContext(Dispatchers.IO) {
            val firstResult = adbClient.shell(command)

            if (firstResult.isFailure && firstResult.exceptionOrNull() is AdbConnectionClosedException) {
                val endpoint = activeEndpoint
                if (isReadOnly && endpoint != null) {
                    _connectionState.value = ConnectionState.Connecting(endpoint)
                    val reconnectRes = connectInternal(endpoint)

                    if (reconnectRes.isSuccess) {
                        return@withContext adbClient.shell(command)
                    }
                } else {
                    _connectionState.value = ConnectionState.Error("ADB socket disconnected during write command: ${firstResult.exceptionOrNull()?.localizedMessage}")
                }
            }

            firstResult
        }
    }

    suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit = {}): Result<Unit> = sessionMutex.withLock {
        adbClient.pushFile(inputStream, size, remotePath, progress)
    }

    suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit = {}): Result<Unit> = sessionMutex.withLock {
        adbClient.pullFile(remotePath, outputStream, progress)
    }

    suspend fun pushString(remotePath: String, content: String): Result<Unit> = sessionMutex.withLock {
        adbClient.pushString(remotePath, content)
    }

    suspend fun connect(endpoint: String): Result<DeviceInfo> = sessionMutex.withLock {
        connectInternal(endpoint)
    }

    private suspend fun connectInternal(endpoint: String): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        activeEndpoint = endpoint
        _connectionState.value = ConnectionState.Connecting(endpoint)
        val result = adbClient.connect(endpoint)
        result.fold(
            onSuccess = { deviceInfo ->
                val allPackagesRes = adbClient.shell("pm list packages")
                if (allPackagesRes.isFailure) {
                    val err = "Package query failed: ${allPackagesRes.exceptionOrNull()?.localizedMessage}"
                    _connectionState.value = ConnectionState.Error(err)
                    return@withContext Result.failure(IllegalStateException(err))
                }

                val allRaw = allPackagesRes.getOrThrow()
                val validationRes = AdbProbeManager.validatePackageListOutput(allRaw)
                if (validationRes.isFailure) {
                    val err = validationRes.exceptionOrNull()?.localizedMessage ?: "Invalid package list output"
                    _connectionState.value = ConnectionState.Error(err)
                    return@withContext Result.failure(IllegalStateException(err))
                }

                val systemRaw = adbClient.shell("pm list packages -s").getOrDefault("")
                val disabledRaw = adbClient.shell("pm list packages -d").getOrDefault("")

                val parsedPackages = AdbProbeManager.parsePackageListOutput(
                    allOutput = allRaw,
                    systemOutput = systemRaw,
                    disabledOutput = disabledRaw
                )

                if (parsedPackages.isEmpty()) {
                    val err = "Package probe yielded 0 packages. Connection marked invalid."
                    _connectionState.value = ConnectionState.Error(err)
                    return@withContext Result.failure(IllegalStateException(err))
                }

                val connectedState = ConnectionState.Connected(deviceInfo, parsedPackages)
                _connectionState.value = connectedState
                Result.success(deviceInfo)
            },
            onFailure = { error ->
                _connectionState.value = ConnectionState.Error(
                    error.localizedMessage ?: "Connection failed. Ensure Network Debugging is ON and TV authorization prompt accepted."
                )
                Result.failure(error)
            }
        )
    }

    suspend fun refreshLivePackageInventory(): Result<List<PackageItem>> = sessionMutex.withLock {
        withContext(Dispatchers.IO) {
            val currentState = _connectionState.value
            if (currentState !is ConnectionState.Connected) {
                return@withContext Result.failure(IllegalStateException("Not connected to TV"))
            }

            val allPackagesRes = adbClient.shell("pm list packages")
            if (allPackagesRes.isFailure) {
                return@withContext Result.failure(allPackagesRes.exceptionOrNull() ?: Exception("Package query failed"))
            }

            val allRaw = allPackagesRes.getOrThrow()
            val systemRaw = adbClient.shell("pm list packages -s").getOrDefault("")
            val disabledRaw = adbClient.shell("pm list packages -d").getOrDefault("")

            val parsedPackages = AdbProbeManager.parsePackageListOutput(
                allOutput = allRaw,
                systemOutput = systemRaw,
                disabledOutput = disabledRaw
            )

            val updatedState = currentState.copy(packages = parsedPackages)
            _connectionState.value = updatedState
            Result.success(parsedPackages)
        }
    }

    suspend fun disconnect() = sessionMutex.withLock {
        withContext(Dispatchers.IO) {
            adbClient.disconnect()
            activeEndpoint = null
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AdbSessionManager? = null

        fun getInstance(context: Context): AdbSessionManager {
            return INSTANCE ?: synchronized(this) {
                val instance = AdbSessionManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
