package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

class AdbConnection(
    private val host: String,
    private val port: Int = 5555,
    private val keyManager: AdbKeyManager
) {
    private var socket: Socket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private val localIdCounter = AtomicInteger(1)
    private var maxPayloadSize = 4096

    var connectedDeviceInfo: DeviceInfo? = null
        private set

    suspend fun open(timeoutMs: Int = 5000): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        try {
            val sock = Socket()
            sock.connect(InetSocketAddress(host, port), timeoutMs)
            sock.soTimeout = 10000
            socket = sock
            val inStream = sock.getInputStream()
            val outStream = sock.getOutputStream()
            inputStream = inStream
            outputStream = outStream

            val keyPair = keyManager.getOrCreateKeyPair()
            val systemBanner = "host::tvcleaner-controller\u0000".toByteArray(Charsets.UTF_8)

            // Step 1: Send initial CNXN
            AdbMessage(AdbMessage.CMD_CNXN, 0x01000000, 4096, systemBanner).writeTo(outStream)

            var msg = AdbMessage.readFrom(inStream)

            // Handle AUTH requests if TV requests authentication
            if (msg.command == AdbMessage.CMD_AUTH && msg.arg0 == AdbMessage.AUTH_TYPE_TOKEN) {
                val token = msg.payload
                val signature = keyManager.signToken(keyPair.private, token)

                // Step 2: Reply SIGNATURE
                AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_SIGNATURE, 0, signature).writeTo(outStream)
                msg = AdbMessage.readFrom(inStream)

                // If still AUTH, send RSAPUBLICKEY
                if (msg.command == AdbMessage.CMD_AUTH) {
                    val pubKeyBytes = keyManager.getAdbPublicKeyString(keyPair.public).toByteArray(Charsets.UTF_8)
                    AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_RSAPUBLICKEY, 0, pubKeyBytes).writeTo(outStream)
                    msg = AdbMessage.readFrom(inStream)
                }
            }

            if (msg.command != AdbMessage.CMD_CNXN) {
                return@withContext Result.failure(IllegalStateException("ADB connection refused or not authorized on TV"))
            }

            maxPayloadSize = msg.arg1

            // Execute real read-only getprop queries
            val manufacturer = queryGetProp("ro.product.manufacturer").getOrDefault("Unknown")
            val model = queryGetProp("ro.product.model").getOrDefault("Unknown")
            val sdkStr = queryGetProp("ro.build.version.sdk").getOrDefault("0")
            val releaseStr = queryGetProp("ro.build.version.release").getOrDefault("Unknown")
            val fingerprintStr = queryGetProp("ro.build.fingerprint").getOrDefault("Unknown")

            val devInfo = DeviceInfo(
                id = "$host:$port",
                manufacturer = if (manufacturer.isNotBlank()) manufacturer else "Unknown",
                model = if (model.isNotBlank()) model else "Unknown",
                sdk = sdkStr.toIntOrNull() ?: 0,
                firmware = if (releaseStr != "Unknown") "Android $releaseStr ($fingerprintStr)" else fingerprintStr,
                endpoint = "$host:$port"
            )
            connectedDeviceInfo = devInfo
            Result.success(devInfo)
        } catch (e: Exception) {
            close()
            Result.failure(e)
        }
    }

    suspend fun executeShellCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        val outStream = outputStream ?: return@withContext Result.failure(IllegalStateException("Not connected"))
        val inStream = inputStream ?: return@withContext Result.failure(IllegalStateException("Not connected"))

        try {
            val localId = localIdCounter.getAndIncrement()
            val destination = "shell:$command\u0000".toByteArray(Charsets.UTF_8)

            AdbMessage(AdbMessage.CMD_OPEN, localId, 0, destination).writeTo(outStream)

            var msg = AdbMessage.readFrom(inStream)
            if (msg.command != AdbMessage.CMD_OKAY) {
                return@withContext Result.failure(IllegalStateException("Failed to open ADB shell stream"))
            }

            val remoteId = msg.arg0
            val sb = StringBuilder()

            while (true) {
                msg = AdbMessage.readFrom(inStream)
                when (msg.command) {
                    AdbMessage.CMD_WRTE -> {
                        sb.append(String(msg.payload, Charsets.UTF_8))
                        AdbMessage(AdbMessage.CMD_OKAY, localId, remoteId).writeTo(outStream)
                    }
                    AdbMessage.CMD_CLSE -> {
                        break
                    }
                    else -> {}
                }
            }

            Result.success(sb.toString().trim())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun close() {
        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null
        inputStream = null
        outputStream = null
        connectedDeviceInfo = null
    }

    private suspend fun queryGetProp(propName: String): Result<String> {
        return executeShellCommand("getprop $propName")
    }
}
