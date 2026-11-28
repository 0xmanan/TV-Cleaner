package com.example.tvcleaner.poc.adb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flyfishxu.kadb.Kadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PocAdbViewModel : ViewModel() {
    private val _logs = MutableStateFlow("")
    val logs: StateFlow<String> = _logs.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var activeKadb: Kadb? = null

    private fun log(msg: String) {
        _logs.value = "${_logs.value}\n[${System.currentTimeMillis() % 100000}] $msg"
    }

    fun pairDevice(ip: String, pairingPortStr: String, pairingCode: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val port = pairingPortStr.toIntOrNull() ?: 37000
                    log("Attempting Wireless TLS Pairing with $ip:$port using code $pairingCode...")

                    val result = Kadb.pair(ip, port, pairingCode)
                    log("Pairing result: $result")
                } catch (e: Exception) {
                    log("Pairing exception: ${e.localizedMessage}")
                }
            }
        }
    }

    fun connectDevice(ip: String, connectPortStr: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val port = connectPortStr.toIntOrNull() ?: 5555
                    log("Connecting to $ip:$port via Kadb...")

                    val kadb = Kadb(ip, port)
                    activeKadb = kadb
                    _isConnected.value = true
                    log("Connected successfully to $ip:$port!")
                } catch (e: Exception) {
                    _isConnected.value = false
                    log("Connection failed: ${e.localizedMessage}")
                }
            }
        }
    }

    fun readDeviceInfo() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val kadb = activeKadb ?: run {
                        log("Error: Not connected")
                        return@withContext
                    }
                    log("Reading device info via getprop...")
                    val model = kadb.shell("getprop ro.product.model").output.trim()
                    val manufacturer = kadb.shell("getprop ro.product.manufacturer").output.trim()
                    val sdk = kadb.shell("getprop ro.build.version.sdk").output.trim()
                    val release = kadb.shell("getprop ro.build.version.release").output.trim()
                    val fingerprint = kadb.shell("getprop ro.build.fingerprint").output.trim()

                    log("Device Info:\n  Manufacturer: $manufacturer\n  Model: $model\n  SDK: $sdk\n  Android Release: $release\n  Fingerprint: $fingerprint")
                } catch (e: Exception) {
                    log("Read Device Info Error: ${e.localizedMessage}")
                }
            }
        }
    }

    fun listInstalledPackages() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val kadb = activeKadb ?: run {
                        log("Error: Not connected")
                        return@withContext
                    }
                    log("Querying installed packages...")
                    val allPkgsStr = kadb.shell("pm list packages").output
                    val sysPkgsStr = kadb.shell("pm list packages -s").output
                    val thirdPartyPkgsStr = kadb.shell("pm list packages -3").output

                    val allLines = allPkgsStr.lineSequence().filter { it.startsWith("package:") }.toList()
                    val sysLines = sysPkgsStr.lineSequence().filter { it.startsWith("package:") }.toList()
                    val thirdLines = thirdPartyPkgsStr.lineSequence().filter { it.startsWith("package:") }.toList()

                    log("Packages Summary:\n  Total: ${allLines.size}\n  System (-s): ${sysLines.size}\n  Third-Party (-3): ${thirdLines.size}\n\nSample Packages:\n${allLines.take(10).joinToString("\n")}")
                } catch (e: Exception) {
                    log("List Packages Error: ${e.localizedMessage}")
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    activeKadb?.close()
                } catch (_: Exception) {}
                activeKadb = null
                _isConnected.value = false
                log("Disconnected")
            }
        }
    }
}

class PocAdbActivity : ComponentActivity() {
    private val viewModel = PocAdbViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PocScreen(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocScreen(viewModel: PocAdbViewModel) {
    var ip by remember { mutableStateOf("192.168.1.50") }
    var connectPort by remember { mutableStateOf("5555") }
    var pairingPort by remember { mutableStateOf("37000") }
    var pairingCode by remember { mutableStateOf("123456") }

    val logs by viewModel.logs.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("PoC ADB Controller (Kadb)") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = ip,
                onValueChange = { ip = it },
                label = { Text("TV IP Address") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = connectPort,
                    onValueChange = { connectPort = it },
                    label = { Text("Connect Port") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = pairingPort,
                    onValueChange = { pairingPort = it },
                    label = { Text("Pairing Port") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = pairingCode,
                onValueChange = { pairingCode = it },
                label = { Text("6-Digit Pairing Code") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.pairDevice(ip, pairingPort, pairingCode) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Pair (TLS)")
                }

                Button(
                    onClick = { viewModel.connectDevice(ip, connectPort) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Connect")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.readDeviceInfo() },
                    enabled = isConnected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Read Info")
                }

                Button(
                    onClick = { viewModel.listInstalledPackages() },
                    enabled = isConnected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("List Packages")
                }
            }

            Button(
                onClick = { viewModel.disconnect() },
                enabled = isConnected,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disconnect")
            }

            Text("Connection & Command Output Logs:", style = MaterialTheme.typography.titleSmall)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp)
            ) {
                Text(
                    text = logs.ifEmpty { "Logs will appear here..." },
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
