package com.example.tvcleaner.core.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.tvcleaner.core.model.DiscoveredDevice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AdbDiscovery(private val context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    fun discoverTvDevices(): Flow<List<DiscoveredDevice>> = callbackFlow {
        val discoveredMap = mutableMapOf<String, DiscoveredDevice>()
        val manager = nsdManager

        if (manager == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        fun createListener(serviceTag: String): NsdManager.DiscoveryListener {
            return object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onServiceResolved(resolvedInfo: NsdServiceInfo) {
                            val host = resolvedInfo.host?.hostAddress ?: return
                            val port = resolvedInfo.port
                            val key = "$host:$port"
                            val deviceName = if (resolvedInfo.serviceName.isNotBlank()) resolvedInfo.serviceName else "Android TV ($host)"

                            synchronized(discoveredMap) {
                                discoveredMap[key] = DiscoveredDevice(deviceName, host, port)
                                trySend(discoveredMap.values.toList())
                            }
                        }

                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    })
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val serviceName = serviceInfo.serviceName
                    synchronized(discoveredMap) {
                        discoveredMap.entries.removeIf { it.value.name == serviceName }
                        trySend(discoveredMap.values.toList())
                    }
                }

                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
        }

        val legacyListener = createListener("legacy")
        val tlsConnectListener = createListener("tlsConnect")
        val tlsPairingListener = createListener("tlsPairing")

        try {
            manager.discoverServices("_adb._tcp.", NsdManager.PROTOCOL_DNS_SD, legacyListener)
        } catch (_: Exception) {}

        try {
            manager.discoverServices("_adb-tls-connect._tcp.", NsdManager.PROTOCOL_DNS_SD, tlsConnectListener)
        } catch (_: Exception) {}

        try {
            manager.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, tlsPairingListener)
        } catch (_: Exception) {}

        awaitClose {
            try { manager.stopServiceDiscovery(legacyListener) } catch (_: Exception) {}
            try { manager.stopServiceDiscovery(tlsConnectListener) } catch (_: Exception) {}
            try { manager.stopServiceDiscovery(tlsPairingListener) } catch (_: Exception) {}
        }
    }
}
