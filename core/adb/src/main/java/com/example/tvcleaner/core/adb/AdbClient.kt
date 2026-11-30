package com.example.tvcleaner.core.adb

import android.content.Context
import com.example.tvcleaner.core.model.DeviceInfo
import dadb.AdbKeyPair
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

class AdbClient(
    private val keyDir: File
) : AdbTransport {

    constructor(context: Context) : this(File(context.filesDir, "adb_keys").apply { mkdirs() })

    private var activeDadb: Dadb? = null
    private var adbKeyPair: AdbKeyPair? = null

    private fun initKeyPair() {
        if (adbKeyPair == null) {
            val privKeyFile = File(keyDir, "adbkey")
            val pubKeyFile = File(keyDir, "adbkey.pub")

            if (!privKeyFile.exists() || !pubKeyFile.exists()) {
                AdbKeyPair.generate(privKeyFile, pubKeyFile)
            }
            adbKeyPair = AdbKeyPair.read(privKeyFile, pubKeyFile)
        }
    }

    override suspend fun connect(endpoint: String): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        initKeyPair()

        val parts = endpoint.split(":")
        val host = parts[0]
        val port = if (parts.size > 1) parts[1].toIntOrNull() ?: 5555 else 5555

        try {
            val dadb = Dadb.create(host, port, adbKeyPair!!)
            activeDadb = dadb

            // Read Device Info accurately
            val modelRes = dadb.shell("getprop ro.product.model")
            val model = if (modelRes.exitCode == 0) modelRes.allOutput.trim() else "Unknown"

            val manRes = dadb.shell("getprop ro.product.manufacturer")
            val manufacturer = if (manRes.exitCode == 0) manRes.allOutput.trim() else "Unknown"

            val sdkRes = dadb.shell("getprop ro.build.version.sdk")
            val sdk = if (sdkRes.exitCode == 0) sdkRes.allOutput.trim().toIntOrNull() ?: 0 else 0

            val relRes = dadb.shell("getprop ro.build.version.release")
            val release = if (relRes.exitCode == 0) relRes.allOutput.trim() else "Unknown"

            val fpRes = dadb.shell("getprop ro.build.fingerprint")
            val firmware = if (fpRes.exitCode == 0) fpRes.allOutput.trim() else "Unknown"

            val devInfo = DeviceInfo(
                id = "$host:$port",
                manufacturer = manufacturer,
                model = model,
                sdk = sdk,
                androidVersion = release,
                firmware = firmware,
                endpoint = "$host:$port"
            )
            Result.success(devInfo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        try {
            activeDadb?.close()
        } catch (_: Exception) {}
        activeDadb = null
    }

    override suspend fun shell(command: String): Result<String> = withContext(Dispatchers.IO) {
        val dadb = activeDadb ?: return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV over ADB"))
        try {
            val response = dadb.shell(command)
            if (response.exitCode == 0) {
                Result.success(response.allOutput.trim())
            } else {
                Result.failure(IllegalStateException("Command failed with exit code ${response.exitCode}: ${response.allOutput.trim()}"))
            }
        } catch (e: Exception) {
            if (e.message?.contains("pipe") == true || e.message?.contains("EOF") == true || e.message?.contains("socket") == true) {
                disconnect()
                Result.failure(AdbConnectionClosedException(e.localizedMessage ?: "Broken pipe", e))
            } else {
                Result.failure(e)
            }
        }
    }

    override suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        val dadb = activeDadb ?: return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV over ADB"))
        try {
            val parentDir = if (remotePath.contains("/")) remotePath.substringBeforeLast("/") else ""
            if (parentDir.isNotBlank()) dadb.shell("mkdir -p $parentDir")

            // Dadb does not natively expose progress callbacks on its streaming source abstractions,
            // but it handles 16MB window chunks reliably without crashing.

            // To push InputStream, we write it to a temp file, push it, then delete it.
            // Dadb natively prefers okio.Source or java.io.File
            val tempFile = File.createTempFile("push_", ".tmp", keyDir)
            tempFile.outputStream().use { out ->
                inputStream.copyTo(out)
            }

            dadb.push(tempFile, remotePath, 438, tempFile.lastModified())
            tempFile.delete()

            progress(1.0f)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        val dadb = activeDadb ?: return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV over ADB"))
        try {
            val tempFile = File.createTempFile("pull_", ".tmp", keyDir)
            dadb.pull(tempFile, remotePath)

            tempFile.inputStream().use { input ->
                input.copyTo(outputStream)
            }
            tempFile.delete()

            progress(1.0f)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun pushString(remotePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val stream = content.byteInputStream(Charsets.UTF_8)
        val bytes = content.toByteArray(Charsets.UTF_8)
        pushFile(stream, bytes.size.toLong(), remotePath)
    }

    override suspend fun takeScreenshot(): Result<ByteArray> = withContext(Dispatchers.IO) {
        val dadb = activeDadb ?: return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV over ADB"))
        try {
            val capRes = dadb.shell("screencap -p /sdcard/screen.png")
            if (capRes.exitCode != 0) return@withContext Result.failure(Exception("Screencap failed: ${capRes.allOutput}"))

            val tempFile = File.createTempFile("screen_", ".png", keyDir)
            dadb.pull(tempFile, "/sdcard/screen.png")
            dadb.shell("rm -f /sdcard/screen.png")

            val bytes = tempFile.readBytes()
            tempFile.delete()

            Result.success(bytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
