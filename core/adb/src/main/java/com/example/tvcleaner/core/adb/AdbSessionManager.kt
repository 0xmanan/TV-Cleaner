package com.example.tvcleaner.core.adb

import android.content.Context
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AdbSessionManager(context: Context) {

    private val adbClient = AdbClient(context.applicationContext)

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    fun getTransport(): AdbTransport = adbClient

    suspend fun connect(endpoint: String): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        _connectionState.value = ConnectionState.Connecting(endpoint)
        val result = adbClient.connect(endpoint)
        result.fold(
            onSuccess = { deviceInfo ->
                val allOutput = adbClient.shell("pm list packages").getOrDefault("")
                val systemOutput = adbClient.shell("pm list packages -s").getOrDefault("")
                val disabledOutput = adbClient.shell("pm list packages -d").getOrDefault("")

                val parsedPackages = AdbProbeManager.parsePackageListOutput(
                    allOutput = allOutput,
                    systemOutput = systemOutput,
                    disabledOutput = disabledOutput
                )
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

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        adbClient.disconnect()
        _connectionState.value = ConnectionState.Disconnected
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
