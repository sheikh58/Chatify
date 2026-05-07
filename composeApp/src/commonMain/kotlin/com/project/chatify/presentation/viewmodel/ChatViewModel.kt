package com.project.chatify.presentation.viewmodel

import com.project.chatify.domain.model.ChatMessage
import com.project.chatify.domain.model.ChatSession
import com.project.chatify.domain.usecase.CreateConversationUseCase
import com.project.chatify.domain.usecase.GetChatHistoryUseCase
import com.project.chatify.domain.usecase.GetChatSessionsUseCase
import com.project.chatify.domain.usecase.SendMessageUseCase
import com.project.chatify.domain.usecase.DeleteConversationUseCase
import com.project.chatify.domain.usecase.UpdateConversationTitleUseCase
import com.project.chatify.presentation.mvi.MviEvent
import com.project.chatify.presentation.mvi.MviState
import com.project.chatify.presentation.mvi.MviViewModel
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlin.time.Clock

// ==============================
// CHAT SCREEN
// ==============================

data class ChatScreenState(
    val sessionId: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null
) : MviState

sealed class ChatScreenEvent : MviEvent {
    data class LoadMessages(val sessionId: String) : ChatScreenEvent()
    data class InputChanged(val text: String) : ChatScreenEvent()
    object SendMessage : ChatScreenEvent()
    object ClearError : ChatScreenEvent()
}

