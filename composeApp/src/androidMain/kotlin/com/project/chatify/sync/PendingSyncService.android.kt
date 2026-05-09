package com.project.chatify.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.project.chatify.data.repository.ChatRepository
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

actual class PendingSyncService : KoinComponent {
    private val repo: ChatRepository by inject()

    actual fun syncPendingMessages() {
        runBlocking {
            try {
                repo.syncPendingMessages()
            } catch (_: Exception) {
                // Retry later
            }
        }
    }

    actual fun startPeriodicSync() {
        // Platform specific logic if needed
    }

    fun startPeriodicSync(context: Context) {
        val constraints =
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

        val syncRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "pending_message_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest,
        )
    }
}

class SyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {
    private val repo: ChatRepository by inject()

    override suspend fun doWork(): Result {
        return try {
            repo.syncPendingMessages()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
