package com.project.chatify.domain.model

data class ChatMessage(
    val id: String,
    val sessionId: String,
    val message: String,
    val role: MessageRole,
    val timestamp: Long
)

enum class MessageRole {
    USER, ASSISTANT
}

data class ChatSession(
    val id: String,
    val title: String,
    val lastMessage: String? = null,
    val createdAt: Long
)