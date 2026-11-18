package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureTokenStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isAuthenticated = MutableStateFlow(!getAccessToken().isNullOrBlank())
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _sessionExpiredEvent = MutableStateFlow(false)
    val sessionExpiredEvent: StateFlow<Boolean> = _sessionExpiredEvent.asStateFlow()

    @Synchronized
    fun saveSession(accessToken: String, refreshToken: String?, userId: String?, email: String?) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encrypt(accessToken))
            .apply {
                if (!refreshToken.isNullOrBlank()) {
                    putString(KEY_REFRESH_TOKEN, encrypt(refreshToken))
                }
                if (!userId.isNullOrBlank()) {
                    putString(KEY_USER_ID, encrypt(userId))
                }
                if (!email.isNullOrBlank()) {
                    putString(KEY_USER_EMAIL, encrypt(email))
                }
            }
            .commit()
        _sessionExpiredEvent.value = false
        _isAuthenticated.value = true
    }

    @Synchronized
    fun getAccessToken(): String? {
        val raw = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        return decrypt(raw)
    }

    @Synchronized
    fun getRefreshToken(): String? {
        val raw = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
        return decrypt(raw)
    }

    @Synchronized
    fun getUserEmail(): String? {
        val raw = prefs.getString(KEY_USER_EMAIL, null) ?: return null
        return decrypt(raw)
    }

    @Synchronized
    fun clearTokens(expired: Boolean = false) {
        prefs.edit().clear().commit()
        _isAuthenticated.value = false
        _sessionExpiredEvent.value = expired
    }

    fun consumeSessionExpired() {
        _sessionExpiredEvent.value = false
    }

    private fun getOrCreateKey(): SecretKey? = try {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            existing
        } else {
            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generator.generateKey()
        }
    } catch (_: Throwable) {
        null
    }

    private fun encrypt(plainText: String): String {
        val key = getOrCreateKey() ?: return PREFIX_PLAIN + Base64.encodeToString(
            plainText.toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            PREFIX_ENC + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            PREFIX_PLAIN + Base64.encodeToString(
                plainText.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
        }
    }

    private fun decrypt(stored: String): String? {
        return try {
            when {
                stored.startsWith(PREFIX_ENC) -> {
                    val key = getOrCreateKey() ?: return null
                    val bytes = Base64.decode(stored.removePrefix(PREFIX_ENC), Base64.NO_WRAP)
                    if (bytes.size <= GCM_IV_LENGTH) return null
                    val iv = bytes.copyOfRange(0, GCM_IV_LENGTH)
                    val cipherText = bytes.copyOfRange(GCM_IV_LENGTH, bytes.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                    String(cipher.doFinal(cipherText), Charsets.UTF_8)
                }
                stored.startsWith(PREFIX_PLAIN) -> {
                    val bytes = Base64.decode(stored.removePrefix(PREFIX_PLAIN), Base64.NO_WRAP)
                    String(bytes, Charsets.UTF_8)
                }
                else -> stored
            }
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "eldorax_secure_tokens"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "eldorax_token_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val PREFIX_ENC = "enc:"
        private const val PREFIX_PLAIN = "b64:"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
    }
}
