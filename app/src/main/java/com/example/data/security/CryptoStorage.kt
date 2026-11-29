package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.secureDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "abhi_web_scanner_prefs"
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class SecurityAndAppPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val languageTag: String = "en",
    val isPinEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val isScreenshotBlocked: Boolean = false,
    val isAutoLockEnabled: Boolean = true,
    val saveHistoryEnabled: Boolean = true,
    val statusFolderUri: String? = null,
)

class CryptoStorage(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val LANGUAGE = stringPreferencesKey("language_tag")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val ENCRYPTED_PIN_BLOB = stringPreferencesKey("encrypted_pin_blob")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SCREENSHOT_BLOCKED = booleanPreferencesKey("screenshot_blocked")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock_enabled")
        val SAVE_HISTORY = booleanPreferencesKey("save_history_enabled")
        val STATUS_FOLDER_URI = stringPreferencesKey("status_folder_uri")
    }

    val preferencesFlow: Flow<SecurityAndAppPreferences> = context.secureDataStore.data.map { prefs ->
        val theme = runCatching {
            ThemePreference.valueOf(prefs[Keys.THEME] ?: ThemePreference.SYSTEM.name)
        }.getOrDefault(ThemePreference.SYSTEM)

        SecurityAndAppPreferences(
            themePreference = theme,
            languageTag = prefs[Keys.LANGUAGE] ?: "en",
            isPinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            isScreenshotBlocked = prefs[Keys.SCREENSHOT_BLOCKED] ?: false,
            isAutoLockEnabled = prefs[Keys.AUTO_LOCK] ?: true,
            saveHistoryEnabled = prefs[Keys.SAVE_HISTORY] ?: true,
            statusFolderUri = prefs[Keys.STATUS_FOLDER_URI],
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.secureDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setLanguageTag(tag: String) {
        context.secureDataStore.edit { it[Keys.LANGUAGE] = tag }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.secureDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setScreenshotBlocked(blocked: Boolean) {
        context.secureDataStore.edit { it[Keys.SCREENSHOT_BLOCKED] = blocked }
    }

    suspend fun setAutoLockEnabled(enabled: Boolean) {
        context.secureDataStore.edit { it[Keys.AUTO_LOCK] = enabled }
    }

    suspend fun setSaveHistoryEnabled(enabled: Boolean) {
        context.secureDataStore.edit { it[Keys.SAVE_HISTORY] = enabled }
    }

    suspend fun setStatusFolderUri(uri: String?) {
        context.secureDataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.STATUS_FOLDER_URI)
            } else {
                prefs[Keys.STATUS_FOLDER_URI] = uri
            }
        }
    }

    suspend fun savePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val encryptedBlob = encryptWithKeystore(hash)
        context.secureDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[Keys.ENCRYPTED_PIN_BLOB] = encryptedBlob
            prefs[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.secureDataStore.data.first()
        val saltB64 = prefs[Keys.PIN_SALT] ?: return false
        val encryptedBlob = prefs[Keys.ENCRYPTED_PIN_BLOB] ?: return false
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val storedHash = decryptWithKeystore(encryptedBlob) ?: return false
            val candidateHash = pbkdf2(pin, salt)
            storedHash.contentEquals(candidateHash)
        }.getOrDefault(false)
    }

    suspend fun disablePin() {
        context.secureDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.ENCRYPTED_PIN_BLOB)
        }
    }

    suspend fun clearSessionSensitivePrefs() {
        context.secureDataStore.edit { prefs ->
            prefs.remove(Keys.STATUS_FOLDER_URI)
        }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 12000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainBytes)
        val combined = ByteArray(1 + iv.size + cipherText.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherText, 0, combined, 1 + iv.size, cipherText.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptWithKeystore(encoded: String): ByteArray? {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size < 2) return null
        val ivLen = combined[0].toInt() and 0xFF
        if (combined.size <= 1 + ivLen) return null
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText)
    }

    private companion object {
        const val KEY_ALIAS = "abhi_web_scanner_pin_aes_key"
    }
}
