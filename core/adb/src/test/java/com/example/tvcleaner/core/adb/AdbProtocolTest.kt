package com.example.tvcleaner.core.adb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.ServerSocket
import javax.crypto.Cipher
import kotlin.io.createTempDir

class AdbProtocolTest {

    @Test
    fun testAdbMessageSerialization() {
        val payload = "host::test-device".toByteArray(Charsets.UTF_8)
        val msg = AdbMessage(AdbMessage.CMD_CNXN, 0x01000000, 4096, payload)

        val output = ByteArrayOutputStream()
        msg.writeTo(output)

        val input = ByteArrayInputStream(output.toByteArray())
        val readMsg = AdbMessage.readFrom(input)

        assertEquals(msg.command, readMsg.command)
        assertEquals(msg.arg0, readMsg.arg0)
        assertEquals(msg.arg1, readMsg.arg1)
        assertEquals(msg.checksum, readMsg.checksum)
        assertTrue(payload.contentEquals(readMsg.payload))
    }

    @Test
    fun testAdbPublicKeyEncoder524BytesFormat() {
        val keyDir = createTempDir("adb_keys_test_encoder")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val keyPair = keyManager.getOrCreateKeyPair()

            val encodedBytes = AdbPublicKeyEncoder.encodePublicKey(keyPair.public)
            assertEquals(524, encodedBytes.size)

            val pubKeyStr = keyManager.getAdbPublicKeyString(keyPair.public)
            assertTrue(pubKeyStr.contains("tvcleaner@phone"))
        } finally {
            keyDir.deleteRecursively()
        }
    }

    @Test
    fun testAdbKeyManagerPkcs1SigningAndVerification() {
        val keyDir = createTempDir("adb_keys_test_pkcs1")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val keyPair = keyManager.getOrCreateKeyPair()

            val token = "random-auth-token-1234567890".toByteArray(Charsets.UTF_8)
            val signature = keyManager.signToken(keyPair.private, token)

            val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
            cipher.init(Cipher.DECRYPT_MODE, keyPair.public)
            val decryptedToken = cipher.doFinal(signature)

            assertTrue(token.contentEquals(decryptedToken))
        } finally {
            keyDir.deleteRecursively()
        }
    }

    @Test
    fun testAuthHandshakeAccepted() {
        val serverSocket = ServerSocket(0)
        val port = serverSocket.localPort

        val keyDir = createTempDir("adb_keys_test_auth")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val keyPair = keyManager.getOrCreateKeyPair()
            val challengeToken = "adb-challenge-token-1234".toByteArray(Charsets.UTF_8)

            val serverThread = Thread {
                val socket = serverSocket.accept()
                val input = socket.getInputStream()
                val output = socket.getOutputStream()

                // 1. Receive CNXN
                val cnxnMsg = AdbMessage.readFrom(input)
                assertEquals(AdbMessage.CMD_CNXN, cnxnMsg.command)

                // 2. Send AUTH TOKEN challenge
                AdbMessage(AdbMessage.CMD_AUTH, AdbMessage.AUTH_TYPE_TOKEN, 0, challengeToken).writeTo(output)

                // 3. Receive SIGNATURE reply
                val sigMsg = AdbMessage.readFrom(input)
                assertEquals(AdbMessage.CMD_AUTH, sigMsg.command)
                assertEquals(AdbMessage.AUTH_TYPE_SIGNATURE, sigMsg.arg0)

                // Verify signature with client public key
                val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
                cipher.init(Cipher.DECRYPT_MODE, keyPair.public)
                val decrypted = cipher.doFinal(sigMsg.payload)
                assertTrue(challengeToken.contentEquals(decrypted))

                // Send CNXN
                AdbMessage(AdbMessage.CMD_CNXN, 0x01000000, 4096, "device::".toByteArray(Charsets.UTF_8)).writeTo(output)

                // Handle getprop queries
                val props = mapOf(
                    "ro.product.manufacturer" to "Amazon",
                    "ro.product.model" to "AFTMM",
                    "ro.build.version.sdk" to "34",
                    "ro.build.version.release" to "14",
                    "ro.build.fingerprint" to "FireTV/mantis/mantis:14/34"
                )

                for (i in 0 until 5) {
                    val openMsg = AdbMessage.readFrom(input)
                    assertEquals(AdbMessage.CMD_OPEN, openMsg.command)
                    val clientStreamId = openMsg.arg0
                    val req = String(openMsg.payload, Charsets.UTF_8).trim('\u0000').removePrefix("shell:getprop ")

                    AdbMessage(AdbMessage.CMD_OKAY, 100 + i, clientStreamId).writeTo(output)
                    val valStr = props[req] ?: ""
                    AdbMessage(AdbMessage.CMD_WRTE, 100 + i, clientStreamId, "$valStr\n".toByteArray(Charsets.UTF_8)).writeTo(output)
                    AdbMessage.readFrom(input) // ACK OKAY
                    AdbMessage(AdbMessage.CMD_CLSE, 100 + i, clientStreamId).writeTo(output)
                }

                socket.close()
                serverSocket.close()
            }
            serverThread.start()

            val conn = AdbConnection("127.0.0.1", port, keyManager)
            val openResult = kotlinx.coroutines.runBlocking { conn.open() }
            assertTrue(openResult.isSuccess)

            val devInfo = openResult.getOrThrow()
            assertEquals("Amazon", devInfo.manufacturer)
            assertEquals("AFTMM", devInfo.model)
            assertEquals(34, devInfo.sdk)

            conn.close()
            serverThread.join(3000)
        } finally {
            keyDir.deleteRecursively()
        }
    }

    @Test
    fun testUnsupportedOperationsFailExplicitly() {
        val keyDir = createTempDir("adb_keys_test_unsupported")
        try {
            val keyManager = AdbKeyManager(keyDir)
            val client = AdbClient(keyManager)

            val pushResult = kotlinx.coroutines.runBlocking { client.push("a", "b") }
            assertTrue(pushResult.isFailure)
            assertTrue(pushResult.exceptionOrNull() is UnsupportedOperationException)

            val pullResult = kotlinx.coroutines.runBlocking { client.pull("a", "b") }
            assertTrue(pullResult.isFailure)
            assertTrue(pullResult.exceptionOrNull() is UnsupportedOperationException)

            val screenshotResult = kotlinx.coroutines.runBlocking { client.takeScreenshot() }
            assertTrue(screenshotResult.isFailure)
            assertTrue(screenshotResult.exceptionOrNull() is UnsupportedOperationException)
        } finally {
            keyDir.deleteRecursively()
        }
    }
}
