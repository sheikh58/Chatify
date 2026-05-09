package com.project.chatify.sync

import com.project.chatify.data.repository.ChatRepository
import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext

actual class PendingSyncService {
    actual fun syncPendingMessages() {
        runBlocking {
            try {
                val koin = GlobalContext.getOrNull() ?: return@runBlocking
                val repo: ChatRepository = koin.get()
                repo.syncPendingMessages()
            } catch (_: Exception) {
                // Retry on next foreground
            }
        }
    }

    actual fun startPeriodicSync() {
        syncPendingMessages()
    }
}
