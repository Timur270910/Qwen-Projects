package com.aiagent.client.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aiagent.client.data.security.SecureStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConfigUiState(
    val apiKey: String = "",
    val baseUrl: String = "",
    val model: String = "gpt-3.5-turbo",
    val isConfigured: Boolean = false,
    val saveSuccess: Boolean = false
)

@HiltViewModel
class ConfigViewModel @Inject constructor(
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigUiState())
    val uiState: StateFlow<ConfigUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            val apiKey = secureStorage.getApiKey() ?: ""
            val baseUrl = secureStorage.getBaseUrl() ?: ""
            val model = secureStorage.getModel() ?: "gpt-3.5-turbo"
            val isConfigured = secureStorage.isConfigured()

            _uiState.value = ConfigUiState(
                apiKey = apiKey,
                baseUrl = baseUrl,
                model = model,
                isConfigured = isConfigured
            )
        }
    }

    fun updateApiKey(key: String) {
        _uiState.value = _uiState.value.copy(apiKey = key, saveSuccess = false)
    }

    fun updateBaseUrl(url: String) {
        _uiState.value = _uiState.value.copy(baseUrl = url, saveSuccess = false)
    }

    fun updateModel(model: String) {
        _uiState.value = _uiState.value.copy(model = model, saveSuccess = false)
    }

    fun saveSettings() {
        viewModelScope.launch {
            secureStorage.saveApiKey(_uiState.value.apiKey)
            secureStorage.saveBaseUrl(_uiState.value.baseUrl)
            secureStorage.saveModel(_uiState.value.model)
            
            _uiState.value = _uiState.value.copy(
                isConfigured = true,
                saveSuccess = true
            )
        }
    }
}
