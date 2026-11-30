package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException
import java.util.Base64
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

    val diagnosticLogs = mutableListOf<String>()

    private fun logDiag(msg: String) {
        synchronized(diagnosticLogs) {
            diagnosticLogs.add("[${System.currentTimeMillis() % 100000}] $msg")
            if (diagnosticLogs.size > 200) {
                diagnosticLogs.removeAt(0)
            }
        }
    }

    suspend fun open(timeoutMs: Int = 5000): Result<DeviceInfo> = withContext(Dispatchers.IO) {
        try {
            logDiag("Connecting TCP socket to $host:$port (timeout: ${timeoutMs}ms)...")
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

            logDiag("Sending CMD_CNXN (banner: tvcleaner-controller)...")
            AdbMessage(AdbMessage.CMD_CNXN, 0x01000000, 4096, systemBanner).writeTo(outStream)

            var msg = AdbMessage.readFrom(inStream)
            logDiag("Received response: cmd=0x${Integer.toHexString(msg.command)}, arg0=${msg.arg0}, arg1=${msg.arg1}, payloadLen=${msg.payload.size}")

            if (msg.command == AdbMessage.CMD_AUTH && msg.arg0 == AdbMessage.AUTH_TYPE_TOKEN) {
                val token = msg.payload
                logDiag("TV requested AUTH_TYPE_TOKEN challenge (${token.size} bytes). Signing token with SHA-1 DigestInfo RSA PKCS#1 v1.5...")
                val signature = keyManager.signToken(keyPair.private, token)

                logDiag("Sending CMD_AUTH AUTH_TYPE_SIGNATURE (${signature.size} bytes)...")
                AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_SIGNATURE, 0, signature).writeTo(outStream)
                msg = AdbMessage.readFrom(inStream)
                logDiag("Received response to SIGNATURE: cmd=0x${Integer.toHexString(msg.command)}, arg0=${msg.arg0}, arg1=${msg.arg1}")

                if (msg.command == AdbMessage.CMD_AUTH) {
                    val pubKeyBytes = keyManager.getAdbPublicKeyString(keyPair.public).toByteArray(Charsets.UTF_8)
                    logDiag("TV requested RSAPUBLICKEY. Sending AOSP public key string (${pubKeyBytes.size} bytes)...")
                    AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_RSAPUBLICKEY, 0, pubKeyBytes).writeTo(outStream)
                    msg = AdbMessage.readFrom(inStream)
                    logDiag("Received response to RSAPUBLICKEY: cmd=0x${Integer.toHexString(msg.command)}, arg0=${msg.arg0}, arg1=${msg.arg1}")
                }
            }

            if (msg.command != AdbMessage.CMD_CNXN) {
                val err = "ADB connection refused by TV. Expected CMD_CNXN (0x4e584e43) but received 0x${Integer.toHexString(msg.command)}"
                logDiag(err)
                return@withContext Result.failure(IllegalStateException(err))
            }

            maxPayloadSize = msg.arg1
            logDiag("CNXN Established! Max payload size: $maxPayloadSize")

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
            logDiag("Device Info parsed successfully: $devInfo")
            Result.success(devInfo)
        } catch (e: Exception) {
            logDiag("Connection Exception: ${e.localizedMessage}")
            close()
            Result.failure(e)
        }
    }

    suspend fun executeRawShellCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        val outStream = outputStream ?: run {
            close()
            return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV (Output stream null)"))
        }
        val inStream = inputStream ?: run {
            close()
            return@withContext Result.failure(AdbConnectionClosedException("Not connected to TV (Input stream null)"))
        }

        try {
            val localId = localIdCounter.getAndIncrement()
            val destination = "shell:$command\u0000".toByteArray(Charsets.UTF_8)

            logDiag("Sending CMD_OPEN (localId=$localId) for shell command: '$command'")
            AdbMessage(AdbMessage.CMD_OPEN, localId, 0, destination).writeTo(outStream)

            var msg: AdbMessage
            var remoteId = -1

            while (true) {
                msg = AdbMessage.readFrom(inStream)
                logDiag("Read packet for CMD_OPEN(localId=$localId): cmd=0x${Integer.toHexString(msg.command)}, arg0=${msg.arg0}, arg1=${msg.arg1}, payloadLen=${msg.payload.size}")

                if (msg.command == AdbMessage.CMD_OKAY && msg.arg1 == localId) {
                    remoteId = msg.arg0
                    break
                } else if (msg.command == AdbMessage.CMD_CLSE) {
                    AdbMessage(AdbMessage.CMD_CLSE, msg.arg1, msg.arg0).writeTo(outStream)
                    if (msg.arg1 == localId) {
                        return@withContext Result.failure(
                            IllegalStateException("TV closed shell stream for '$command' before opening (arg0=${msg.arg0}, arg1=${msg.arg1})")
                        )
                    }
                } else {
                    logDiag("Stale/unexpected packet received (cmd=0x${Integer.toHexString(msg.command)}, arg0=${msg.arg0}, arg1=${msg.arg1}). Continuing to wait for CMD_OKAY...")
                }
            }

            val sb = StringBuilder()

            while (true) {
                msg = AdbMessage.readFrom(inStream)
                when (msg.command) {
                    AdbMessage.CMD_WRTE -> {
                        if (msg.arg1 == localId) {
                            sb.append(String(msg.payload, Charsets.UTF_8))
                            AdbMessage(AdbMessage.CMD_OKAY, localId, remoteId).writeTo(outStream)
                        }
                    }
                    AdbMessage.CMD_CLSE -> {
                        logDiag("Received CMD_CLSE for stream localId=$localId, remoteId=$remoteId. Sending CMD_CLSE ACK...")
                        AdbMessage(AdbMessage.CMD_CLSE, localId, remoteId).writeTo(outStream)
                        break
                    }
                    else -> {}
                }
            }

            Result.success(sb.toString().trim())
        } catch (e: SocketException) {
            logDiag("SocketException during command execution: ${e.localizedMessage}")
            close()
            Result.failure(AdbConnectionClosedException("Broken pipe or ADB socket exception: ${e.localizedMessage}", e))
        } catch (e: EOFException) {
            logDiag("EOFException during command execution: ${e.localizedMessage}")
            close()
            Result.failure(AdbConnectionClosedException("ADB socket disconnected (EOF): ${e.localizedMessage}", e))
        } catch (e: Exception) {
            logDiag("executeRawShellCommand Exception for '$command': ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun executeShellCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        val wrappedCmd = "$command; echo \"__EXIT_CODE:\$?\""
        val rawRes = executeRawShellCommand(wrappedCmd)
        if (rawRes.isFailure) return@withContext rawRes

        val rawOutput = rawRes.getOrThrow()
        val exitCodeLine = rawOutput.lineSequence().lastOrNull { it.contains("__EXIT_CODE:") }

        if (exitCodeLine != null) {
            val outputBody = rawOutput.substringBefore("__EXIT_CODE:").trim()
            val exitCodeStr = exitCodeLine.substringAfter("__EXIT_CODE:").trim().takeWhile { it.isDigit() }
            val exitCode = exitCodeStr.toIntOrNull() ?: -1

            if (exitCode == 0) {
                Result.success(outputBody)
            } else {
                Result.failure(IllegalStateException("Shell command '$command' failed with exit code $exitCode: $outputBody"))
            }
        } else {
            Result.success(rawOutput)
        }
    }

    suspend fun pushString(remotePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val parentDir = if (remotePath.contains("/")) remotePath.substringBeforeLast("/") else ""
            if (parentDir.isNotBlank()) {
                executeShellCommand("mkdir -p $parentDir")
            }

            val b64 = Base64.getEncoder().encodeToString(content.toByteArray(Charsets.UTF_8))
            val cmd = "echo '$b64' | base64 -d > $remotePath"
            val res = executeShellCommand(cmd)
            res.map { Unit }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushBytes(remotePath: String, bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val parentDir = if (remotePath.contains("/")) remotePath.substringBeforeLast("/") else ""
            if (parentDir.isNotBlank()) {
                executeShellCommand("mkdir -p $parentDir")
            }

            val b64 = Base64.getEncoder().encodeToString(bytes)
            val cmd = "echo '$b64' | base64 -d > $remotePath"
            val res = executeShellCommand(cmd)
            res.map { Unit }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun takeScreenshot(): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val capRes = executeShellCommand("screencap -p /sdcard/screen.png")
            if (capRes.isFailure) return@withContext Result.failure(capRes.exceptionOrNull() ?: Exception("Screencap failed"))

            val b64Res = executeShellCommand("base64 /sdcard/screen.png")
            executeShellCommand("rm -f /sdcard/screen.png")

            b64Res.map { b64 ->
                val cleanB64 = b64.replace("\r", "").replace("\n", "").trim()
                Base64.getDecoder().decode(cleanB64)
            }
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
