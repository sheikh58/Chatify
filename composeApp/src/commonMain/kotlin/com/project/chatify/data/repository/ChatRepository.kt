package com.project.chatify.data.repository

import com.project.chatify.data.api.ChatApiService
import com.project.chatify.data.mapper.toDomain
import com.project.chatify.data.mapper.toDomainList
import com.project.chatify.data.model.SaveMessageRequest
import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.model.MessageRole

interface ChatRepository {
    suspend fun getChatSessions(): Result<List<ChatSession>>
    suspend fun getChatHistory(sessionId: String): Result<List<ChatMessage>>
    suspend fun sendMessage(sessionId: String, message: String, role: MessageRole): Result<ChatMessage>
    suspend fun createNewSession(): Result<ChatSession>
    suspend fun deleteSession(sessionId: String): Result<Unit>
    suspend fun updateSessionTitle(sessionId: String, newTitle: String): Result<ChatSession>
}

class ChatRepositoryImpl(private val apiService: ChatApiService) : ChatRepository {

    override suspend fun getChatSessions(): Result<List<ChatSession>> {
        return apiService.getChatSessions().map { it.toDomainList() }
    }

    override suspend fun getChatHistory(sessionId: String): Result<List<ChatMessage>> {
        return apiService.getChatHistory(sessionId).map { it.toDomainList() }
    }

    override suspend fun sendMessage(sessionId: String, message: String, role: MessageRole): Result<ChatMessage> {
        val request = SaveMessageRequest(
            sessionId = sessionId,
            message = message,
            role = role.name.lowercase()
        )
        return apiService.saveMessage(request).map { it.toDomain() }
    }

    override suspend fun createNewSession(): Result<ChatSession> {
        return apiService.createNewSession().map { it.toDomain() }
    }

    override suspend fun deleteSession(sessionId: String): Result<Unit> {
        return apiService.deleteSession(sessionId)
    }

    override suspend fun updateSessionTitle(sessionId: String, newTitle: String): Result<ChatSession> {
        return apiService.updateSessionTitle(sessionId, newTitle).map { it.toDomain() }
    }
}
