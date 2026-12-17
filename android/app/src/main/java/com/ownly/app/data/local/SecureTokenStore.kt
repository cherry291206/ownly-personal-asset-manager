package com.ownly.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.ownly.app.BuildConfig
import com.ownly.app.data.remote.dto.UserProfileDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.ownlyDataStore by preferencesDataStore(name = "ownly_secure_prefs")

class SecureTokenStore(private val context: Context) {

    private val gson = Gson()
    private val keyAlias = "ownly_keystore_aes_key"

    private val keyAccessToken = stringPreferencesKey("enc_access_token")
    private val keyRefreshToken = stringPreferencesKey("enc_refresh_token")
    private val keyUserJson = stringPreferencesKey("enc_user_json")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")
    private val keyServerUrl = stringPreferencesKey("server_base_url")
    private val keyThemePref = stringPreferencesKey("theme_preference")
    private val keyLastSyncAt = stringPreferencesKey("last_sync_at")

    @Volatile
    private var cachedReauthToken: String? = null

    @Volatile
    private var cachedReauthExpiryMs: Long = 0L

    val onboardingCompletedFlow: Flow<Boolean> = context.ownlyDataStore.data
        .map { it[keyOnboardingDone] ?: false }

    val themePreferenceFlow: Flow<String> = context.ownlyDataStore.data
        .map { it[keyThemePref] ?: "SYSTEM" }

    val serverUrlFlow: Flow<String> = context.ownlyDataStore.data
        .map { it[keyServerUrl]?.takeIf { url -> url.isNotBlank() } ?: BuildConfig.DEFAULT_BASE_URL }

    val lastSyncAtFlow: Flow<String?> = context.ownlyDataStore.data
        .map { it[keyLastSyncAt] }

    val loggedInUserFlow: Flow<UserProfileDto?> = context.ownlyDataStore.data
        .map { prefs ->
            val enc = prefs[keyUserJson] ?: return@map null
            runCatching {
                val json = decryptString(enc)
                gson.fromJson(json, UserProfileDto::class.java)
            }.getOrNull()
        }

    fun getAccessTokenBlocking(): String? = runBlocking {
        val enc = context.ownlyDataStore.data.first()[keyAccessToken] ?: return@runBlocking null
        runCatching { decryptString(enc) }.getOrNull()
    }

    fun getRefreshTokenBlocking(): String? = runBlocking {
        val enc = context.ownlyDataStore.data.first()[keyRefreshToken] ?: return@runBlocking null
        runCatching { decryptString(enc) }.getOrNull()
    }

    fun getServerBaseUrlBlocking(): String = runBlocking {
        val saved = context.ownlyDataStore.data.first()[keyServerUrl]
        normalizeBaseUrl(saved ?: BuildConfig.DEFAULT_BASE_URL)
    }

    suspend fun saveSession(accessToken: String, refreshToken: String, user: UserProfileDto) {
        val encAccess = encryptString(accessToken)
        val encRefresh = encryptString(refreshToken)
        val encUser = encryptString(gson.toJson(user))
        context.ownlyDataStore.edit { prefs ->
            prefs[keyAccessToken] = encAccess
            prefs[keyRefreshToken] = encRefresh
            prefs[keyUserJson] = encUser
            prefs[keyThemePref] = user.preferredTheme
        }
    }

    suspend fun saveUser(user: UserProfileDto) {
        val encUser = encryptString(gson.toJson(user))
        context.ownlyDataStore.edit { prefs ->
            prefs[keyUserJson] = encUser
            prefs[keyThemePref] = user.preferredTheme
        }
    }

    suspend fun clearSession() {
        cachedReauthToken = null
        cachedReauthExpiryMs = 0L
        context.ownlyDataStore.edit { prefs ->
            prefs.remove(keyAccessToken)
            prefs.remove(keyRefreshToken)
            prefs.remove(keyUserJson)
        }
    }

    suspend fun setOnboardingDone() {
        context.ownlyDataStore.edit { it[keyOnboardingDone] = true }
    }

    suspend fun setServerBaseUrl(rawUrl: String) {
        val normalized = normalizeBaseUrl(rawUrl)
        context.ownlyDataStore.edit { it[keyServerUrl] = normalized }
    }

    suspend fun setLastSyncAt(isoTimestamp: String) {
        context.ownlyDataStore.edit { it[keyLastSyncAt] = isoTimestamp }
    }

    fun cacheReauthToken(token: String, expiresInSeconds: Long) {
        cachedReauthToken = token
        cachedReauthExpiryMs = System.currentTimeMillis() + (expiresInSeconds * 1000L) - 10_000L
    }

    fun getValidReauthToken(): String? {
        val token = cachedReauthToken ?: return null
        return if (System.currentTimeMillis() < cachedReauthExpiryMs) token else {
            cachedReauthToken = null
            null
        }
    }

    fun clearReauthToken() {
        cachedReauthToken = null
        cachedReauthExpiryMs = 0L
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptString(plaintext: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun decryptString(payload: String): String {
        val parts = payload.split(":")
        require(parts.size == 2) { "Malformed encrypted payload" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            var trimmed = raw.trim()
            if (!trimmed.endsWith("/")) trimmed += "/"
            if (!trimmed.endsWith("api/v1/")) {
                trimmed += "api/v1/"
            }
            return trimmed
        }
    }
}
