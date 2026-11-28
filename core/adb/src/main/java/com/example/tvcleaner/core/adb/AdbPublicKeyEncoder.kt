package com.example.tvcleaner.core.adb

import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.interfaces.RSAPublicKey
import java.util.Base64

object AdbPublicKeyEncoder {
    private const val RSANUMWORDS = 64 // 2048 bits / 32 bits = 64 words
    private val R = BigInteger.ONE.shiftLeft(2048) // 2^2048
    private val R2 = R.multiply(R) // R^2

    fun encodePublicKey(publicKey: java.security.PublicKey): ByteArray {
        val rsaKey = publicKey as? RSAPublicKey
            ?: throw IllegalArgumentException("Public key must be RSAPublicKey")

        val n = rsaKey.modulus
        val e = rsaKey.publicExponent

        val b32 = BigInteger.ONE.shiftLeft(32)
        val nLow = n.mod(b32)
        val n0inv = b32.subtract(nLow.modInverse(b32)).mod(b32).toLong()

        val rr = R2.mod(n)

        val buffer = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(RSANUMWORDS)
        buffer.putInt(n0inv.toInt())

        writeBigIntegerAsWords(buffer, n, RSANUMWORDS)
        writeBigIntegerAsWords(buffer, rr, RSANUMWORDS)
        buffer.putInt(e.toInt())

        return buffer.array()
    }

    fun encodePublicKeyString(publicKey: java.security.PublicKey, entryName: String = "tvcleaner@phone"): String {
        val bin = encodePublicKey(publicKey)
        val base64 = Base64.getEncoder().encodeToString(bin)
        return "$base64 $entryName\u0000"
    }

    private fun writeBigIntegerAsWords(buffer: ByteBuffer, value: BigInteger, wordCount: Int) {
        val bytes = value.toByteArray()
        val wordBytes = ByteArray(wordCount * 4)

        var srcIdx = bytes.size - 1
        var dstIdx = 0
        while (srcIdx >= 0 && dstIdx < wordBytes.size) {
            wordBytes[dstIdx] = bytes[srcIdx]
            dstIdx++
            srcIdx--
        }
        buffer.put(wordBytes)
    }
}
