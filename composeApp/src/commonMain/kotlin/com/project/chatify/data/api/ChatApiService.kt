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

class ChatApiService(private val httpClient: HttpClient) {
    private val baseUrl = "https://chatify-api.sheikhrehman5870.workers.dev"

    suspend fun getChatSessions(): Result<List<ChatSessionDto>> {
        return runCatching {
            httpClient.get("$baseUrl/chat/sessions").body()
        }
    }

    suspend fun getChatHistory(sessionId: String): Result<List<ChatMessageDto>> {
        return runCatching {
            httpClient.get("$baseUrl/chat/history/$sessionId").body()
        }
    }

    suspend fun saveMessage(request: SaveMessageRequest): Result<ChatMessageDto> {
        return runCatching {
            println("🌐 [API] POST request to $baseUrl/chat/save with sessionId: ${request.sessionId}")
            
            val response = httpClient.post("$baseUrl/chat/save") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            
            println("🌐 [API] Response status: ${response.status}")
            val rawBody = response.body<String>()
            println("🌐 [API] Raw response body: $rawBody")
            
            // Check if this is error
            if (rawBody.startsWith("Error:") || !rawBody.startsWith('{')) {
                error(rawBody)
            }
            
            // Parse json
            kotlinx.serialization.json.Json.decodeFromString<ChatMessageDto>(rawBody)
        }
    }

    suspend fun createNewSession(): Result<ChatSessionDto> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session") {
                contentType(ContentType.Application.Json)
            }.body()
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session/$sessionId/delete") {
                contentType(ContentType.Application.Json)
            }
            Unit
        }
    }

    suspend fun updateSessionTitle(sessionId: String, newTitle: String): Result<ChatSessionDto> {
        return runCatching {
            httpClient.post("$baseUrl/chat/session/$sessionId/title") {
                contentType(ContentType.Application.Json)
                setBody(mapOf("title" to newTitle))
            }.body()
        }
    }
}
