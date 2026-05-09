package com.project.chatify.presentation.viewmodel

import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.usecase.*
import com.project.chatify.presentation.mvi.MviEvent
import com.project.chatify.presentation.mvi.MviState
import com.project.chatify.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job

// ==============================
// CHAT SCREEN
// ==============================

data class ChatScreenState(
    val sessionId: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val isSyncing: Boolean = false,
    val error: String? = null,
) : MviState

sealed class ChatScreenEvent : MviEvent {
    data class LoadMessages(val sessionId: String) : ChatScreenEvent()

    data class InputChanged(val text: String) : ChatScreenEvent()

    object SendMessage : ChatScreenEvent()

    object RefreshMessages : ChatScreenEvent()

    object ClearError : ChatScreenEvent()
}

class ChatViewModel(
    private val observeMessages: ObserveMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val refreshMessages: RefreshMessagesUseCase,
    private val syncPendingMessages: SyncPendingMessagesUseCase,
) : MviViewModel<ChatScreenState, ChatScreenEvent>() {
    private var messagesJob: Job? = null

    override fun createInitialState() = ChatScreenState()

    override fun onEvent(event: ChatScreenEvent) {
        when (event) {
            is ChatScreenEvent.LoadMessages -> loadMessages(event.sessionId)
            is ChatScreenEvent.InputChanged -> updateInput(event.text)
            ChatScreenEvent.SendMessage -> sendMessage()
            ChatScreenEvent.RefreshMessages -> triggerRefresh()
            ChatScreenEvent.ClearError -> clearError()
        }
    }

    private fun loadMessages(sessionId: String) {
        // Prevent loading if it's already the active session
        if (state.value.sessionId == sessionId && messagesJob?.isActive == true) return

        updateState { copy(sessionId = sessionId, isLoading = true, messages = emptyList()) }

        messagesJob?.cancel()
        messagesJob =
            launchWithScope {
                observeMessages(sessionId).collect { messages ->
                    updateState { copy(messages = messages, isLoading = false) }
                }
            }

        // Initial refresh from remote
        triggerRefresh()
    }

    private fun triggerRefresh() {
        val sessionId = state.value.sessionId
        if (sessionId.isBlank()) return

        launchWithScope {
            updateState { copy(isSyncing = true) }
            try {
                syncPendingMessages()
                refreshMessages(sessionId)
            } finally {
                updateState { copy(isSyncing = false) }
            }
        }
    }

    private fun updateInput(text: String) {
        updateState { copy(inputText = text) }
    }

    private fun sendMessage() {
        val currentState = state.value
        if (currentState.inputText.isBlank() || currentState.sessionId.isBlank()) return

        val messageText = currentState.inputText
        updateState { copy(inputText = "", isSending = true, error = null) }

        launchWithScope {
            val result = sendMessageUseCase(currentState.sessionId, messageText)
            result.onFailure { e ->
                updateState {
                    copy(
                        error = e.message ?: "Unable to send message",
                        isSending = false,
                        inputText = messageText,
                    )
                }
            }
            updateState { copy(isSending = false) }
        }
    }

    private fun clearError() {
        updateState { copy(error = null) }
    }
}

// ==============================
// CONVERSATIONS LIST SCREEN
// ==============================

data class ConversationsState(
    val sessions: List<ChatSession> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedSessionId: String? = null,
) : MviState

sealed class ConversationsEvent : MviEvent {
    object LoadSessions : ConversationsEvent()

    object Refresh : ConversationsEvent()

    data class SelectSession(val sessionId: String) : ConversationsEvent()

    object ClearSelection : ConversationsEvent()
}

class ConversationsViewModel(
    private val observeSessions: ObserveSessionsUseCase,
    private val refreshSessions: RefreshSessionsUseCase,
    private val createConversation: CreateConversationUseCase,
    private val deleteConversation: DeleteConversationUseCase,
    private val updateConversationTitle: UpdateConversationTitleUseCase,
    private val syncPendingMessages: SyncPendingMessagesUseCase,
) : MviViewModel<ConversationsState, ConversationsEvent>() {
    private var sessionsJob: Job? = null

    override fun createInitialState() = ConversationsState()

    override fun onEvent(event: ConversationsEvent) {
        when (event) {
            ConversationsEvent.LoadSessions -> startObservingSessions()
            ConversationsEvent.Refresh -> triggerRefresh()
            is ConversationsEvent.SelectSession -> selectSession(event.sessionId)
            ConversationsEvent.ClearSelection -> clearSelection()
        }
    }

    private fun startObservingSessions() {
        if (sessionsJob?.isActive == true) return

        updateState { copy(isLoading = true, error = null) }

        sessionsJob =
            launchWithScope {
                // First, sync any pending offline changes
                try {
                    syncPendingChanges()
                } catch (e: Exception) {
                    println("⚠️ [VM] Initial sync failed: ${e.message}")
                }

                observeSessions().collect { sessions ->
                    updateState { copy(sessions = sessions, isLoading = false) }
                }
            }

        triggerRefresh()
    }

    private fun syncPendingChanges() {
        launchWithScope {
            syncPendingMessages()
        }
    }

    private fun triggerRefresh() {
        launchWithScope {
            syncPendingMessages()
            refreshSessions()
        }
    }

    private fun selectSession(sessionId: String) {
        updateState { copy(selectedSessionId = sessionId) }
    }

    private fun clearSelection() {
        updateState { copy(selectedSessionId = null) }
    }

    fun deleteSession(
        sessionId: String,
        onComplete: () -> Unit,
    ) {
        launchWithScope {
            deleteConversation(sessionId)
            onComplete()
        }
    }

    fun renameSession(
        sessionId: String,
        newTitle: String,
        onComplete: () -> Unit,
    ) {
        launchWithScope {
            updateConversationTitle(sessionId, newTitle)
            onComplete()
        }
    }

    fun createNewSession(onSuccess: (sessionId: String) -> Unit) {
        updateState { copy(isLoading = true) }

        launchWithScope {
            createConversation("New Chat").onSuccess { session ->
                updateState { copy(isLoading = false) }
                onSuccess(session.id)
            }.onFailure {
                updateState { copy(isLoading = false, error = "Failed to create session") }
            }
        }
    }
}
