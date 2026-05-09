package com.project.chatify.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.project.chatify.data.api.ChatApiService
import com.project.chatify.data.model.ChatMessageDto
import com.project.chatify.data.model.ChatSessionDto
import com.project.chatify.data.model.SaveMessageRequest
import com.project.chatify.database.ChatifyDatabase
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatRepositoryRetryTest {
    private lateinit var driver: SqlDriver
    private lateinit var repository: ChatRepositoryImpl
    private lateinit var fakeApi: FakeChatApiService

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        driver = AndroidSqliteDriver(ChatifyDatabase.Schema, context, null)
        fakeApi = FakeChatApiService()
        repository = ChatRepositoryImpl(driver, fakeApi)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testSendMessage_Failure_SetsIsFailedTrue() =
        runBlocking {
            val session = repository.createSession("Test Chat")
            fakeApi.shouldSucceed = false

            // This will trigger the catch block in sendMessage
            repository.sendMessage(session.id, "Hello AI")

            val messages = repository.getMessagesFlow(session.id).first()
            assertEquals(1, messages.size)
            assertTrue("Message should be marked as failed", messages[0].isFailed)
            assertTrue("Message should still be pending sync", messages[0].pendingSync)
        }

    @Test
    fun testSyncPendingMessages_Failure_SetsIsFailedTrue() =
        runBlocking {
            val session = repository.createSession("Test Chat")

            // Manually insert a pending message or just use sendMessage while offline
            fakeApi.shouldSucceed = false
            repository.sendMessage(session.id, "Hello AI")

            // Now try to sync while still offline
            repository.syncPendingMessages()

            val messages = repository.getMessagesFlow(session.id).first()
            assertTrue("Message should still be marked as failed after failed sync", messages[0].isFailed)
        }

    @Test
    fun testSyncPendingMessages_Success_ResetsIsFailed() =
        runBlocking {
            val session = repository.createSession("Test Chat")

            // 1. Fail first
            fakeApi.shouldSucceed = false
            repository.sendMessage(session.id, "Hello AI")

            var messages = repository.getMessagesFlow(session.id).first()
            assertTrue("Initial state should be failed", messages[0].isFailed)

            // 2. Succeed on retry
            fakeApi.shouldSucceed = true
            repository.syncPendingMessages()

            messages = repository.getMessagesFlow(session.id).first()
            assertFalse("Message should no longer be failed", messages[0].isFailed)
            assertFalse("Message should no longer be pending sync", messages[0].pendingSync)
        }

    @Test
    fun testSendMessage_SuccessAfterFailure_ResetsIsFailed() =
        runBlocking {
            val session = repository.createSession("Test Chat")

            // 1. Send fails
            fakeApi.shouldSucceed = false
            repository.sendMessage(session.id, "Failed Message")

            // 2. Send another one (simulating some connectivity recovery or just another attempt)
            // Note: This test actually checks if a SECOND message can succeed,
            // but let's test specifically the RETRY of the first one via sync.

            fakeApi.shouldSucceed = true
            repository.syncPendingMessages()

            val messages = repository.getMessagesFlow(session.id).first()
            val msg = messages.find { it.message == "Failed Message" }
            assertTrue("Message should be found", msg != null)
            assertFalse("Message should be synced", msg!!.pendingSync)
            assertFalse("Message failure flag should be cleared", msg.isFailed)
        }

    private class FakeChatApiService : ChatApiService(HttpClient()) {
        var shouldSucceed = true
        var remoteSessions = listOf<ChatSessionDto>()

        override suspend fun sendMessage(
            sessionId: String,
            message: String,
            id: String?,
            timestamp: Long?,
        ): ChatMessageDto {
            if (!shouldSucceed) throw Exception("Network Error")
            return ChatMessageDto(
                id = id ?: "msg_id",
                sessionId = sessionId,
                message = message,
                role = "user",
                timestamp = timestamp ?: System.currentTimeMillis(),
            )
        }

        override suspend fun saveMessage(request: SaveMessageRequest): Result<ChatMessageDto> {
            return if (shouldSucceed) {
                Result.success(
                    ChatMessageDto(
                        id = request.id ?: "msg_id",
                        sessionId = request.sessionId,
                        message = request.message,
                        role = request.role,
                        timestamp = request.timestamp ?: System.currentTimeMillis(),
                    ),
                )
            } else {
                Result.failure(Exception("Network Error"))
            }
        }

        override suspend fun deleteSession(sessionId: String): Result<Unit> =
            if (shouldSucceed) Result.success(Unit) else Result.failure(Exception("Network Error"))

        override suspend fun updateSessionTitle(
            sessionId: String,
            newTitle: String,
        ): Result<ChatSessionDto> =
            if (shouldSucceed) {
                Result.success(ChatSessionDto(sessionId, newTitle, null, System.currentTimeMillis()))
            } else {
                Result.failure(Exception("Network Error"))
            }

        override suspend fun getChatHistory(sessionId: String): Result<List<ChatMessageDto>> = Result.success(emptyList())

        override suspend fun getChatSessions(): Result<List<ChatSessionDto>> = Result.success(remoteSessions)
    }
}
