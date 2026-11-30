package com.example.tvcleaner.core.adb

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AdbProtocolTest {

    @Test
    fun testAdbMessageEncodingAndDecoding() {
        val originalMessage = AdbMessage(
            command = AdbMessage.CMD_CNXN,
            arg0 = 0x01000000,
            arg1 = 1024,
            payload = "host::".toByteArray(Charsets.UTF_8)
        )

        val outputStream = ByteArrayOutputStream()
        originalMessage.writeTo(outputStream)

        val bytes = outputStream.toByteArray()
        assertEquals(24 + 6, bytes.size)

        val inputStream = ByteArrayInputStream(bytes)
        val decodedHeader = AdbMessage.readFrom(inputStream)

        assertEquals(AdbMessage.CMD_CNXN, decodedHeader.command)
        assertEquals(0x01000000, decodedHeader.arg0)
        assertEquals(1024, decodedHeader.arg1)
        assertEquals(originalMessage.payload.size, decodedHeader.payload.size)
    }

    @Test
    fun testAdbKeyManagerGeneratesAndParsesRsaKeypair() {
        val keyDir = createTempDir("adb_keys_test")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val keyPair = keyManager.getOrCreateKeyPair()
            assertNotNull(keyPair.private)
            assertEquals("RSA", keyPair.private.algorithm)

            val pubKeyStr = keyManager.getAdbPublicKeyString(keyPair.public)
            assertTrue(pubKeyStr.isNotEmpty())
        } finally {
            keyDir.deleteRecursively()
        }
    }

    @Test
    fun testRsaPkcs1v15SignatureForAdbAuth() {
        val keyDir = createTempDir("adb_auth_test")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val keyPair = keyManager.getOrCreateKeyPair()
            val token = "12345678901234567890".toByteArray(Charsets.UTF_8)
            val signature = keyManager.signToken(keyPair.private, token)

            assertNotNull(signature)
            assertEquals(256, signature.size)
        } finally {
            keyDir.deleteRecursively()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun testMalformedHeaderPayloadBounds() {
        val buffer = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = AdbMessage.CMD_CNXN
        buffer.putInt(cmd)
        buffer.putInt(0)
        buffer.putInt(0)
        buffer.putInt(32 * 1024 * 1024) // 32MB exceeds 16MB max
        buffer.putInt(0)
        buffer.putInt(cmd xor -0x1)

        val inStream = ByteArrayInputStream(buffer.array())
        AdbMessage.readFrom(inStream)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testHeaderMagicMismatch() {
        val buffer = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(AdbMessage.CMD_CNXN)
        buffer.putInt(0)
        buffer.putInt(0)
        buffer.putInt(0)
        buffer.putInt(0)
        buffer.putInt(0x12345678) // Mismatched magic

        val inStream = ByteArrayInputStream(buffer.array())
        AdbMessage.readFrom(inStream)
    }

    @Test
    fun testUnsupportedOperationsFailExplicitly() {
        val keyDir = createTempDir("adb_keys_test_unsupported")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val client = AdbClient(keyManager)

            val pushResult = runBlocking { client.pushFile(ByteArrayInputStream(ByteArray(0)), 0L, "b") }
            assertTrue(pushResult.isFailure)
            assertTrue(pushResult.exceptionOrNull() is IllegalStateException)

            val pullResult = runBlocking { client.pullFile("a", ByteArrayOutputStream()) }
            assertTrue(pullResult.isFailure)
            assertTrue(pullResult.exceptionOrNull() is IllegalStateException)

            val screenshotResult = runBlocking { client.takeScreenshot() }
            assertTrue(screenshotResult.isFailure)
            assertTrue(screenshotResult.exceptionOrNull() is IllegalStateException || screenshotResult.exceptionOrNull() is UnsupportedOperationException)
        } finally {
            keyDir.deleteRecursively()
        }
    }
}
