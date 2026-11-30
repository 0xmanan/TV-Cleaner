package com.example.tvcleaner.feature.diagnostics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvcleaner.core.adb.AdbSessionManager
import com.example.tvcleaner.core.model.ConnectionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

class FileTransferViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = AdbSessionManager.getInstance(application)

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _isTransferring = MutableStateFlow(false)
    val isTransferring: StateFlow<Boolean> = _isTransferring.asStateFlow()

    private fun log(msg: String) {
        val current = _logs.value.toMutableList()
        current.add("[${System.currentTimeMillis() % 100000}] $msg")
        if (current.size > 50) current.removeAt(0)
        _logs.value = current
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    private fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun runTransferTest(sizeBytes: Long) {
        if (_isTransferring.value) return
        val connectedState = sessionManager.connectionState.value as? ConnectionState.Connected ?: run {
            log("Error: Must be connected to run transfer test")
            return
        }

        viewModelScope.launch {
            _isTransferring.value = true
            _progress.value = 0f

            try {
                withContext(Dispatchers.IO) {
                    log("--- Starting Transfer Test (${sizeBytes / 1024} KB) ---")

                    // Generate random payload
                    log("Generating payload in memory...")
                    val randomBytes = ByteArray(sizeBytes.toInt())
                    java.util.Random().nextBytes(randomBytes)

                    val originalHash = sha256(randomBytes)
                    log("Original SHA-256: ${originalHash.take(12)}...")

                    val remotePath = "/data/local/tmp/test_${sizeBytes}_transfer.bin"
                    val inputStream = ByteArrayInputStream(randomBytes)

                    log("Pushing file to TV via ADB SYNC...")
                    val startPush = System.currentTimeMillis()

                    val pushResult = sessionManager.pushFile(inputStream, sizeBytes, remotePath) { prog ->
                        _progress.value = prog * 0.5f // Push is first 50%
                    }

                    if (pushResult.isFailure) {
                        log("Push failed: ${pushResult.exceptionOrNull()?.localizedMessage}")
                        return@withContext
                    }
                    val pushDuration = System.currentTimeMillis() - startPush
                    log("Push successful! Took ${pushDuration}ms")

                    val outputStream = ByteArrayOutputStream()
                    log("Pulling file from TV via ADB SYNC...")
                    val startPull = System.currentTimeMillis()

                    val pullResult = sessionManager.pullFile(remotePath, outputStream) { prog ->
                        _progress.value = 0.5f + (prog * 0.5f) // Pull is second 50%
                    }

                    if (pullResult.isFailure) {
                        log("Pull failed: ${pullResult.exceptionOrNull()?.localizedMessage}")
                        return@withContext
                    }
                    val pullDuration = System.currentTimeMillis() - startPull
                    log("Pull successful! Took ${pullDuration}ms")

                    val pulledBytes = outputStream.toByteArray()
                    val pulledHash = sha256(pulledBytes)

                    log("Pulled SHA-256: ${pulledHash.take(12)}...")

                    if (originalHash == pulledHash) {
                        log("VERIFICATION SUCCESS: Checksums match perfectly.")
                    } else {
                        log("VERIFICATION FAILED: Checksums do not match!")
                        log("Expected size: $sizeBytes, Pulled size: ${pulledBytes.size}")
                    }

                    // Cleanup
                    log("Cleaning up remote file...")
                    sessionManager.executeCommand("rm -f $remotePath")
                    log("--- Test Complete ---")
                }
            } catch (e: Exception) {
                log("Exception during test: ${e.localizedMessage}")
            } finally {
                _isTransferring.value = false
                _progress.value = 1f
            }
        }
    }
}
