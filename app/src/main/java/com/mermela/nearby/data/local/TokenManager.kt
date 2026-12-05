package com.mermela.nearby.data.local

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
import com.mermela.nearby.core.crash.CrashReporter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val crashReporter: CrashReporter,
) {
    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val IS_GUEST_KEY = booleanPreferencesKey("is_guest")
        private val USER_NAME_KEY = stringPreferencesKey("user_name")
        private val USER_EMAIL_KEY = stringPreferencesKey("user_email")
        private val USER_PHOTO_URL_KEY = stringPreferencesKey("user_photo_url")
        private val USER_ID_KEY = stringPreferencesKey("user_id")
        private val DEVICE_ID_KEY = stringPreferencesKey("device_id")
    }

    val accessToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[ACCESS_TOKEN_KEY]?.let(TokenCipher::decrypt)
    }

    val refreshToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[REFRESH_TOKEN_KEY]?.let(TokenCipher::decrypt)
    }

    val isGuest: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_GUEST_KEY] ?: true
    }

    val userName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_NAME_KEY]
    }

    val userEmail: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_EMAIL_KEY]
    }

    val userPhotoUrl: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_PHOTO_URL_KEY]
    }

    val userId: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USER_ID_KEY]
    }
    
    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map { preferences ->
        val token = preferences[ACCESS_TOKEN_KEY]?.let(TokenCipher::decrypt)
        val isGuest = preferences[IS_GUEST_KEY] ?: true
        !token.isNullOrEmpty() && !isGuest
    }

    /** Any active session — guest or real. Drives the splash gate. */
    val hasSession: Flow<Boolean> = context.dataStore.data.map { preferences ->
        !preferences[ACCESS_TOKEN_KEY]?.let(TokenCipher::decrypt).isNullOrEmpty()
    }

    @Volatile
    private var cachedAccessToken: String? = null
    @Volatile
    private var cachedUserId: String? = null

    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        cacheScope.launch {
            context.dataStore.data
                .catch { crashReporter.recordHandledException(it, "TokenManager.seed") }
                .collect { preferences ->
                    cachedAccessToken = preferences[ACCESS_TOKEN_KEY]?.let(TokenCipher::decrypt)?.takeIf { it.isNotBlank() }
                    cachedUserId = preferences[USER_ID_KEY]
                }
        }
    }

    fun currentAccessToken(): String? = cachedAccessToken

    fun currentUserId(): String? = cachedUserId

    suspend fun getOrCreateDeviceId(): String {
        val existing = context.dataStore.data.map { it[DEVICE_ID_KEY] }.first()
        if (!existing.isNullOrEmpty()) return existing
        val generated = java.util.UUID.randomUUID().toString()
        context.dataStore.edit { it[DEVICE_ID_KEY] = generated }
        return generated
    }

    suspend fun saveTokens(accessToken: String, refreshToken: String, isGuest: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = TokenCipher.encrypt(accessToken)
            preferences[REFRESH_TOKEN_KEY] = TokenCipher.encrypt(refreshToken)
            preferences[IS_GUEST_KEY] = isGuest
        }
        cachedAccessToken = accessToken.takeIf { it.isNotBlank() }
    }

    suspend fun saveUserInfo(name: String?, email: String?, photoUrl: String? = null, userId: String? = null) {
        context.dataStore.edit { preferences ->
            if (name != null) preferences[USER_NAME_KEY] = name
            if (email != null) preferences[USER_EMAIL_KEY] = email
            if (photoUrl != null) preferences[USER_PHOTO_URL_KEY] = photoUrl
            if (userId != null) preferences[USER_ID_KEY] = userId
        }
        if (userId != null) cachedUserId = userId
    }

    suspend fun clearTokens() {
        context.dataStore.edit { preferences ->
            preferences.remove(ACCESS_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_KEY)
            preferences.remove(USER_NAME_KEY)
            preferences.remove(USER_EMAIL_KEY)
            preferences.remove(USER_PHOTO_URL_KEY)
            preferences.remove(USER_ID_KEY)
            preferences[IS_GUEST_KEY] = true // Reset to guest state or just clear
        }
        cachedAccessToken = null
        cachedUserId = null
    }
}

private object TokenCipher {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "nearby_auth_token_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "v1:"
    private const val GCM_TAG_BITS = 128

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + encryptedBytes
        return PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    fun decrypt(value: String): String {
        if (!value.startsWith(PREFIX)) return value
        return runCatching {
            val payload = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
            val iv = payload.copyOfRange(0, 12)
            val cipherBytes = payload.copyOfRange(12, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherBytes).toString(Charsets.UTF_8)
        }.getOrNull().orEmpty()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val keySpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(keySpec)
        return keyGenerator.generateKey()
    }
}
