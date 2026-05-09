package com.project.chatify.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(
    @SerialName("id") val id: String,
    @SerialName("sessionId") val sessionId: String,
    @SerialName("message") val message: String,
    @SerialName("role") val role: String,
    @SerialName("timestamp") val timestamp: Long,
)

@Serializable
data class ChatSessionDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("lastMessage") val lastMessage: String? = null,
    @SerialName("createdAt") val createdAt: Long,
)

@Serializable
data class SaveMessageRequest(
    @SerialName("id") val id: String? = null,
    @SerialName("sessionId") val sessionId: String,
    @SerialName("message") val message: String,
    @SerialName("role") val role: String,
    @SerialName("timestamp") val timestamp: Long? = null,
)
