package com.example.tvcleaner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbDiscovery
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.core.model.DiscoveredDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConnectionViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)
    val connectionState: StateFlow<ConnectionState> = sessionManager.connectionState

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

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
            sessionManager.connect(endpoint)
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            sessionManager.disconnect()
        }
    }
}
