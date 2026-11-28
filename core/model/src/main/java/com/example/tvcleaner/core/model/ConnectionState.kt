package com.example.tvcleaner.core.model

sealed interface ConnectionState {
    object Disconnected : ConnectionState
    data class Connecting(val endpoint: String) : ConnectionState
    data class Connected(val deviceInfo: DeviceInfo, val packages: List<PackageItem>) : ConnectionState
    data class Error(val message: String) : ConnectionState
}

data class DiscoveredDevice(
    val name: String,
    val host: String,
    val port: Int
)
