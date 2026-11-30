package com.example.tvcleaner.core.adb

import android.content.Context
import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

class AdbClient(
    private val keyManager: AdbKeyManager
) : AdbTransport {

    constructor(context: Context) : this(AdbKeyManager(context))

    private var activeConnection: AdbConnection? = null

    override suspend fun connect(endpoint: String): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        val parts = endpoint.split(":")
        val host = parts[0]
        val port = if (parts.size > 1) parts[1].toIntOrNull() ?: 5555 else 5555

        val conn = AdbConnection(host, port, keyManager)
        val result = conn.open()
        if (result.isSuccess) {
            activeConnection = conn
        }
        result
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        activeConnection?.close()
        activeConnection = null
    }

    override suspend fun shell(command: String): Result<String> = withContext(Dispatchers.IO) {
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV over ADB"))
        conn.executeShellCommand(command)
    }

    override suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV over ADB"))
        conn.pushFile(inputStream, size, remotePath, progress)
    }

    override suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV over ADB"))
        conn.pullFile(remotePath, outputStream, progress)
    }

    override suspend fun pushString(remotePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV over ADB"))
        conn.pushString(remotePath, content)
    }

    override suspend fun takeScreenshot(): Result<ByteArray> = withContext(Dispatchers.IO) {
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV over ADB"))
        conn.takeScreenshot()
    }
}
