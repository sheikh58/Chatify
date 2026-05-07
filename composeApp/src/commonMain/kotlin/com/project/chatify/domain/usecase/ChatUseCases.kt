package com.project.chatify.domain.usecase

import com.project.chatify.data.repository.ChatRepository
import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.model.MessageRole

class GetChatSessionsUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(): Result<List<ChatSession>> {
        return repository.getChatSessions()
    }
}

class GetChatHistoryUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String): Result<List<ChatMessage>> {
        return repository.getChatHistory(sessionId)
    }
}

class SendMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, message: String): Result<ChatMessage> {
        return repository.sendMessage(sessionId, message, MessageRole.USER)
    }
}

class CreateConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(): Result<ChatSession> {
        return repository.createNewSession()
    }
}

class DeleteConversationUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String): Result<Unit> {
        return repository.deleteSession(sessionId)
    }
}

class UpdateConversationTitleUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, newTitle: String): Result<ChatSession> {
        return repository.updateSessionTitle(sessionId, newTitle)
    }
}
