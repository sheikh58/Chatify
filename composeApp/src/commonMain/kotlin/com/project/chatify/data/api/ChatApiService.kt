package com.project.chatify.data.api

import com.project.chatify.data.model.ChatMessageDto
import com.project.chatify.data.model.ChatSessionDto
import com.project.chatify.data.model.SaveMessageRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

open class ChatApiService(private val httpClient: HttpClient) {
    private val baseUrl = "https://chatify-api.sheikhrehman5870.workers.dev"

    open suspend fun getChatSessions(): Result<List<ChatSessionDto>> {
        return runCatching {
            httpClient.get("$baseUrl/chat/sessions").body()
        }
    }

    open suspend fun getChatHistory(sessionId: String): Result<List<ChatMessageDto>> {
        return runCatching {
            httpClient.get("$baseUrl/chat/history/$sessionId").body()
        }
    }

    open suspend fun saveMessage(request: SaveMessageRequest): Result<ChatMessageDto> {
        return runCatching {
            println("🌐 [API] POST request to $baseUrl/chat/save with sessionId: ${request.sessionId}")

            httpClient.post("$baseUrl/chat/save") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<ChatMessageDto>()
        }
    }

    open suspend fun createNewSession(): Result<ChatSessionDto> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session") {
                contentType(ContentType.Application.Json)
            }.body()
        }
    }

    open suspend fun deleteSession(sessionId: String): Result<Unit> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session/$sessionId/delete") {
                contentType(ContentType.Application.Json)
            }
            Unit
        }
    }

    open suspend fun updateSessionTitle(
        sessionId: String,
        newTitle: String,
    ): Result<ChatSessionDto> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session/$sessionId/title") {
                contentType(ContentType.Application.Json)
                setBody(mapOf("title" to newTitle))
            }.body()
        }
    }

    open suspend fun sendMessage(
        sessionId: String,
        message: String,
        id: String? = null,
        timestamp: Long? = null,
    ): ChatMessageDto {
        println("🌐 [API] sendMessage sessionId: $sessionId, id: $id")
        val request =
            SaveMessageRequest(
                id = id,
                sessionId = sessionId,
                message = message,
                role = "user",
                timestamp = timestamp,
            )
        return httpClient.post("$baseUrl/chat/save") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body<ChatMessageDto>()
    }
}
