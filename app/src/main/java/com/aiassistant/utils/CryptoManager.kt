package com.aiassistant.utils

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CryptoManager(private val context: Context) {
    companion object {
        private const val TAG = "CryptoManager"
        private const val KEYSTORE_NAME = "AndroidKeyStore"
        private const val KEY_ALIAS = "AiAssistantKey"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val IV_LENGTH = 12
        const val CIPHER_PREFIX = "enc:v1:"
    }

    @Volatile
    private var cachedKeyStore: KeyStore? = null

    private fun getOrInitKeyStore(): KeyStore? {
        cachedKeyStore?.let { return it }
        return synchronized(this) {
            cachedKeyStore?.let { return@synchronized it }
            runCatching {
                KeyStore.getInstance(KEYSTORE_NAME).apply {
                    load(null)
                    if (!containsAlias(KEY_ALIAS)) {
                        generateKey()
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "AndroidKeyStore initialization failed", e)
            }.getOrNull().also { cachedKeyStore = it }
        }
    }

    private fun generateKey() {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_NAME
        )
        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(keyGenParameterSpec)
        keyGenerator.generateKey()
    }

    private fun getKey(): SecretKey? {
        val ks = getOrInitKeyStore() ?: return null
        return runCatching {
            if (!ks.containsAlias(KEY_ALIAS)) {
                generateKey()
            }
            (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        }.onFailure { e ->
            Log.e(TAG, "Failed to read KeyStore secret key", e)
        }.getOrNull()
    }

    fun isEncrypted(text: String): Boolean = text.startsWith(CIPHER_PREFIX)

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return plainText
        if (isEncrypted(plainText)) return plainText

        val key = getKey() ?: return plainText
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)

            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            // 将IV和加密数据组合
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)

            CIPHER_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed", e)
            plainText
        }
    }

    /**
     * 解密密文。
     * - 若带有 `enc:v1:` 前缀但解密失败（例如换机或系统重置 KeyStore），返回 `null` 而绝不回传原始密文，
     *   避免把 `enc:v1:...` 当成真实密钥发往远端 API 或写入界面。
     * - 若无密文前缀，按历史未加密明文原样返回。
     */
    fun decryptOrNull(encryptedText: String): String? {
        if (encryptedText.isEmpty()) return encryptedText

        val hasPrefix = encryptedText.startsWith(CIPHER_PREFIX)
        val rawCipher = if (hasPrefix) encryptedText.removePrefix(CIPHER_PREFIX) else encryptedText

        return try {
            val combined = Base64.decode(rawCipher, Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH) return if (hasPrefix) null else encryptedText

            val key = getKey() ?: return if (hasPrefix) null else encryptedText
            val iv = combined.sliceArray(0 until IV_LENGTH)
            val encrypted = combined.sliceArray(IV_LENGTH until combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)

            val decrypted = cipher.doFinal(encrypted)
            String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            if (hasPrefix) {
                Log.w(TAG, "Failed to decrypt enc:v1 payload (KeyStore mismatch or corrupted ciphertext)")
                null
            } else {
                // 无前缀说明是旧版明文，原样返回
                encryptedText
            }
        }
    }

    fun decrypt(encryptedText: String): String = decryptOrNull(encryptedText).orEmpty()
}
