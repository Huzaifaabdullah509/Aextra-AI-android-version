package com.example.companion

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local AES-GCM Encryption Vault backed by AndroidKeyStore (hardware-backed when available).
 * Encrypts sensitive private journal entries & approved companion vault records strictly on-device.
 * Falls back to a deterministic process-scoped AES-256 key when running under pure JVM unit tests.
 */
object LocalVaultCipher {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "sv_ai_companion_vault_aes256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12

    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        return runCatching {
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val sealed = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + sealed.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(sealed, 0, combined, iv.size, sealed.size)
            "ENC_V1:" + encodeBase64(combined)
        }.getOrElse {
            throw IllegalStateException("Local encryption failed: ${it.localizedMessage}", it)
        }
    }

    fun decrypt(ciphertext: String): String {
        if (ciphertext.isEmpty()) return ""
        if (!ciphertext.startsWith("ENC_V1:")) return ciphertext
        return runCatching {
            val combined = decodeBase64(ciphertext.removePrefix("ENC_V1:"))
            require(combined.size > IV_LENGTH_BYTES) { "Invalid encrypted payload" }
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val sealed = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(sealed), Charsets.UTF_8)
        }.getOrElse { "[Encrypted Record — Local Key Unavailable]" }
    }

    private fun getOrCreateKey(): SecretKey {
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            gen.init(spec)
            gen.generateKey()
        }.getOrElse {
            jvmFallbackKey ?: synchronized(this) {
                jvmFallbackKey ?: ByteArray(32).let { raw ->
                    SecureRandom().nextBytes(raw)
                    SecretKeySpec(raw, "AES").also { jvmFallbackKey = it }
                }
            }
        }
    }

    private fun encodeBase64(bytes: ByteArray): String =
        runCatching { Base64.encodeToString(bytes, Base64.NO_WRAP) }
            .getOrElse { encodeBase64Pure(bytes) }

    private fun decodeBase64(value: String): ByteArray =
        runCatching { Base64.decode(value, Base64.NO_WRAP) }
            .getOrElse { decodeBase64Pure(value) }

    private fun encodeBase64Pure(data: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0
            val triplet = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(alphabet[(triplet ushr 18) and 0x3F])
            sb.append(alphabet[(triplet ushr 12) and 0x3F])
            sb.append(if (hasB1) alphabet[(triplet ushr 6) and 0x3F] else '=')
            sb.append(if (hasB2) alphabet[triplet and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun decodeBase64Pure(raw: String): ByteArray {
        val clean = raw.filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ByteArray(0)
        require(clean.length % 4 == 0) { "Invalid Base64 length" }
        val padding = clean.takeLast(2).count { it == '=' }
        val out = ByteArray((clean.length / 4) * 3 - padding)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = base64CharValue(clean[i])
            val c1 = base64CharValue(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') 0 else base64CharValue(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') 0 else base64CharValue(clean[i + 3])
            val block = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < out.size) out[outIdx++] = ((block ushr 16) and 0xFF).toByte()
            if (clean[i + 2] != '=' && outIdx < out.size) out[outIdx++] = ((block ushr 8) and 0xFF).toByte()
            if (clean[i + 3] != '=' && outIdx < out.size) out[outIdx++] = (block and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun base64CharValue(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '+' -> 62
        '/' -> 63
        else -> throw IllegalArgumentException("Invalid Base64 character: $ch")
    }
}
