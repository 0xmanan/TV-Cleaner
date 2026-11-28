package com.example.tvcleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.tvcleaner.core.model.ConnectionState
import com.example.tvcleaner.ui.ConnectionScreen
import com.example.tvcleaner.ui.ConnectionViewModel
import com.example.tvcleaner.ui.DeviceDashboardScreen

class MainActivity : ComponentActivity() {
    private val viewModel: ConnectionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val state by viewModel.connectionState.collectAsState()
                    val devices by viewModel.discoveredDevices.collectAsState()

                    when (val currentState = state) {
                        is ConnectionState.Connected -> {
                            DeviceDashboardScreen(
                                deviceInfo = currentState.deviceInfo,
                                packages = currentState.packages,
                                onDisconnect = { viewModel.disconnect() }
                            )
                        }
                        else -> {
                            ConnectionScreen(
                                connectionState = currentState,
                                discoveredDevices = devices,
                                onConnect = { endpoint -> viewModel.connectToTv(endpoint) }
                            )
                        }
                    }
                }
            }
        }
    }
}
