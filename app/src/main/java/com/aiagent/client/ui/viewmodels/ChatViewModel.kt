package com.aiagent.client.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aiagent.client.data.local.ChatHistoryDao
import com.aiagent.client.data.local.ChatMessageEntity
import com.aiagent.client.data.security.SecureStorage
import com.aiagent.client.domain.repository.AiRepository
import com.aiagent.client.domain.repository.ChatMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastResponse: String = "",
    val suggestedCode: String? = null,
    val suggestedFilePath: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val aiRepository: AiRepository,
    private val secureStorage: SecureStorage,
    private val chatHistoryDao: ChatHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val sessionId = "default_session"

    init {
        loadHistory()
    }

    private fun loadHistory() {
        viewModelScope.launch {
            chatHistoryDao.getMessagesForSession(sessionId).collect { entities ->
                val messages = entities.map { entity ->
                    ChatMessage(role = entity.role, content = entity.content)
                }
                _uiState.value = _uiState.value.copy(messages = messages)
            }
        }
    }

    fun sendMessage(content: String) {
        viewModelScope.launch {
            val apiKey = secureStorage.getApiKey()
            val baseUrl = secureStorage.getBaseUrl()
            val model = secureStorage.getModel()

            if (apiKey.isNullOrBlank() || baseUrl.isNullOrBlank() || model.isNullOrBlank()) {
                _uiState.value = _uiState.value.copy(error = "Настройки API не настроены")
                return@launch
            }

            val userMessage = ChatMessage.user(content)
            val currentMessages = _uiState.value.messages + userMessage
            
            // Save user message to history
            chatHistoryDao.insertMessage(
                ChatMessageEntity(
                    role = "user",
                    content = content,
                    sessionId = sessionId
                )
            )

            _uiState.value = _uiState.value.copy(
                messages = currentMessages,
                isLoading = true,
                error = null
            )

            try {
                aiRepository.streamChat(
                    messages = currentMessages,
                    apiKey = apiKey,
                    baseUrl = baseUrl,
                    model = model
                ).collect { response ->
                    val (text, _) = response
                    
                    val assistantMessage = ChatMessage.assistant(text)
                    
                    // Save assistant message to history
                    chatHistoryDao.insertMessage(
                        ChatMessageEntity(
                            role = "assistant",
                            content = text,
                            sessionId = sessionId
                        )
                    )

                    // Extract code blocks from response
                    val codeBlock = extractCodeBlock(text)
                    val filePath = extractFilePath(text)

                    _uiState.value = _uiState.value.copy(
                        messages = currentMessages + assistantMessage,
                        isLoading = false,
                        lastResponse = text,
                        suggestedCode = codeBlock,
                        suggestedFilePath = filePath
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = e.message ?: "Неизвестная ошибка",
                    isLoading = false
                )
            }
        }
    }

    private fun extractCodeBlock(text: String): String? {
        val regex = "```(?:kotlin|java|py|js|ts)?\n(.*?)```".toRegex(RegexOption.DOT_MATCHES_ALL)
        return regex.find(text)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractFilePath(text: String): String? {
        val regex = "```(?:kotlin|java|py|js|ts)?[\\s]*([^`\n]*)".toRegex()
        return regex.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun clearSuggestion() {
        _uiState.value = _uiState.value.copy(suggestedCode = null, suggestedFilePath = null)
    }
}
