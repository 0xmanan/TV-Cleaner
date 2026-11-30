package com.example.tvcleaner.core.adb

import com.example.tvcleaner.core.model.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger

class AdbConnection(
    private val host: String,
    private val port: Int = 5555,
    private val keyManager: AdbKeyManager
) {
    private var socket: Socket? = null
    var inputStream: InputStream? = null
    var outputStream: OutputStream? = null
    private val localIdCounter = AtomicInteger(1)
    private var maxPayloadSize = 4096

    var connectedDeviceInfo: DeviceInfo? = null
        private set

    val diagnosticLogs = mutableListOf<String>()

    fun logDiag(msg: String) {
        synchronized(diagnosticLogs) {
            diagnosticLogs.add("[${System.currentTimeMillis() % 100000}] $msg")
            if (diagnosticLogs.size > 200) {
                diagnosticLogs.removeAt(0)
            }
        }
    }

    private fun handleUnexpectedMessage(msg: AdbMessage) {
        if (msg.command == AdbMessage.CMD_CLSE) {
            logDiag("ACKing unexpected CLSE for arg1=${msg.arg1}")
            try {
                AdbMessage(AdbMessage.CMD_CLSE, msg.arg1, msg.arg0).writeTo(outputStream!!)
            } catch (_: Exception) {}
        } else if (msg.command == AdbMessage.CMD_WRTE) {
            logDiag("ACKing unexpected WRTE for arg1=${msg.arg1}")
            try {
                AdbMessage(AdbMessage.CMD_OKAY, msg.arg1, msg.arg0).writeTo(outputStream!!)
            } catch (_: Exception) {}
        } else {
            logDiag("Ignored unexpected packet: cmd=0x${Integer.toHexString(msg.command)} arg0=${msg.arg0} arg1=${msg.arg1}")
        }
    }

    inner class AdbStreamImpl(val localId: Int, val remoteId: Int) {
        private var readBuffer = ByteBuffer.allocate(0)
        private var isClosed = false

        suspend fun write(payload: ByteArray) = withContext(Dispatchers.IO) {
            if (isClosed) throw EOFException("Stream $localId is closed")

            var offset = 0
            while (offset < payload.size) {
                val chunkLen = minOf(payload.size - offset, maxPayloadSize)
                val chunk = payload.copyOfRange(offset, offset + chunkLen)
                AdbMessage(AdbMessage.CMD_WRTE, localId, remoteId, chunk).writeTo(outputStream!!)

                // Wait for OKAY
                while (true) {
                    val msg = AdbMessage.readFrom(inputStream!!)
                    if (msg.command == AdbMessage.CMD_OKAY && msg.arg1 == localId) {
                        break
                    } else if (msg.command == AdbMessage.CMD_CLSE && msg.arg1 == localId) {
                        isClosed = true
                        AdbMessage(AdbMessage.CMD_CLSE, localId, remoteId).writeTo(outputStream!!)
                        throw EOFException("Stream closed by remote during write")
                    } else {
                        handleUnexpectedMessage(msg)
                    }
                }
                offset += chunkLen
            }
        }

        suspend fun read(length: Int): ByteArray = withContext(Dispatchers.IO) {
            val out = ByteArrayOutputStream(length)
            var remaining = length

            while (remaining > 0) {
                if (readBuffer.remaining() > 0) {
                    val toRead = minOf(remaining, readBuffer.remaining())
                    val temp = ByteArray(toRead)
                    readBuffer.get(temp)
                    out.write(temp)
                    remaining -= toRead
                } else {
                    if (isClosed) {
                        if (out.size() == 0) throw EOFException("Stream closed before reading $length bytes")
                        break
                    }

                    while (true) {
                        val msg = AdbMessage.readFrom(inputStream!!)
                        if (msg.command == AdbMessage.CMD_WRTE && msg.arg1 == localId) {
                            AdbMessage(AdbMessage.CMD_OKAY, localId, remoteId).writeTo(outputStream!!)
                            readBuffer = ByteBuffer.wrap(msg.payload).order(ByteOrder.LITTLE_ENDIAN)
                            break
                        } else if (msg.command == AdbMessage.CMD_CLSE && msg.arg1 == localId) {
                            isClosed = true
                            AdbMessage(AdbMessage.CMD_CLSE, localId, remoteId).writeTo(outputStream!!)
                            if (out.size() == 0) throw EOFException("Stream closed by remote during read")
                            return@withContext out.toByteArray()
                        } else {
                            handleUnexpectedMessage(msg)
                        }
                    }
                }
            }
            out.toByteArray()
        }

        suspend fun readInt(): Int {
            val bytes = read(4)
            if (bytes.size < 4) throw EOFException("Unexpected end of stream reading int")
            return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int
        }

        suspend fun close() = withContext(Dispatchers.IO) {
            if (isClosed) return@withContext
            AdbMessage(AdbMessage.CMD_CLSE, localId, remoteId).writeTo(outputStream!!)

            while (true) {
                val msg = try { AdbMessage.readFrom(inputStream!!) } catch (e: Exception) { break }
                if (msg.command == AdbMessage.CMD_CLSE && msg.arg1 == localId) {
                    isClosed = true
                    break
                } else if (msg.command == AdbMessage.CMD_WRTE && msg.arg1 == localId) {
                    AdbMessage(AdbMessage.CMD_OKAY, localId, remoteId).writeTo(outputStream!!)
                } else {
                    handleUnexpectedMessage(msg)
                }
            }
        }
    }

    suspend fun openStream(destination: String): AdbStreamImpl = withContext(Dispatchers.IO) {
        val outStream = outputStream ?: throw AdbConnectionClosedException("Not connected")
        val inStream = inputStream ?: throw AdbConnectionClosedException("Not connected")

        val localId = localIdCounter.getAndIncrement()
        val destBytes = "$destination\u0000".toByteArray(Charsets.UTF_8)

        AdbMessage(AdbMessage.CMD_OPEN, localId, 0, destBytes).writeTo(outStream)

        while (true) {
            val msg = AdbMessage.readFrom(inStream)
            if (msg.command == AdbMessage.CMD_OKAY && msg.arg1 == localId) {
                return@withContext AdbStreamImpl(localId, msg.arg0)
            } else if (msg.command == AdbMessage.CMD_CLSE && msg.arg1 == localId) {
                AdbMessage(AdbMessage.CMD_CLSE, msg.arg1, msg.arg0).writeTo(outStream)
                throw IllegalStateException("TV refused to open stream to $destination")
            } else {
                handleUnexpectedMessage(msg)
            }
        }
        @Suppress("UNREACHABLE_CODE")
        AdbStreamImpl(localId, 0)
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

            if (msg.command == AdbMessage.CMD_AUTH && msg.arg0 == AdbMessage.AUTH_TYPE_TOKEN) {
                val token = msg.payload
                val signature = keyManager.signToken(keyPair.private, token)
                AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_SIGNATURE, 0, signature).writeTo(outStream)
                msg = AdbMessage.readFrom(inStream)

                if (msg.command == AdbMessage.CMD_AUTH) {
                    val pubKeyBytes = keyManager.getAdbPublicKeyString(keyPair.public).toByteArray(Charsets.UTF_8)
                    AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_RSAPUBLICKEY, 0, pubKeyBytes).writeTo(outStream)
                    msg = AdbMessage.readFrom(inStream)
                }
            }

            if (msg.command != AdbMessage.CMD_CNXN) {
                val err = "ADB connection refused by TV. Expected CMD_CNXN but received 0x${Integer.toHexString(msg.command)}"
                logDiag(err)
                return@withContext Result.failure(IllegalStateException(err))
            }

            maxPayloadSize = msg.arg1
            logDiag("CNXN Established! Max payload size: $maxPayloadSize")

            val manufacturer = queryGetProp("ro.product.manufacturer").getOrDefault("Unknown")
            val model = queryGetProp("ro.product.model").getOrDefault("Unknown")
            val sdkStr = queryGetProp("ro.build.version.sdk").getOrDefault("0")
            val androidVerStr = queryGetProp("ro.build.version.release").getOrDefault("Unknown")
            val releaseStr = queryGetProp("ro.build.version.incremental").getOrDefault("Unknown")
            val fingerprintStr = queryGetProp("ro.build.fingerprint").getOrDefault("Unknown")

            val devInfo = DeviceInfo(
                id = "$host:$port",
                manufacturer = if (manufacturer.isNotBlank()) manufacturer else "Unknown",
                model = if (model.isNotBlank()) model else "Unknown",
                sdk = sdkStr.toIntOrNull() ?: 0,
                androidVersion = androidVerStr,
                firmware = if (releaseStr != "Unknown") "Incremental $releaseStr ($fingerprintStr)" else fingerprintStr,
                endpoint = "$host:$port"
            )
            connectedDeviceInfo = devInfo
            Result.success(devInfo)
        } catch (e: Exception) {
            logDiag("Connection Exception: ${e.localizedMessage}")
            close()
            Result.failure(e)
        }
    }

    suspend fun executeRawShellCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            logDiag("Executing raw shell command: $command")
            val stream = openStream("shell:$command")
            val sb = ByteArrayOutputStream()

            while (true) {
                try {
                    val chunk = stream.read(4096)
                    if (chunk.isEmpty()) break
                    sb.write(chunk)
                } catch (e: EOFException) {
                    break // Expected closure
                }
            }

            stream.close()
            Result.success(sb.toString(Charsets.UTF_8.name()).trim())
        } catch (e: SocketException) {
            logDiag("SocketException: ${e.localizedMessage}")
            close()
            Result.failure(AdbConnectionClosedException("Broken pipe: ${e.localizedMessage}", e))
        } catch (e: EOFException) {
            logDiag("EOFException: ${e.localizedMessage}")
            close()
            Result.failure(AdbConnectionClosedException("ADB socket disconnected (EOF)", e))
        } catch (e: Exception) {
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
                Result.failure(IllegalStateException("Command failed with exit code $exitCode: $outputBody"))
            }
        } else {
            Result.success(rawOutput)
        }
    }

    suspend fun pushFile(inputStream: InputStream, size: Long, remotePath: String, progress: (Float) -> Unit = {}): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            logDiag("SYNC PUSH initiated to $remotePath (size: $size bytes)")
            val stream = openStream("sync:")

            // SEND command
            val pathMode = "$remotePath,33206".toByteArray(Charsets.UTF_8)
            val req = ByteBuffer.allocate(8 + pathMode.size).order(ByteOrder.LITTLE_ENDIAN)
            req.put("SEND".toByteArray())
            req.putInt(pathMode.size)
            req.put(pathMode)
            stream.write(req.array())

            // DATA chunks
            val syncChunkSize = minOf(65536, maxPayloadSize - 16)
            val buffer = ByteArray(syncChunkSize)
            var totalSent = 0L

            while (true) {
                val read = inputStream.read(buffer)
                if (read <= 0) break
                val dataReq = ByteBuffer.allocate(8 + read).order(ByteOrder.LITTLE_ENDIAN)
                dataReq.put("DATA".toByteArray())
                dataReq.putInt(read)
                dataReq.put(buffer, 0, read)
                stream.write(dataReq.array())
                totalSent += read
                if (size > 0) progress(totalSent.toFloat() / size.toFloat())
            }

            // DONE command
            val doneReq = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            doneReq.put("DONE".toByteArray())
            doneReq.putInt((System.currentTimeMillis() / 1000).toInt())
            stream.write(doneReq.array())

            // Status read
            val statusIdBytes = stream.read(4)
            if (statusIdBytes.size < 4) throw EOFException("Unexpected end of stream waiting for SYNC status")
            val statusStr = String(statusIdBytes, Charsets.UTF_8)

            if (statusStr != "OKAY") {
                val len = stream.readInt()
                val msg = stream.read(len)
                stream.close()
                return@withContext Result.failure(Exception("SYNC push failed: ${String(msg, Charsets.UTF_8)}"))
            }

            stream.close()
            logDiag("SYNC PUSH complete: $totalSent bytes transferred.")
            Result.success(Unit)
        } catch (e: Exception) {
            logDiag("SYNC PUSH exception: ${e.localizedMessage}")
            if (e is SocketException || e is EOFException) close()
            Result.failure(e)
        }
    }

    suspend fun pullFile(remotePath: String, outputStream: OutputStream, progress: (Float) -> Unit = {}): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            logDiag("SYNC PULL initiated from $remotePath")
            val stream = openStream("sync:")

            // STAT command (to get size)
            val pathBytes = remotePath.toByteArray(Charsets.UTF_8)
            val statReq = ByteBuffer.allocate(8 + pathBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            statReq.put("STAT".toByteArray())
            statReq.putInt(pathBytes.size)
            statReq.put(pathBytes)
            stream.write(statReq.array())

            val statIdBytes = stream.read(4)
            if (statIdBytes.size < 4) throw EOFException("Unexpected end of stream waiting for STAT")
            val statId = String(statIdBytes, Charsets.UTF_8)
            if (statId != "STAT") throw IllegalStateException("Expected STAT, got $statId")

            val mode = stream.readInt()
            val size = stream.readInt()
            val mtime = stream.readInt() // Ignored for progress

            if (mode == 0) {
                stream.close()
                return@withContext Result.failure(Exception("File does not exist: $remotePath"))
            }

            // RECV command
            val recvReq = ByteBuffer.allocate(8 + pathBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            recvReq.put("RECV".toByteArray())
            recvReq.putInt(pathBytes.size)
            recvReq.put(pathBytes)
            stream.write(recvReq.array())

            var totalRead = 0L
            while (true) {
                val chunkIdBytes = stream.read(4)
                if (chunkIdBytes.size < 4) throw EOFException("Unexpected end of stream reading chunk ID")
                val chunkId = String(chunkIdBytes, Charsets.UTF_8)
                if (chunkId == "DONE") {
                    break
                } else if (chunkId == "DATA") {
                    val len = stream.readInt()
                    val chunk = stream.read(len)
                    outputStream.write(chunk)
                    totalRead += len
                    if (size > 0) progress(totalRead.toFloat() / size.toFloat())
                } else if (chunkId == "FAIL") {
                    val len = stream.readInt()
                    val msg = stream.read(len)
                    stream.close()
                    return@withContext Result.failure(Exception("SYNC pull failed: ${String(msg, Charsets.UTF_8)}"))
                } else {
                    throw IllegalStateException("Unknown SYNC response: $chunkId")
                }
            }

            stream.close()
            logDiag("SYNC PULL complete: $totalRead bytes transferred.")
            Result.success(Unit)
        } catch (e: Exception) {
            logDiag("SYNC PULL exception: ${e.localizedMessage}")
            if (e is SocketException || e is EOFException) close()
            Result.failure(e)
        }
    }

    suspend fun pushString(remotePath: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        val stream = content.byteInputStream(Charsets.UTF_8)
        val bytes = content.toByteArray(Charsets.UTF_8)

        // Ensure directory exists
        val parentDir = if (remotePath.contains("/")) remotePath.substringBeforeLast("/") else ""
        if (parentDir.isNotBlank()) executeShellCommand("mkdir -p $parentDir")

        pushFile(stream, bytes.size.toLong(), remotePath)
    }

    suspend fun takeScreenshot(): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val capRes = executeShellCommand("screencap -p /sdcard/screen.png")
            if (capRes.isFailure) return@withContext Result.failure(capRes.exceptionOrNull() ?: Exception("Screencap failed"))

            val outStream = ByteArrayOutputStream()
            val pullRes = pullFile("/sdcard/screen.png", outStream)
            executeShellCommand("rm -f /sdcard/screen.png")

            if (pullRes.isSuccess) {
                Result.success(outStream.toByteArray())
            } else {
                Result.failure(pullRes.exceptionOrNull() ?: Exception("Pull screenshot failed"))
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
