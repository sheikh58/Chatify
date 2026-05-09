package com.project.chatify.sync

import com.project.chatify.data.repository.ChatRepository

expect class PendingSyncService(
    chatRepository: ChatRepository,
) {
    fun syncPendingMessages()

    fun startPeriodicSync()
}
