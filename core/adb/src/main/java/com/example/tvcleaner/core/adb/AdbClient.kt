package com.example.tvcleaner.core.adb

import android.content.Context
import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
        val conn = activeConnection ?: return@withContext Result.failure(IllegalStateException("Not connected to TV"))
        conn.executeShellCommand(command)
    }

    override suspend fun push(localPath: String, remotePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.failure(UnsupportedOperationException("ADB file push is scheduled for implementation in Milestone M2/M4"))
    }

    override suspend fun pull(remotePath: String, localPath: String): Result<Unit> = withContext(Dispatchers.IO) {
        Result.failure(UnsupportedOperationException("ADB file pull is scheduled for implementation in Milestone M2/M4"))
    }

    override suspend fun takeScreenshot(): Result<ByteArray> = withContext(Dispatchers.IO) {
        Result.failure(UnsupportedOperationException("ADB screenshot capture is scheduled for implementation in Milestone M5"))
    }
}
