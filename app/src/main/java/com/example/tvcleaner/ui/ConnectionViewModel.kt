package com.example.tvcleaner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbClient
import com.example.tvcleaner.core.adb.AdbDiscovery
import com.example.tvcleaner.core.adb.AdbProbeManager
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.DiscoveredDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConnectionViewModel(application: Application) : AndroidViewModel(application) {
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val adbClient = AdbClient(application.applicationContext)
    private val adbDiscovery = AdbDiscovery(application.applicationContext)

    init {
        startDiscovery()
    }

    fun startDiscovery() {
        viewModelScope.launch {
            adbDiscovery.discoverTvDevices().collect { devices ->
                _discoveredDevices.value = devices
            }
        }
    }

    fun connectToTv(endpoint: String) {
        viewModelScope.launch {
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
                    _connectionState.value = ConnectionState.Connected(deviceInfo, parsedPackages)
                },
                onFailure = { error ->
                    _connectionState.value = ConnectionState.Error(
                        error.localizedMessage ?: "Connection failed. Ensure Network Debugging is ON and TV authorization prompt accepted."
                    )
                }
            )
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            adbClient.disconnect()
            _connectionState.value = ConnectionState.Disconnected
        }
    }
}
