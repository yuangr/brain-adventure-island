package com.example.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts sensitive credentials (API keys, WebDAV passwords) at rest using AndroidKeyStore AES-GCM,
 * with a deterministic app-scoped AES-GCM fallback for Robolectric/JVM unit tests.
 */
object CryptoHelper {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "brain_adventure_secret_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_KEYSTORE = "enc_v1:"
    private const val PREFIX_LOCAL = "local_v1:"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKeystoreKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun getLocalFallbackKey(): SecretKey {
        val seed = "BrainAdventureIsland_KeyMaterial_v1_Salt".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(seed)
        return SecretKeySpec(digest, "AES")
    }

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val ksKey = getOrCreateKeystoreKey()
        val (key, prefix) = if (ksKey != null) {
            ksKey to PREFIX_KEYSTORE
        } else {
            getLocalFallbackKey() to PREFIX_LOCAL
        }
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val packed = ByteArray(1 + iv.size + encrypted.size)
            packed[0] = iv.size.toByte()
            System.arraycopy(iv, 0, packed, 1, iv.size)
            System.arraycopy(encrypted, 0, packed, 1 + iv.size, encrypted.size)
            prefix + Base64.encodeToString(packed, Base64.NO_WRAP)
        } catch (_: Exception) {
            plainText
        }
    }

    fun decrypt(stored: String): String {
        if (stored.isEmpty()) return ""
        val (prefix, key) = when {
            stored.startsWith(PREFIX_KEYSTORE) -> {
                val ksKey = getOrCreateKeystoreKey() ?: return ""
                PREFIX_KEYSTORE to ksKey
            }
            stored.startsWith(PREFIX_LOCAL) -> PREFIX_LOCAL to getLocalFallbackKey()
            else -> return stored // Legacy plaintext compatibility
        }
        return try {
            val payload = stored.removePrefix(prefix)
            val packed = Base64.decode(payload, Base64.NO_WRAP)
            if (packed.size < 2) return ""
            val ivLen = packed[0].toInt() and 0xFF
            if (packed.size <= 1 + ivLen) return ""
            val iv = packed.copyOfRange(1, 1 + ivLen)
            val encrypted = packed.copyOfRange(1 + ivLen, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}
