package com.example.tvcleaner.poc.adb

import android.content.Context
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
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class PocAdbViewModel : ViewModel() {
    private val _logs = MutableStateFlow("")
    val logs: StateFlow<String> = _logs.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var activeDadb: Dadb? = null
    private var adbKeyPair: AdbKeyPair? = null

    private fun log(msg: String) {
        _logs.value = "${_logs.value}\n[${System.currentTimeMillis() % 100000}] $msg"
    }

    fun initKeyPair(context: Context) {
        if (adbKeyPair == null) {
            val keyDir = File(context.filesDir, "adb_keys").apply { mkdirs() }
            val privKeyFile = File(keyDir, "adbkey")
            val pubKeyFile = File(keyDir, "adbkey.pub")

            if (!privKeyFile.exists() || !pubKeyFile.exists()) {
                AdbKeyPair.generate(privKeyFile, pubKeyFile)
            }

            adbKeyPair = AdbKeyPair.read(privKeyFile, pubKeyFile)
        }
    }

    fun connectDevice(ip: String, connectPortStr: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val port = connectPortStr.toIntOrNull() ?: 5555
                    log("Connecting to $ip:$port via Dadb...")

                    val dadb = Dadb.create(ip, port, adbKeyPair!!)
                    activeDadb = dadb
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
                    val dadb = activeDadb ?: run {
                        log("Error: Not connected")
                        return@withContext
                    }
                    log("Reading device info via getprop...")

                    val modelRes = dadb.shell("getprop ro.product.model")
                    val model = if (modelRes.exitCode == 0) modelRes.allOutput.trim() else "Unknown"

                    val manRes = dadb.shell("getprop ro.product.manufacturer")
                    val manufacturer = if (manRes.exitCode == 0) manRes.allOutput.trim() else "Unknown"

                    val sdkRes = dadb.shell("getprop ro.build.version.sdk")
                    val sdk = if (sdkRes.exitCode == 0) sdkRes.allOutput.trim() else "Unknown"

                    val relRes = dadb.shell("getprop ro.build.version.release")
                    val release = if (relRes.exitCode == 0) relRes.allOutput.trim() else "Unknown"
                    
                    val fpRes = dadb.shell("getprop ro.build.fingerprint")
                    val fingerprint = if (fpRes.exitCode == 0) fpRes.allOutput.trim() else "Unknown"

                    log("Device Info:\n  Manufacturer: $manufacturer\n  Model: $model\n  Android: $release (API $sdk)\n  Fingerprint: $fingerprint")
                } catch (e: Exception) {
                    log("Read Device Info Error: ${e.localizedMessage}")
                    if (e.message?.contains("pipe") == true || e.message?.contains("EOF") == true) {
                        disconnect()
                    }
                }
            }
        }
    }

    fun listInstalledPackages() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val dadb = activeDadb ?: run {
                        log("Error: Not connected")
                        return@withContext
                    }
                    log("Querying installed packages...")

                    val allPkgsStr = dadb.shell("pm list packages").allOutput
                    val sysPkgsStr = dadb.shell("pm list packages -s").allOutput
                    val thirdPartyPkgsStr = dadb.shell("pm list packages -3").allOutput
                    val disabledPkgsStr = dadb.shell("pm list packages -d").allOutput

                    val allLines = allPkgsStr.split('\n').filter { it.trim().startsWith("package:") }
                    val sysLines = sysPkgsStr.split('\n').filter { it.trim().startsWith("package:") }
                    val thirdLines = thirdPartyPkgsStr.split('\n').filter { it.trim().startsWith("package:") }
                    val disabledLines = disabledPkgsStr.split('\n').filter { it.trim().startsWith("package:") }

                    log("Packages Summary:\n  Total: ${allLines.size}\n  System (-s): ${sysLines.size}\n  Third-Party (-3): ${thirdLines.size}\n  Disabled (-d): ${disabledLines.size}\n\nSample Packages:\n${allLines.take(5).joinToString("\n")}")
                } catch (e: Exception) {
                    log("List Packages Error: ${e.localizedMessage}")
                }
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = file.readBytes()
        val hash = digest.digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun testBinaryFileTransfer(context: Context, sizeKb: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val dadb = activeDadb ?: run {
                        log("Error: Not connected")
                        return@withContext
                    }

                    val sizeBytes = sizeKb * 1024
                    log("--- Starting Binary Transfer Test (${sizeKb} KB) ---")

                    // Generate random file
                    val localIn = File(context.cacheDir, "test_in.bin")
                    val localOut = File(context.cacheDir, "test_out.bin")
                    val remotePath = "/data/local/tmp/test_${sizeKb}kb.bin"

                    val randomBytes = ByteArray(sizeBytes)
                    java.util.Random().nextBytes(randomBytes)
                    localIn.writeBytes(randomBytes)

                    val originalHash = sha256(localIn)
                    log("Original SHA-256: ${originalHash.take(12)}...")

                    val startPush = System.currentTimeMillis()
                    dadb.push(localIn, remotePath, 438, localIn.length()) // 438 is 0666 octal
                    val pushDuration = System.currentTimeMillis() - startPush
                    log("Dadb.push successful! Took ${pushDuration}ms")

                    val startPull = System.currentTimeMillis()
                    dadb.pull(localOut, remotePath)
                    val pullDuration = System.currentTimeMillis() - startPull
                    log("Dadb.pull successful! Took ${pullDuration}ms")

                    val pulledHash = sha256(localOut)
                    log("Pulled SHA-256: ${pulledHash.take(12)}...")

                    if (originalHash == pulledHash) {
                        log("VERIFICATION SUCCESS: Checksums match.")
                    } else {
                        log("VERIFICATION FAILED: Checksums differ!")
                    }

                    log("Cleaning up...")
                    val rmRes = dadb.shell("rm -f $remotePath")
                    log("Clean up remote file (exit code ${rmRes.exitCode})")
                    localIn.delete()
                    localOut.delete()
                    log("--- Test Complete ---")
                } catch (e: Exception) {
                    log("Transfer Error: ${e.localizedMessage}")
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    activeDadb?.close()
                } catch (_: Exception) {}
                activeDadb = null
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
        viewModel.initKeyPair(this)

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

    val logs by viewModel.logs.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Phase 1: Transport Baseline PoC") }) }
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

            OutlinedTextField(
                value = connectPort,
                onValueChange = { connectPort = it },
                label = { Text("Connect Port") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.connectDevice(ip, connectPort) },
                    enabled = !isConnected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Connect (Dadb)")
                }

                Button(
                    onClick = { viewModel.disconnect() },
                    enabled = isConnected,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Disconnect")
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
                    Text("Packages")
                }
            }

            Text("Binary Transfer Test (Push/Pull/Hash)", style = MaterialTheme.typography.labelLarge)
            val context = androidx.compose.ui.platform.LocalContext.current

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { viewModel.testBinaryFileTransfer(context, 1) }, enabled = isConnected, modifier = Modifier.weight(1f)) {
                    Text("1 KB")
                }
                Button(onClick = { viewModel.testBinaryFileTransfer(context, 1024) }, enabled = isConnected, modifier = Modifier.weight(1f)) {
                    Text("1 MB")
                }
                Button(onClick = { viewModel.testBinaryFileTransfer(context, 10 * 1024) }, enabled = isConnected, modifier = Modifier.weight(1f)) {
                    Text("10 MB")
                }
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
