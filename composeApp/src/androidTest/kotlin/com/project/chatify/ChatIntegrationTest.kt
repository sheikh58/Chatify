package com.project.chatify

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ActivityTestRule
import com.project.chatify.core.network.HttpClientFactory
import com.project.chatify.data.api.ChatApiService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatIntegrationTest {
    @get:Rule
    val activityRule = ActivityTestRule(MainActivity::class.java, true, false)

    private val apiService = ChatApiService(HttpClientFactory.create())

    @Test
    fun testCreateSessionAndSendMessage() =
        runBlocking {
            println("🧪 [TEST] Starting full integration test")

            // 1. Test create session
            println("🧪 [TEST] 1. Creating new session")
            val sessionResult = apiService.createNewSession()

            assertTrue("Session creation failed: ${sessionResult.exceptionOrNull()}", sessionResult.isSuccess)
            val session = sessionResult.getOrThrow()

            println("🧪 [TEST] ✅ Session created: ${session.id}")
            assertNotNull("Session id should not be null", session.id)

            // 2. Test send message
            println("🧪 [TEST] 2. Sending test message")
            val messageResult =
                apiService.saveMessage(
                    com.project.chatify.data.model.SaveMessageRequest(
                        sessionId = session.id,
                        message = "Test message from instrumentation test",
                        role = "user",
                    ),
                )

            assertTrue("Send message failed: ${messageResult.exceptionOrNull()}", messageResult.isSuccess)
            val message = messageResult.getOrThrow()

            println("🧪 [TEST] ✅ Message sent: ${message.id}")
            assertNotNull("Message id should not be null", message.id)

            // 3. Test get chat history
            println("🧪 [TEST] 3. Loading chat history")
            val historyResult = apiService.getChatHistory(session.id)

            assertTrue("Get history failed: ${historyResult.exceptionOrNull()}", historyResult.isSuccess)
            val messages = historyResult.getOrThrow()

            println("🧪 [TEST] ✅ Loaded ${messages.size} messages")
            assertTrue("Should have at least 1 message", messages.isNotEmpty())

            println("🧪 [TEST] ✅ ALL TESTS PASSED!")
            println("🧪 [TEST] ✅ Full end to end flow working perfectly")
        }
}
