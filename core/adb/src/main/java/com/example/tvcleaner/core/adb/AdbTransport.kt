package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo
import java.io.InputStream
import java.io.OutputStream

interface AdbTransport {
    suspend fun connect(endpoint: String): Result<DeviceInfo>
    suspend fun disconnect()
    suspend fun shell(command: String): Result<String>

    // File Transfer (SYNC Protocol)
    suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit = {}): Result<Unit>
    suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit = {}): Result<Unit>

    // Convenience Wrappers
    suspend fun pushString(remotePath: String, content: String): Result<Unit>
    suspend fun takeScreenshot(): Result<ByteArray>
}

class FakeAdbTransport : AdbTransport {
    override suspend fun connect(endpoint: String): Result<DeviceInfo> {
        return Result.success(DeviceInfo("mock-device", "Google", "Android TV", 34, "14", "TEST_BUILD", endpoint))
    }

    override suspend fun disconnect() {}

    override suspend fun shell(command: String): Result<String> {
        return Result.success("mock-output for $command")
    }

    override suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit): Result<Unit> {
        progress(1.0f)
        return Result.success(Unit)
    }

    override suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit): Result<Unit> {
        progress(1.0f)
        return Result.success(Unit)
    }

    override suspend fun pushString(remotePath: String, content: String): Result<Unit> = Result.success(Unit)
    override suspend fun takeScreenshot(): Result<ByteArray> = Result.success(ByteArray(0))
}
