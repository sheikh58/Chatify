package com.project.chatify.sync

import com.project.chatify.data.repository.ChatRepository
import kotlinx.coroutines.runBlocking

actual class PendingSyncService actual constructor(val chatRepository: ChatRepository) {
    actual fun syncPendingMessages() {
        runBlocking {
            try {
                chatRepository.syncPendingMessages()
            } catch (_: Exception) {
                // Retry on next foreground
            }
        }
    }

    actual fun startPeriodicSync() {
        syncPendingMessages()
    }
}
