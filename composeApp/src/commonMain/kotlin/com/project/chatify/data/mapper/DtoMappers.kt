package com.project.chatify.data.mapper

import com.project.chatify.data.model.ChatMessageDto
import com.project.chatify.data.model.ChatSessionDto
import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.model.MessageRole
import kotlin.jvm.JvmName

fun ChatMessageDto.toDomain(): ChatMessage {
    return ChatMessage(
        id = id,
        sessionId = sessionId,
        message = message,
        role = MessageRole.valueOf(role.uppercase()),
        timestamp = timestamp,
    )
}

fun ChatSessionDto.toDomain(): ChatSession {
    return ChatSession(
        id = id,
        title = title,
        lastMessage = lastMessage,
        createdAt = createdAt,
    )
}

@JvmName("chatMessageToDomainList")
fun List<ChatMessageDto>.toDomainList(): List<ChatMessage> = map { it.toDomain() }

@JvmName("chatSessionToDomainList")
fun List<ChatSessionDto>.toDomainList(): List<ChatSession> = map { it.toDomain() }
