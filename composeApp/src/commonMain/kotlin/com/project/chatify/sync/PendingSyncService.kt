package com.project.chatify.sync

expect class PendingSyncService {
    fun syncPendingMessages()

    fun startPeriodicSync()
}
