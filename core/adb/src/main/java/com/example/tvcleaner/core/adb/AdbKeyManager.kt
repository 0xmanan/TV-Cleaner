package com.example.tvcleaner.core.adb

import android.content.Context
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher

class AdbKeyManager(private val keyDir: File) {

    constructor(context: Context) : this(File(context.filesDir, "adb_keys").apply { mkdirs() })

    private val privateKeyFile = File(keyDir, "adbkey")
    private val publicKeyFile = File(keyDir, "adbkey.pub")

    fun getOrCreateKeyPair(): KeyPair {
        if (privateKeyFile.exists() && publicKeyFile.exists()) {
            try {
                val privateBytes = Base64.getDecoder().decode(privateKeyFile.readText().trim())
                val publicBytes = Base64.getDecoder().decode(publicKeyFile.readText().trim())

                val keyFactory = KeyFactory.getInstance("RSA")
                val privateKey = keyFactory.generatePrivate(PKCS8EncodedKeySpec(privateBytes))
                val publicKey = keyFactory.generatePublic(X509EncodedKeySpec(publicBytes))
                return KeyPair(publicKey, privateKey)
            } catch (_: Exception) {
                // Regenerate if corrupted
            }
        }

        val keyPairGenerator = KeyPairGenerator.getInstance("RSA")
        keyPairGenerator.initialize(2048)
        val keyPair = keyPairGenerator.generateKeyPair()

        keyDir.mkdirs()
        privateKeyFile.writeText(Base64.getEncoder().encodeToString(keyPair.private.encoded))
        publicKeyFile.writeText(Base64.getEncoder().encodeToString(keyPair.public.encoded))

        return keyPair
    }

    fun signToken(privateKey: PrivateKey, token: ByteArray): ByteArray {
        val sha1DigestInfoPrefix = byteArrayOf(
            0x30.toByte(), 0x21.toByte(), 0x30.toByte(), 0x09.toByte(), 0x06.toByte(),
            0x05.toByte(), 0x2b.toByte(), 0x0e.toByte(), 0x03.toByte(), 0x02.toByte(),
            0x1a.toByte(), 0x05.toByte(), 0x00.toByte(), 0x04.toByte(), 0x14.toByte()
        )

        val tokenBytes = if (token.size == 20) {
            token
        } else {
            MessageDigest.getInstance("SHA-1").digest(token)
        }

        val digestInfo = sha1DigestInfoPrefix + tokenBytes

        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, privateKey)
        return cipher.doFinal(digestInfo)
    }

    fun getAdbPublicKeyString(publicKey: PublicKey): String {
        return AdbPublicKeyEncoder.encodePublicKeyString(publicKey)
    }
}
