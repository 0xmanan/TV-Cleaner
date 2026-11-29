package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo

interface AdbTransport {
    suspend fun connect(endpoint: String): Result<DeviceInfo>
    suspend fun disconnect()
    suspend fun shell(command: String): Result<String>
    suspend fun push(localPath: String, remotePath: String): Result<Unit>
    suspend fun pushBytes(remotePath: String, bytes: ByteArray): Result<Unit>
    suspend fun pushString(remotePath: String, content: String): Result<Unit>
    suspend fun pull(remotePath: String, localPath: String): Result<Unit>
    suspend fun takeScreenshot(): Result<ByteArray>
}

class FakeAdbTransport : AdbTransport {
    override suspend fun connect(endpoint: String): Result<DeviceInfo> {
        return Result.success(DeviceInfo("mock-device", "Google", "Android TV", 34, "TEST_BUILD", endpoint))
    }

    override suspend fun disconnect() {}

    override suspend fun shell(command: String): Result<String> {
        return Result.success("mock-output for $command")
    }

    override suspend fun push(localPath: String, remotePath: String): Result<Unit> = Result.success(Unit)
    override suspend fun pushBytes(remotePath: String, bytes: ByteArray): Result<Unit> = Result.success(Unit)
    override suspend fun pushString(remotePath: String, content: String): Result<Unit> = Result.success(Unit)
    override suspend fun pull(remotePath: String, localPath: String): Result<Unit> = Result.success(Unit)
    override suspend fun takeScreenshot(): Result<ByteArray> = Result.success(ByteArray(0))
}
