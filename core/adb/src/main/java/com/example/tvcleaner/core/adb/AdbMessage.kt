package com.example.tvcleaner.core.adb

import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class AdbMessage(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0)
) {
    val checksum: Int = calculateChecksum(payload)
    val magic: Int = command xor -0x1

    fun writeTo(outputStream: OutputStream) {
        val buffer = ByteBuffer.allocate(HEADER_LENGTH + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(command)
        buffer.putInt(arg0)
        buffer.putInt(arg1)
        buffer.putInt(payload.size)
        buffer.putInt(checksum)
        buffer.putInt(magic)
        buffer.put(payload)
        outputStream.write(buffer.array())
        outputStream.flush()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdbMessage) return false
        return command == other.command && arg0 == other.arg0 && arg1 == other.arg1 && payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = command
        result = 31 * result + arg0
        result = 31 * result + arg1
        result = 31 * result + payload.contentHashCode()
        return result
    }

    companion object {
        const val HEADER_LENGTH = 24
        const val MAX_PAYLOAD_SIZE = 16 * 1024 * 1024 // 16 MB max payload bound

        const val CMD_SYNC = 0x434e5953
        const val CMD_CNXN = 0x4e584e43
        const val CMD_AUTH = 0x48545541
        const val CMD_OPEN = 0x4e45504f
        const val CMD_OKAY = 0x59414b4f
        const val CMD_CLSE = 0x45534c43
        const val CMD_WRTE = 0x45545257

        const val AUTH_TYPE_TOKEN = 1
        const val AUTH_TYPE_SIGNATURE = 2
        const val AUTH_TYPE_RSAPUBLICKEY = 3

        fun calculateChecksum(payload: ByteArray): Int {
            var sum = 0
            for (b in payload) {
                sum += b.toInt() and 0xFF
            }
            return sum
        }

        fun readFrom(inputStream: InputStream): AdbMessage {
            val headerBuffer = ByteArray(HEADER_LENGTH)
            var readBytes = 0
            while (readBytes < HEADER_LENGTH) {
                val count = inputStream.read(headerBuffer, readBytes, HEADER_LENGTH - readBytes)
                if (count < 0) throw java.io.EOFException("Connection closed while reading ADB header")
                readBytes += count
            }

            val buffer = ByteBuffer.wrap(headerBuffer).order(ByteOrder.LITTLE_ENDIAN)
            val command = buffer.int
            val arg0 = buffer.int
            val arg1 = buffer.int
            val dataLength = buffer.int
            val checksum = buffer.int
            val magic = buffer.int

            require(command xor -0x1 == magic) { "ADB header magic mismatch" }
            require(dataLength in 0..MAX_PAYLOAD_SIZE) { "ADB message payload size $dataLength exceeds maximum limit of $MAX_PAYLOAD_SIZE bytes" }

            val payloadBuffer = ByteArray(dataLength)
            var payloadRead = 0
            while (payloadRead < dataLength) {
                val count = inputStream.read(payloadBuffer, payloadRead, dataLength - payloadRead)
                if (count < 0) throw java.io.EOFException("Connection closed while reading ADB payload")
                payloadRead += count
            }

            require(calculateChecksum(payloadBuffer) == checksum) { "ADB payload checksum mismatch" }

            return AdbMessage(command, arg0, arg1, payloadBuffer)
        }
    }
}
