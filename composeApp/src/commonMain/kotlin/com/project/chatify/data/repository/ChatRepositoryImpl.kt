package com.project.chatify.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import com.project.chatify.core.currentTimeMillis
import com.project.chatify.core.randomUUID
import com.project.chatify.data.api.ChatApiService
import com.project.chatify.data.model.SaveMessageRequest
import com.project.chatify.database.ChatMessageEntity
import com.project.chatify.database.ChatSessionEntity
import com.project.chatify.database.ChatifyDatabase
import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.model.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ChatRepositoryImpl(
    private val sqlDriver: SqlDriver,
    private val apiService: ChatApiService,
) : ChatRepository {
    private val database: ChatifyDatabase by lazy {
        ChatifyDatabase(sqlDriver)
    }

    private val queries get() = database.chatifyDatabaseQueries

    override fun getSessionsFlow(): Flow<List<ChatSession>> {
        return queries.selectAllSessions().asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getMessagesFlow(sessionId: String): Flow<List<ChatMessage>> {
        return queries.selectMessagesForSession(sessionId).asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun sendMessage(
        sessionId: String,
        messageText: String,
    ): ChatMessage {
        return withContext(Dispatchers.Default) {
            val userMessageId = generateId()
            val now = currentTimeMillis()

            database.transaction {
                // 1. Save user message locally so UI updates immediately (pendingSync = 1)
                queries.insertMessage(
                    id = userMessageId,
                    sessionId = sessionId,
                    message = messageText,
                    role = MessageRole.USER.name,
                    timestamp = now,
                    pendingSync = 1,
                    isFailed = 0,
                )

                // 2. Automatic Session Naming: Update title if it's default
                val existingSession = queries.selectSessionById(sessionId).executeAsOneOrNull()
                val currentTitle = existingSession?.title ?: "New Chat"

                val updatedTitle =
                    if (currentTitle == "New Chat" || currentTitle == "Chat" || currentTitle.isBlank()) {
                        val words = messageText.trim().split("\\s+".toRegex()).take(5)
                        val generatedTitle =
                            words.joinToString(" ").let {
                                if (it.length > 30) it.take(27) + "..." else it
                            }.ifBlank { "Chat" }

                        queries.updateSessionTitle(generatedTitle, sessionId)
                        generatedTitle
                    } else {
                        currentTitle
                    }

                // Update session's last message locally
                queries.updateSession(
                    title = updatedTitle,
                    lastMessage = messageText,
                    id = sessionId,
                )
            }

            // 3. Sync with remote backend
            try {
                // The API call saves the message and triggers AI response on the server
                val response = apiService.sendMessage(sessionId, messageText, userMessageId, now)

                database.transaction {
                    // If the response role is assistant, we insert it immediately.
                    if (response.role.lowercase() == "assistant") {
                        queries.insertMessage(
                            id = response.id,
                            sessionId = response.sessionId,
                            message = response.message,
                            role = MessageRole.ASSISTANT.name,
                            timestamp = response.timestamp,
                            pendingSync = 0,
                            isFailed = 0,
                        )
                    }

                    queries.markMessageSynced(userMessageId)
                }

                // Fetch full history to get the AI response that was generated
                syncRemoteMessages(sessionId)
            } catch (e: Exception) {
                println("❌ [Repo] Send failed: ${e.message}")
                queries.markMessageFailed(userMessageId)
            }

            ChatMessage(
                id = userMessageId,
                sessionId = sessionId,
                message = messageText,
                role = MessageRole.USER,
                timestamp = now,
                pendingSync = true,
            )
        }
    }

    override suspend fun createSession(title: String): ChatSession {
        return withContext(Dispatchers.Default) {
            val id = generateId()
            val now = currentTimeMillis()

            queries.insertSession(
                id = id,
                title = title,
                lastMessage = null,
                createdAt = now,
                pendingSync = 1,
                pendingDelete = 0,
            )

            ChatSession(id = id, title = title, createdAt = now)
        }
    }

    override suspend fun deleteSession(sessionId: String) {
        withContext(Dispatchers.Default) {
            // Soft delete locally first
            queries.markSessionDeleted(sessionId)

            // Attempt remote delete
            apiService.deleteSession(sessionId).onSuccess {
                database.transaction {
                    queries.deleteMessagesForSession(sessionId)
                    queries.deleteSession(sessionId)
                }
            }.onFailure {
                println("❌ [Repo] Remote delete failed for $sessionId, will retry.")
            }
        }
    }

    override suspend fun renameSession(
        sessionId: String,
        newTitle: String,
    ) {
        withContext(Dispatchers.Default) {
            // Update locally and mark as pending sync
            queries.updateSessionTitle(newTitle, sessionId)

            // Attempt remote update
            apiService.updateSessionTitle(sessionId, newTitle).onSuccess {
                queries.markSessionSynced(sessionId)
            }.onFailure {
                println("❌ [Repo] Remote rename failed for $sessionId, will retry.")
            }
        }
    }

    override suspend fun syncPendingMessages() {
        withContext(Dispatchers.Default) {
            // 1. Sync Pending Deletions
            val deletedSessions = queries.selectDeletedSessions().executeAsList()
            deletedSessions.forEach { session ->
                apiService.deleteSession(session.id).onSuccess {
                    database.transaction {
                        queries.deleteMessagesForSession(session.id)
                        queries.deleteSession(session.id)
                    }
                }
            }

            // 2. Sync Pending Session Renames/Creations
            val pendingSessions = queries.selectPendingSessions().executeAsList()
            pendingSessions.forEach { session ->
                apiService.updateSessionTitle(session.id, session.title).onSuccess {
                    queries.markSessionSynced(session.id)
                }
            }

            // 3. Sync Pending Messages
            val pending = queries.selectPendingMessages().executeAsList()
            pending.forEach { msg ->
                try {
                    apiService.saveMessage(
                        SaveMessageRequest(
                            id = msg.id,
                            sessionId = msg.sessionId,
                            message = msg.message,
                            role = msg.role.lowercase(),
                            timestamp = msg.timestamp,
                        ),
                    ).onSuccess {
                        queries.markMessageSynced(msg.id)
                        syncRemoteMessages(msg.sessionId)
                    }.onFailure {
                        queries.markMessageFailed(msg.id)
                    }
                } catch (_: Exception) {
                    queries.markMessageFailed(msg.id)
                }
            }
        }
    }

    override suspend fun refreshSessions(): Result<Unit> =
        withContext(Dispatchers.Default) {
            apiService.getChatSessions().map { sessions ->
                database.transaction {
                    sessions.forEach { dto ->
                        val existing = queries.selectSessionById(dto.id).executeAsOneOrNull()

                        // Logic to avoid overwriting local changes:
                        // Only insert/update if the session is not locally deleted and not pending title/creation sync
                        if (existing == null || (existing.pendingDelete == 0L && existing.pendingSync == 0L)) {
                            queries.insertSession(
                                id = dto.id,
                                title = dto.title,
                                lastMessage = dto.lastMessage,
                                createdAt = dto.createdAt,
                                pendingSync = 0,
                                pendingDelete = 0,
                            )
                        }
                    }
                }
            }
        }

    override suspend fun refreshMessages(sessionId: String): Result<Unit> =
        withContext(Dispatchers.Default) {
            try {
                syncRemoteMessages(sessionId)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun syncRemoteMessages(sessionId: String) {
        val remoteResult = apiService.getChatHistory(sessionId)
        val remoteMessages = remoteResult.getOrNull() ?: return
        val latestMessage = remoteMessages.lastOrNull()

        withContext(Dispatchers.Default) {
            val existingMessages = queries.selectMessagesForSession(sessionId).executeAsList()
            val existingMessageIds = existingMessages.map { it.id }.toSet()
            val pendingSyncIds = existingMessages.filter { it.pendingSync == 1L }.map { it.id }.toSet()

            database.transaction {
                remoteMessages.forEach { dto ->
                    // Only insert if it's new OR if it exists but is NOT pending a local sync
                    if (dto.id !in existingMessageIds || dto.id !in pendingSyncIds) {
                        queries.insertMessage(
                            id = dto.id,
                            sessionId = dto.sessionId,
                            message = dto.message,
                            role = dto.role.uppercase(),
                            timestamp = dto.timestamp,
                            pendingSync = 0,
                            isFailed = 0,
                        )
                    }
                }

                if (latestMessage != null) {
                    val existingSession = queries.selectSessionById(sessionId).executeAsOneOrNull()
                    if (existingSession != null && existingSession.pendingDelete == 0L) {
                        queries.insertSession(
                            id = sessionId,
                            title = existingSession.title,
                            lastMessage = latestMessage.message,
                            createdAt = existingSession.createdAt,
                            pendingSync = existingSession.pendingSync,
                            pendingDelete = 0,
                        )
                    }
                }
            }
        }
    }

    private fun generateId(): String = randomUUID()
}

private fun ChatSessionEntity.toDomain() =
    ChatSession(
        id = id,
        title = title,
        lastMessage = lastMessage,
        createdAt = createdAt,
        isPendingSync = pendingSync == 1L || pendingDelete == 1L,
    )

private fun ChatMessageEntity.toDomain() =
    ChatMessage(
        id = id,
        sessionId = sessionId,
        message = message,
        role =
            try {
                MessageRole.valueOf(role.uppercase())
            } catch (_: Exception) {
                when {
                    role.equals("user", ignoreCase = true) -> MessageRole.USER
                    else -> MessageRole.ASSISTANT
                }
            },
        timestamp = timestamp,
        pendingSync = pendingSync == 1L,
        isFailed = isFailed == 1L,
    )
