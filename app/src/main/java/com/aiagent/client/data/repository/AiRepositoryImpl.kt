package com.aiagent.client.data.repository

import com.aiagent.client.domain.repository.AiRepository
import com.aiagent.client.domain.repository.ChatMessage
import com.aiagent.client.domain.repository.TokenUsage
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.headers
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiRepositoryImpl @Inject constructor() : AiRepository {

    private val httpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    override fun streamChat(
        messages: List<ChatMessage>,
        apiKey: String,
        baseUrl: String,
        model: String
    ): Flow<Pair<String, TokenUsage?>> = channelFlow {
        try {
            val response = httpClient.post("$baseUrl/chat/completions") {
                contentType(ContentType.Application.Json)
                headers {
                    append("Authorization", "Bearer $apiKey")
                    append("Content-Type", "application/json")
                }
                setBody(ChatCompletionRequest(
                    model = model,
                    messages = messages.map { 
                        MessageDto(role = it.role, content = it.content) 
                    },
                    stream = false
                ))
            }

            if (response.status.value == 200) {
                val responseBody = response.bodyAsText()
                val chatResponse = Json.decodeFromString<ChatCompletionResponse>(responseBody)
                
                val content = chatResponse.choices.firstOrNull()?.message?.content ?: ""
                val usage = chatResponse.usage?.let {
                    TokenUsage(
                        promptTokens = it.promptTokens,
                        completionTokens = it.completionTokens,
                        totalTokens = it.totalTokens
                    )
                }
                
                send(content to usage)
            } else {
                send("Ошибка API: ${response.status}" to null)
            }
        } catch (e: Exception) {
            send("Ошибка соединения: ${e.message}" to null)
        }
    }
}

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<MessageDto>,
    val stream: Boolean = false
)

@Serializable
data class MessageDto(
    val role: String,
    val content: String
)

@Serializable
data class ChatCompletionResponse(
    val id: String,
    val choices: List<Choice>,
    val usage: UsageDto? = null
)

@Serializable
data class Choice(
    val message: MessageDto,
    val finishReason: String? = null
)

@Serializable
data class UsageDto(
    @SerialName("prompt_tokens")
    val promptTokens: Int,
    @SerialName("completion_tokens")
    val completionTokens: Int,
    @SerialName("total_tokens")
    val totalTokens: Int
)