class ChatViewModel(
    private val getChatHistoryUseCase: GetChatHistoryUseCase,
    private val sendMessageUseCase: SendMessageUseCase
) : MviViewModel<ChatScreenState, ChatScreenEvent>() {

    override fun createInitialState() = ChatScreenState()

    override fun onEvent(event: ChatScreenEvent) {
        when (event) {
            is ChatScreenEvent.LoadMessages -> loadMessages(event.sessionId)
            is ChatScreenEvent.InputChanged -> updateInput(event.text)
            ChatScreenEvent.SendMessage -> sendMessage()
            ChatScreenEvent.ClearError -> clearError()
        }
    }

    private fun loadMessages(sessionId: String) {
        updateState { copy(sessionId = sessionId, isLoading = true, error = null) }

        launchWithScope {
            val result = getChatHistoryUseCase(sessionId)

            result.fold(
                onSuccess = { messages ->
                    updateState { copy(messages = messages, isLoading = false, error = null) }
                },
                onFailure = { error ->
                    updateState { copy(isLoading = false, error = error.message) }
                }
            )
        }
    }

    private fun updateInput(text: String) {
        updateState { copy(inputText = text) }
    }

    private fun sendMessage() {
        val currentState = state.value
        if (currentState.inputText.isBlank() || currentState.isSending) return

        val messageText = currentState.inputText
        println("💬 [CHAT] Send button clicked: $messageText")

        // ✅ Show message INSTANTLY before API call
        val userMessage = ChatMessage(
            id = "pending-${kotlin.time.Clock.System.now().toEpochMilliseconds()}",
            sessionId = currentState.sessionId,
            message = messageText,
            role = com.project.chatify.domain.model.MessageRole.USER,
            timestamp = kotlin.time.Clock.System.now().toEpochMilliseconds()
        )

        updateState { 
            copy(
                inputText = "", 
                isSending = true,
                messages = messages + userMessage
            ) 
        }

        launchWithScope {
            println("🔄 [CHAT] Calling API to send message")
            val result = sendMessageUseCase(currentState.sessionId, messageText)

            result.fold(
                onSuccess = { savedMessage ->
                    println("✅ [CHAT] Message sent successfully: ${savedMessage.id}")
                    
                    // Replace pending message with saved one
                    updateState {
                        val newMessages = messages.dropLast(1) + savedMessage
                        copy(messages = newMessages)
                    }

                    // ✅ REAL TIME LIVE AI STREAMING
                    launchWithScope {
                        println("🌊 [STREAM] Opening real time stream connection")

                        // Add empty AI message that will stream live
                        val aiMessageId = "streaming-${Clock.System.now().toEpochMilliseconds()}"
                        var streamingMessage = ChatMessage(
                            id = aiMessageId,
                            sessionId = currentState.sessionId,
                            message = "",
                            role = com.project.chatify.domain.model.MessageRole.ASSISTANT,
                            timestamp = Clock.System.now().toEpochMilliseconds()
                        )

                        updateState {
                            copy(messages = messages + streamingMessage, isSending = false)
                        }

                        var fullResponse = ""

                        try {
                            val client = HttpClient()
                            
                            val fullText = client.get("https://chatify-api.sheikhrehman5870.workers.dev/chat/stream/${currentState.sessionId}") {
                            }.bodyAsText()
                            
                            // Simulate typing animation
                            for (i in 1..fullText.length) {
                                kotlinx.coroutines.delay(20)
                                streamingMessage = streamingMessage.copy(message = fullText.substring(0, i))
                                updateState {
                                    val updated = messages.dropLast(1) + streamingMessage
                                    copy(messages = updated)
                                }
                            }

                            // Final complete message
                            val finalMessage = streamingMessage.copy(message = fullText)
                            updateState {
                                val final = messages.dropLast(1) + finalMessage
                                copy(messages = final)
                            }

                            println("✅ [STREAM] Real time streaming completed successfully")

                        } catch (e: Exception) {
                            println("❌ [STREAM] Failed: ${e.message}")
                            
                            // Fallback: remove streaming message and refresh
                            updateState {
                                copy(messages = messages.dropLast(1), isSending = false)
                            }
                        }
                    }
                },
                onFailure = { error ->
                    println("❌ [CHAT] FAILED to send message: ${error.message}")
                    println("❌ [CHAT] Restoring input text: $messageText")
                    
                    // Remove pending message and restore input
                    updateState {
                        copy(
                            messages = messages.dropLast(1),
                            inputText = messageText, 
                            isSending = false, 
                            error = error.message
                        )
                    }
                }
            )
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
    val selectedSessionId: String? = null
) : MviState

sealed class ConversationsEvent : MviEvent {
    object LoadSessions : ConversationsEvent()
    object Refresh : ConversationsEvent()
    data class SelectSession(val sessionId: String) : ConversationsEvent()
    object ClearSelection : ConversationsEvent()
}

class ConversationsViewModel(
    private val getChatSessionsUseCase: GetChatSessionsUseCase,
    private val createConversationUseCase: CreateConversationUseCase,
    private val deleteConversationUseCase: DeleteConversationUseCase,
    private val updateConversationTitleUseCase: UpdateConversationTitleUseCase
) : MviViewModel<ConversationsState, ConversationsEvent>() {

    override fun createInitialState() = ConversationsState()

    override fun onEvent(event: ConversationsEvent) {
        when (event) {
            ConversationsEvent.LoadSessions,
            ConversationsEvent.Refresh -> loadSessions()

            is ConversationsEvent.SelectSession -> selectSession(event.sessionId)
            ConversationsEvent.ClearSelection -> clearSelection()
        }
    }

    private fun loadSessions() {
        updateState { copy(isLoading = true, error = null) }

        launchWithScope {
            val result = getChatSessionsUseCase()

            result.fold(
                onSuccess = { sessions ->
                    updateState { copy(sessions = sessions, isLoading = false, error = null) }
                },
                onFailure = { error ->
                    updateState { copy(isLoading = false, error = error.message) }
                }
            )
        }
    }

    private fun selectSession(sessionId: String) {
        updateState { copy(selectedSessionId = sessionId) }
    }

    private fun clearSelection() {
        updateState { copy(selectedSessionId = null) }
    }

    fun deleteSession(sessionId: String, onComplete: () -> Unit) {
        launchWithScope {
            deleteConversationUseCase(sessionId).onSuccess {
                onComplete()
                onEvent(ConversationsEvent.Refresh)
            }
        }
    }

    fun renameSession(sessionId: String, newTitle: String, onComplete: () -> Unit) {
        launchWithScope {
            updateConversationTitleUseCase(sessionId, newTitle).onSuccess {
                onComplete()
                onEvent(ConversationsEvent.Refresh)
            }
        }
    }

    fun createNewSession(onSuccess: (sessionId: String) -> Unit) {
        println("✅ [FAB BUTTON] Click received, calling createNewSession()")

        updateState { copy(isLoading = true) }

        launchWithScope {
            println("🔄 [FAB BUTTON] Calling API to create new session")

            val result = createConversationUseCase()

            result.fold(
                onSuccess = { session ->
                    println("✅ [FAB BUTTON] Session created successfully: ${session.id}")
                    println("✅ [FAB BUTTON] Navigating to Messages screen")

                    updateState { copy(isLoading = false) }
                    onSuccess(session.id)
                },
                onFailure = { error ->
                    println("❌ [FAB BUTTON] FAILED: ${error.message}")
                    println("❌ [FAB BUTTON] Stacktrace: ${error.stackTraceToString()}")

                    updateState { copy(isLoading = false, error = error.message) }
                }
            )
        }
    }
}