package com.aiagent.client.domain.repository

import kotlinx.coroutines.flow.Flow

data class TokenUsage(
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int
)

interface AiRepository {
    fun streamChat(
        messages: List<ChatMessage>,
        apiKey: String,
        baseUrl: String,
        model: String
    ): Flow<Pair<String, TokenUsage?>>
}

data class ChatMessage(
    val role: String,
    val content: String
) {
    companion object {
        fun user(content: String) = ChatMessage("user", content)
        fun assistant(content: String) = ChatMessage("assistant", content)
        fun system(content: String) = ChatMessage("system", content)
    }
}
