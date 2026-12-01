package com.example.expensetracker.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores the user's OpenAI key encrypted with a per-install Android Keystore key. */
class OpenAiKeyStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("ai_credentials", Context.MODE_PRIVATE)

    @Synchronized
    fun read(): String {
        val encoded = preferences.getString(KEY_CIPHERTEXT, null) ?: return ""
        return runCatching {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            val nonce = payload.copyOfRange(0, NONCE_SIZE)
            val ciphertext = payload.copyOfRange(NONCE_SIZE, payload.size)
            Cipher.getInstance(TRANSFORMATION).run {
                init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(TAG_BITS, nonce))
                String(doFinal(ciphertext), Charsets.UTF_8)
            }
        }.getOrElse {
            // A reset Android Keystore key or corrupted preference should not crash app startup.
            preferences.edit().remove(KEY_CIPHERTEXT).apply()
            ""
        }
    }

    @Synchronized
    fun write(apiKey: String) {
        if (apiKey.isBlank()) {
            preferences.edit().remove(KEY_CIPHERTEXT).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val payload = cipher.iv + cipher.doFinal(apiKey.trim().toByteArray(Charsets.UTF_8))
        preferences.edit().putString(KEY_CIPHERTEXT, Base64.encodeToString(payload, Base64.NO_WRAP)).apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generateKey()
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "pesapulse_openai_api_key"
        const val KEY_CIPHERTEXT = "openai_key_ciphertext"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val NONCE_SIZE = 12
        const val TAG_BITS = 128
    }
}
