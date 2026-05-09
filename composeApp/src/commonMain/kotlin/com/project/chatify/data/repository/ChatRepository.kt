package com.project.chatify.data.repository

import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    /**
     * Returns a reactive stream of all chat sessions, ordered by creation date.
     */
    fun getSessionsFlow(): Flow<List<ChatSession>>

    /**
     * Returns a reactive stream of messages for a specific session.
     */
    fun getMessagesFlow(sessionId: String): Flow<List<ChatMessage>>

    /**
     * Sends a message to the specified session.
     * Handles local persistence, automatic naming, and remote synchronization.
     */
    suspend fun sendMessage(
        sessionId: String,
        messageText: String,
    ): ChatMessage

    /**
     * Creates a new chat session.
     */
    suspend fun createSession(title: String = "New Chat"): ChatSession

    /**
     * Renames an existing session.
     */
    suspend fun renameSession(
        sessionId: String,
        newTitle: String,
    )

    /**
     * Deletes a session and all its associated messages.
     */
    suspend fun deleteSession(sessionId: String)

    /**
     * Synchronizes any locally saved messages that haven't been sent to the server.
     */
    suspend fun syncPendingMessages()

    /**
     * Manually triggers a fetch of all sessions from the server.
     */
    suspend fun refreshSessions(): Result<Unit>

    /**
     * Manually triggers a fetch of messages for a session from the server.
     */
    suspend fun refreshMessages(sessionId: String): Result<Unit>
}
