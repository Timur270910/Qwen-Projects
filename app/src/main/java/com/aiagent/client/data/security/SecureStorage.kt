package com.aiagent.client.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureStorage @Inject constructor(
    context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "ai_agent_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val _apiKeyFlow = MutableStateFlow<String?>(null)
    val apiKeyFlow: Flow<String?> = _apiKeyFlow.asStateFlow()

    private val _baseUrlFlow = MutableStateFlow<String?>(null)
    val baseUrlFlow: Flow<String?> = _baseUrlFlow.asStateFlow()

    private val _modelFlow = MutableStateFlow<String?>(null)
    val modelFlow: Flow<String?> = _modelFlow.asStateFlow()

    init {
        loadSettings()
    }

    fun saveApiKey(key: String) {
        sharedPreferences.edit().putString(KEY_API_KEY, key).apply()
        _apiKeyFlow.value = key
    }

    fun saveBaseUrl(url: String) {
        sharedPreferences.edit().putString(KEY_BASE_URL, url).apply()
        _baseUrlFlow.value = url
    }

    fun saveModel(model: String) {
        sharedPreferences.edit().putString(KEY_MODEL, model).apply()
        _modelFlow.value = model
    }

    fun getApiKey(): String? = sharedPreferences.getString(KEY_API_KEY, null)

    fun getBaseUrl(): String? = sharedPreferences.getString(KEY_BASE_URL, null)

    fun getModel(): String? = sharedPreferences.getString(KEY_MODEL, null)

    fun isConfigured(): Boolean {
        return !getApiKey().isNullOrEmpty() && 
               !getBaseUrl().isNullOrEmpty() && 
               !getModel().isNullOrEmpty()
    }

    private fun loadSettings() {
        _apiKeyFlow.value = getApiKey()
        _baseUrlFlow.value = getBaseUrl()
        _modelFlow.value = getModel()
    }

    companion object {
        private const val KEY_API_KEY = "api_key"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
    }
}
