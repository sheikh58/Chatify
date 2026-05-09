package com.project.chatify.domain.usecase

import com.project.chatify.data.repository.ChatRepository
import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import kotlinx.coroutines.flow.Flow

class ObserveSessionsUseCase(private val repository: ChatRepository) {
    operator fun invoke(): Flow<List<ChatSession>> = repository.getSessionsFlow()
}

class ObserveMessagesUseCase(private val repository: ChatRepository) {
    operator fun invoke(sessionId: String): Flow<List<ChatMessage>> = repository.getMessagesFlow(sessionId)
}

class SendMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(
        sessionId: String,
        messageText: String,
    ): Result<ChatMessage> {
        return runCatching { repository.sendMessage(sessionId, messageText) }
    }
}

class CreateConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(title: String = "New Chat"): Result<ChatSession> {
        return runCatching { repository.createSession(title) }
    }
}

class DeleteConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String): Result<Unit> {
        return runCatching { repository.deleteSession(sessionId) }
    }
}

class UpdateConversationTitleUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(
        sessionId: String,
        newTitle: String,
    ): Result<Unit> {
        return runCatching { repository.renameSession(sessionId, newTitle) }
    }
}

class RefreshSessionsUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.refreshSessions()
}

class RefreshMessagesUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String): Result<Unit> = repository.refreshMessages(sessionId)
}

class SyncPendingMessagesUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke() = repository.syncPendingMessages()
}
