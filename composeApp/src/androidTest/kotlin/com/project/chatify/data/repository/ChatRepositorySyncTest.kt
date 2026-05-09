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
class ChatRepositorySyncTest {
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
    fun testSendMessage_SuccessSync() =
        runBlocking {
            val session = repository.createSession("Test Chat")
            fakeApi.shouldSucceed = true

            repository.sendMessage(session.id, "Hello AI")

            val messages = repository.getMessagesFlow(session.id).first()
            assertEquals(1, messages.size)
            assertFalse("Message should be synced", messages[0].pendingSync)
        }

    @Test
    fun testSendMessage_FailureSync_ThenRetry() =
        runBlocking {
            val session = repository.createSession("Test Chat")

            // Simulating Offline
            fakeApi.shouldSucceed = false
            repository.sendMessage(session.id, "Hello AI")

            var messages = repository.getMessagesFlow(session.id).first()
            assertTrue("Message should be pending sync", messages[0].pendingSync)

            // Simulating Online & Syncing
            fakeApi.shouldSucceed = true
            repository.syncPendingMessages()

            messages = repository.getMessagesFlow(session.id).first()
            assertFalse("Message should now be synced", messages[0].pendingSync)
            assertEquals(1, fakeApi.saveMessageCount)
        }

    @Test
    fun testDeleteSession_OfflineThenSync() =
        runBlocking {
            val session = repository.createSession("Delete Me")

            // Go offline and delete
            fakeApi.shouldSucceed = false
            repository.deleteSession(session.id)

            // Should not be in the flow anymore (soft deleted)
            val sessions = repository.getSessionsFlow().first()
            assertTrue("Session should be hidden", sessions.none { it.id == session.id })

            // Syncing
            fakeApi.shouldSucceed = true
            repository.syncPendingMessages()

            assertEquals(1, fakeApi.deleteSessionCount)
        }

    @Test
    fun testRenameSession_OfflineThenSync() =
        runBlocking {
            val session = repository.createSession("Old Title")

            // Go offline and rename
            fakeApi.shouldSucceed = false
            repository.renameSession(session.id, "New Title")

            var sessions = repository.getSessionsFlow().first()
            val updatedSession = sessions.find { it.id == session.id }
            assertEquals("New Title", updatedSession?.title)
            assertTrue("Should be pending sync", updatedSession?.isPendingSync == true)

            // Syncing
            fakeApi.shouldSucceed = true
            repository.syncPendingMessages()

            sessions = repository.getSessionsFlow().first()
            assertFalse("Should not be pending sync", sessions.find { it.id == session.id }?.isPendingSync == true)
            assertEquals(1, fakeApi.updateTitleCount)
        }

    @Test
    fun testRefreshSessions_DoesNotOverwritePending() =
        runBlocking {
            val session = repository.createSession("Local Change")
            repository.renameSession(session.id, "Local Change Renamed") // pendingSync = 1

            // Remote has different data
            fakeApi.remoteSessions =
                listOf(
                    ChatSessionDto(session.id, "Remote Title", "Last Msg", System.currentTimeMillis()),
                )

            repository.refreshSessions()

            val sessions = repository.getSessionsFlow().first()
            val local = sessions.find { it.id == session.id }
            assertEquals("Local Change Renamed", local?.title)
            assertTrue("Should remain pending sync", local?.isPendingSync == true)
        }

    private class FakeChatApiService : ChatApiService(HttpClient()) {
        var shouldSucceed = true
        var saveMessageCount = 0
        var deleteSessionCount = 0
        var updateTitleCount = 0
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
                saveMessageCount++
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

        override suspend fun deleteSession(sessionId: String): Result<Unit> {
            return if (shouldSucceed) {
                deleteSessionCount++
                Result.success(Unit)
            } else {
                Result.failure(Exception("Network Error"))
            }
        }

        override suspend fun updateSessionTitle(
            sessionId: String,
            newTitle: String,
        ): Result<ChatSessionDto> {
            return if (shouldSucceed) {
                updateTitleCount++
                Result.success(ChatSessionDto(sessionId, newTitle, null, System.currentTimeMillis()))
            } else {
                Result.failure(Exception("Network Error"))
            }
        }

        override suspend fun getChatHistory(sessionId: String): Result<List<ChatMessageDto>> = Result.success(emptyList())

        override suspend fun getChatSessions(): Result<List<ChatSessionDto>> = Result.success(remoteSessions)
    }
}
