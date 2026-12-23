package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtils {
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltHex(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt.toHex()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        return try {
            val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded.toHex()
        } catch (_: Exception) {
            // Fallback for older API levels without PBKDF2WithHmacSHA256
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.digest(password.toByteArray(Charsets.UTF_8)).toHex()
        }
    }

    fun verifyPassword(password: String, saltHex: String?, expectedHashHex: String?): Boolean {
        if (saltHex.isNullOrBlank() || expectedHashHex.isNullOrBlank()) return false
        return try {
            val computed = hashPassword(password, saltHex).hexToBytes()
            val expected = expectedHashHex.hexToBytes()
            MessageDigest.isEqual(computed, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val clean = trim()
        require(clean.length % 2 == 0) { "Hex inválido" }
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
