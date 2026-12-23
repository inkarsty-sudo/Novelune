package com.novelune.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Remembers the AI provider, and the API key if the writer asks for it. The key is
 * encrypted with a secret that lives in the Android Keystore and can't leave the phone;
 * it is never written in plain text and is not part of any backup.
 * Does file and keystore work — call off the main thread.
 */
class AiSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)

    val endpoint: String get() = prefs.getString("endpoint", null) ?: DEFAULT_ENDPOINT
    val model: String get() = prefs.getString("model", null).orEmpty()

    fun saveProvider(endpoint: String, model: String) {
        prefs.edit().putString("endpoint", endpoint.trim()).putString("model", model.trim()).apply()
    }

    /** Returns false, and stores nothing, when this phone can't encrypt the key. */
    fun saveKey(key: String): Boolean = try {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, createSecret()) }
        val encrypted = cipher.doFinal(key.trim().toByteArray(Charsets.UTF_8))
        prefs.edit().putString("key", encode(encrypted)).putString("key_iv", encode(cipher.iv)).apply()
        true
    } catch (_: Exception) {
        forgetKey()
        false
    }

    /** The remembered key, or null when there is none or it can no longer be read. */
    fun loadKey(): String? = try {
        val encrypted = prefs.getString("key", null)
        val iv = prefs.getString("key_iv", null)
        val secret = existingSecret()
        if (encrypted == null || iv == null || secret == null) null else {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(128, decode(iv)))
            String(cipher.doFinal(decode(encrypted)), Charsets.UTF_8)
        }
    } catch (_: Exception) {
        null
    }

    fun forgetKey() {
        prefs.edit().remove("key").remove("key_iv").apply()
    }

    private fun existingSecret(): SecretKey? =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(ALIAS, null) as? SecretKey

    private fun createSecret(): SecretKey = existingSecret()
        ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
        }.generateKey()

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)

    companion object {
        const val DEFAULT_ENDPOINT = "https://api.openai.com/v1/chat/completions"
        private const val KEYSTORE = "AndroidKeyStore"
        private const val ALIAS = "novelune_ai_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
