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
            .getOrElse { java.util.Base64.getEncoder().encodeToString(bytes) }

    private fun decodeBase64(value: String): ByteArray =
        runCatching { Base64.decode(value, Base64.NO_WRAP) }
            .getOrElse { java.util.Base64.getDecoder().decode(value) }
}
