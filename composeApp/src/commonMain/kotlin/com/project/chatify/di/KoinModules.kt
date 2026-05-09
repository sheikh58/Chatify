package com.project.chatify.di

import com.project.chatify.core.network.HttpClientFactory
import com.project.chatify.data.api.ChatApiService
import com.project.chatify.data.repository.ChatRepository
import com.project.chatify.data.repository.ChatRepositoryImpl
import com.project.chatify.domain.usecase.*
import com.project.chatify.presentation.viewmodel.ChatViewModel
import com.project.chatify.presentation.viewmodel.ConversationsViewModel
import com.project.chatify.sync.PendingSyncService
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModules =
    module {
        // HTTP Client
        single { HttpClientFactory.create() }

        // API Service
        single { ChatApiService(httpClient = get()) }

        // Repository - SqlDriver is provided by platform module
        single<ChatRepository> {
            ChatRepositoryImpl(
                sqlDriver = get(),
                apiService = get(),
            )
        }

        single {
            PendingSyncService(get())
        }

        // Use Cases
        factory { ObserveSessionsUseCase(get()) }
        factory { ObserveMessagesUseCase(get()) }
        factory { SendMessageUseCase(get()) }
        factory { CreateConversationUseCase(get()) }
        factory { DeleteConversationUseCase(get()) }
        factory { UpdateConversationTitleUseCase(get()) }
        factory { RefreshSessionsUseCase(get()) }
        factory { RefreshMessagesUseCase(get()) }
        factory { SyncPendingMessagesUseCase(get()) }

        // ViewModels
        viewModel {
            ChatViewModel(
                observeMessages = get(),
                sendMessageUseCase = get(),
                refreshMessages = get(),
                syncPendingMessages = get(),
            )
        }

        viewModel {
            ConversationsViewModel(
                observeSessions = get(),
                refreshSessions = get(),
                createConversation = get(),
                deleteConversation = get(),
                updateConversationTitle = get(),
                syncPendingMessages = get(),
            )
        }
    }
