package com.project.chatify.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.project.chatify.domain.model.MessageRole
import com.project.chatify.presentation.viewmodel.ChatScreenEvent
import com.project.chatify.presentation.viewmodel.ChatViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    sessionId: String,
    viewModel: ChatViewModel,
    onBackClick: () -> Unit,
) {
    val state by viewModel.state.collectAsState()

    // Keep track of which messages have already been animated to avoid re-animating on scroll/recomposition.
    // We use remember(sessionId) to ensure a fresh "warm-up" phase whenever a chat is opened.
    var animatedMessageIds by remember(sessionId) { mutableStateOf(setOf<String>()) }
    var isHistoryInitialized by remember(sessionId) { mutableStateOf(false) }

    // Load messages when screen opens
    LaunchedEffect(sessionId) {
        viewModel.onEvent(ChatScreenEvent.LoadMessages(sessionId))
    }

    // Phase 1: Seed History.
    // While isHistoryInitialized is false, any message we see is added to the "already animated" set.
    LaunchedEffect(state.messages, isHistoryInitialized) {
        if (!isHistoryInitialized) {
            val currentIds = state.messages.map { it.id }
            if (currentIds.isNotEmpty()) {
                animatedMessageIds = animatedMessageIds + currentIds
            }
        }
    }

    // Phase 2: Warm-up completion.
    // Mark history as initialized only after the initial loading and syncing are finished, plus a safety delay.
    LaunchedEffect(state.isLoading, state.isSyncing, sessionId) {
        if (!isHistoryInitialized && !state.isLoading && !state.isSyncing) {
            // Wait to ensure all historical messages have been emitted and seeded
            kotlinx.coroutines.delay(1000)
            isHistoryInitialized = true
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding(),
    ) {
        // ✅ Top Bar with Back Button
        TopAppBar(
            title = { Text("Chat") },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Back")
                }
            },
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
        )
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(16.dp),
            reverseLayout = true,
        ) {
            items(
                items = state.messages.reversed(),
                key = { it.id },
            ) { message ->
                val isAssistant = message.role == MessageRole.ASSISTANT
                val shouldAnimate = isHistoryInitialized && isAssistant && !animatedMessageIds.contains(message.id)

                ChatBubble(
                    message = message.message,
                    isUser = message.role == MessageRole.USER,
                    isFailed = message.isFailed,
                    isSyncing = state.isSyncing,
                    animate = shouldAnimate,
                    onAnimationFinished = {
                        // Mark as animated so it doesn't trigger again on scroll/recomposition
                        animatedMessageIds = animatedMessageIds + message.id
                    },
                    onRetry = { viewModel.onEvent(ChatScreenEvent.RefreshMessages) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.inputText,
                onValueChange = { viewModel.onEvent(ChatScreenEvent.InputChanged(it)) },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                placeholder = { Text("Type a message...") },
                maxLines = 3,
            )

            IconButton(
                onClick = { viewModel.onEvent(ChatScreenEvent.SendMessage) },
                enabled = state.inputText.isNotBlank() && !state.isSending,
            ) {
                if (state.isSending) {
                    CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                } else {
                    Icon(Icons.AutoMirrored.Default.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
fun TypingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = Color.Unspecified,
    onAnimationFinished: () -> Unit = {},
) {
    var displayedText by remember { mutableStateOf("") }

    LaunchedEffect(text) {
        displayedText = ""
        // Small initial delay before starting to "type"
        delay(100)
        for (i in text.indices) {
            displayedText += text[i]
            // Randomize delay slightly for more natural "typing" feel
            delay(if (text[i] == ' ') 40 else 15)
        }
        onAnimationFinished()
    }

    Text(
        text = displayedText,
        modifier = modifier,
        style = style,
        color = color,
    )
}

@Composable
private fun ChatBubble(
    message: String,
    isUser: Boolean,
    isFailed: Boolean = false,
    isSyncing: Boolean = false,
    animate: Boolean = false,
    onAnimationFinished: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    )
                    .padding(12.dp),
        ) {
            if (animate && !isUser) {
                TypingText(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    onAnimationFinished = onAnimationFinished,
                )
            } else {
                Text(
                    text = message,
                    color =
                        if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
        }

        if (isUser) {
            when {
                isSyncing && isFailed -> {
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 4.dp).size(12.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Retrying...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                isFailed -> {
                    Text(
                        text = "Failed to sync. Tap to retry",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier =
                            Modifier
                                .padding(top = 2.dp)
                                .clickable { onRetry() },
                    )
                }
            }
        }
    }
}
