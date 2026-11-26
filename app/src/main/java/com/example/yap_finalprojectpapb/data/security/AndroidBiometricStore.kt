package com.example.yap_finalprojectpapb.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.yap_finalprojectpapb.domain.repository.BiometricStore
import com.example.yap_finalprojectpapb.domain.repository.StoredCredentials
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidBiometricStore(
    context: Context
) : BiometricStore {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isQuickLoginEnabled(): Boolean = prefs.getBoolean(KEY_QUICK_LOGIN_ENABLED, false)

    override fun setQuickLoginEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_QUICK_LOGIN_ENABLED, enabled).apply()
    }

    override fun isAppLockEnabled(): Boolean = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)

    override fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    override fun hasSavedCredentials(): Boolean {
        return !prefs.getString(KEY_CRED_IV, null).isNullOrBlank() &&
            !prefs.getString(KEY_CRED_CT, null).isNullOrBlank()
    }

    override fun getSavedEmail(): String? = prefs.getString(KEY_SAVED_EMAIL, null)

    override fun saveCredentials(email: String, password: String) {
        val trimmedEmail = email.trim()
        require(trimmedEmail.isNotEmpty() && password.isNotEmpty())
        val payload = "$trimmedEmail\n$password".toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        }
        val ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ctBase64 = Base64.encodeToString(cipher.doFinal(payload), Base64.NO_WRAP)
        prefs.edit()
            .putString(KEY_CRED_IV, ivBase64)
            .putString(KEY_CRED_CT, ctBase64)
            .putString(KEY_SAVED_EMAIL, trimmedEmail)
            .putBoolean(KEY_QUICK_LOGIN_ENABLED, true)
            .apply()
    }

    override fun loadCredentials(): StoredCredentials? {
        val ivBase64 = prefs.getString(KEY_CRED_IV, null) ?: return null
        val ctBase64 = prefs.getString(KEY_CRED_CT, null) ?: return null
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val secretKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: return null
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ct = Base64.decode(ctBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            val plain = String(cipher.doFinal(ct), Charsets.UTF_8)
            val sepIndex = plain.indexOf('\n')
            if (sepIndex <= 0) return null
            val email = plain.substring(0, sepIndex)
            val password = plain.substring(sepIndex + 1)
            if (email.isBlank() || password.isEmpty()) return null
            StoredCredentials(email = email, password = password)
        }.onFailure {
            clearCredentials()
        }.getOrNull()
    }

    override fun clearCredentials() {
        prefs.edit()
            .remove(KEY_CRED_IV)
            .remove(KEY_CRED_CT)
            .remove(KEY_SAVED_EMAIL)
            .putBoolean(KEY_QUICK_LOGIN_ENABLED, false)
            .apply()
    }

    override fun clearAll() {
        clearCredentials()
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, false).apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "yap_biometric_prefs"
        private const val KEY_QUICK_LOGIN_ENABLED = "quick_login_enabled"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_CRED_IV = "cred_iv"
        private const val KEY_CRED_CT = "cred_ct"
        private const val KEY_SAVED_EMAIL = "saved_email"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "yap_biometric_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val AES_KEY_BITS = 256
    }
}
