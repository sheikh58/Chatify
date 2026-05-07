package com.project.chatify.di

import com.project.chatify.core.network.HttpClientFactory
import com.project.chatify.data.api.ChatApiService
import com.project.chatify.data.repository.ChatRepository
import com.project.chatify.data.repository.ChatRepositoryImpl
import com.project.chatify.domain.usecase.CreateConversationUseCase
import com.project.chatify.domain.usecase.GetChatHistoryUseCase
import com.project.chatify.domain.usecase.GetChatSessionsUseCase
import com.project.chatify.domain.usecase.SendMessageUseCase
import com.project.chatify.domain.usecase.DeleteConversationUseCase
import com.project.chatify.domain.usecase.UpdateConversationTitleUseCase
import com.project.chatify.presentation.viewmodel.ChatViewModel
import com.project.chatify.presentation.viewmodel.ConversationsViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val coreModule = module {
    single { HttpClientFactory.create() }
}

val apiModule = module {
    singleOf(::ChatApiService)
}

val repositoryModule = module {
    single<ChatRepository> { ChatRepositoryImpl(get()) }
}

val useCaseModule = module {
    singleOf(::GetChatSessionsUseCase)
    singleOf(::GetChatHistoryUseCase)
    singleOf(::SendMessageUseCase)
    singleOf(::CreateConversationUseCase)
    singleOf(::DeleteConversationUseCase)
    singleOf(::UpdateConversationTitleUseCase)
}

val viewModelModule = module {
    viewModelOf(::ChatViewModel)
    viewModelOf(::ConversationsViewModel)
}

val appModules = listOf(
    coreModule,
    apiModule,
    repositoryModule,
    useCaseModule,
    viewModelModule
)