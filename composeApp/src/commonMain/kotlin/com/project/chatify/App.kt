package com.project.chatify

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.project.chatify.di.appModules
import com.project.chatify.presentation.SplashScreen
import com.project.chatify.presentation.screen.ConversationsListScreen
import com.project.chatify.presentation.screen.MessagesScreen
import com.project.chatify.presentation.viewmodel.ChatViewModel
import com.project.chatify.presentation.viewmodel.ConversationsViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import com.project.chatify.utils.PlatformBackHandler

@Composable
fun App() {
    KoinApplication(application = {
        modules(appModules)
    }) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                ChatAppNavHost()
            }
        }
    }
}

@Composable
private fun ChatAppNavHost() {
    var showSplash by remember { mutableStateOf(true) }
    var currentScreen by remember { mutableStateOf<Screen>(Screen.ConversationsList) }
    var selectedSessionId by remember { mutableStateOf<String?>(null) }

    if (showSplash) {
        SplashScreen(onSplashFinished = {
            showSplash = false
        })
        return
    }

    when (val screen = currentScreen) {
        is Screen.ConversationsList -> {
            val viewModel = koinViewModel<ConversationsViewModel>()

            ConversationsListScreen(
                viewModel = viewModel,
                onSessionClick = { sessionId ->
                    selectedSessionId = sessionId
                    currentScreen = Screen.Messages
                },
                onNewSessionClick = {
                    viewModel.createNewSession { newSessionId ->
                        selectedSessionId = newSessionId
                        currentScreen = Screen.Messages
                    }
                }
            )
        }

        is Screen.Messages -> {
            val viewModel = koinViewModel<ChatViewModel>()

            // ✅ Fix System Back Button
            PlatformBackHandler {
                currentScreen = Screen.ConversationsList
                selectedSessionId = null
            }

            selectedSessionId?.let { sessionId ->
                MessagesScreen(
                    sessionId = sessionId,
                    viewModel = viewModel,
                    onBackClick = {
                        currentScreen = Screen.ConversationsList
                        selectedSessionId = null
                    }
                )
            }
        }
    }
}

private sealed interface Screen {
    object ConversationsList : Screen
    object Messages : Screen
}

@Preview
@Composable
fun AppPreview() {
    App()
}
