package com.task.a31daysandroidai.ui.chat

import com.task.a31daysandroidai.data.error.OFFLINE_MESSAGE
import com.task.a31daysandroidai.data.repository.chat.ChatRepository
import com.task.a31daysandroidai.domain.usecase.chat.SendPromptUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** The test pushes chunks into [chunks] and closes it to end (or fail) the stream. */
    private class FakeChatRepository : ChatRepository {
        var chunks = Channel<String>(Channel.UNLIMITED)
        var tokenCount: () -> Int = { 7 }
        val prompts = mutableListOf<String>()

        override suspend fun countTokens(prompt: String): Int = tokenCount()
        override fun stream(prompt: String): Flow<String> {
            prompts += prompt
            return chunks.receiveAsFlow()
        }
    }

    private val repository = FakeChatRepository()
    private val viewModel = ChatViewModel(SendPromptUseCase(repository))
    private val state get() = viewModel.uiState.value
    private val reply get() = state.messages.last() as ChatMessage.Model

    @Test
    fun send_addsUserMessageAndStreamingReply() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("  What is a token?  "))

        val user = state.messages.first() as ChatMessage.User
        assertEquals("What is a token?", user.text)
        assertTrue(reply.isStreaming)
        assertTrue(state.isStreaming)
        assertEquals("", reply.text)
    }

    @Test
    fun chunks_areAppended_andTimingIsRecorded() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        advanceUntilIdle()
        assertNull("no TTFT before the first chunk", reply.timeToFirstToken)

        repository.chunks.send("Hel")
        advanceUntilIdle()
        assertEquals("Hel", reply.text)
        val ttft = reply.timeToFirstToken
        assertNotNull(ttft)
        assertNull("no total while streaming", reply.totalTime)

        repository.chunks.send("lo")
        repository.chunks.close()
        advanceUntilIdle()

        assertEquals("Hello", reply.text)
        assertEquals("TTFT is fixed at the first chunk", ttft, reply.timeToFirstToken)
        assertNotNull(reply.totalTime)
        assertFalse(reply.isStreaming)
        assertFalse(state.isStreaming)
    }

    @Test
    fun promptTokens_areShownOnTheUserMessage() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        advanceUntilIdle()
        assertEquals(7, (state.messages.first() as ChatMessage.User).promptTokens)
    }

    @Test
    fun tokenCountFailure_doesNotBreakTheReply() = runTest {
        repository.tokenCount = { throw IOException("count failed") }
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        repository.chunks.send("Hello")
        repository.chunks.close()
        advanceUntilIdle()

        assertNull((state.messages.first() as ChatMessage.User).promptTokens)
        assertEquals("Hello", reply.text)
        assertNull(state.error)
    }

    @Test
    fun stopClicked_keepsPartialText_andIgnoresLaterChunks() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        repository.chunks.send("Partial")
        advanceUntilIdle()

        viewModel.onEvent(ChatEvent.StopClicked)
        assertFalse("Send comes back immediately", state.isStreaming)

        repository.chunks.send(" more")
        advanceUntilIdle()

        assertEquals("Partial", reply.text)
        assertTrue(reply.cancelled)
        assertNotNull(reply.totalTime)
    }

    @Test
    fun streamError_showsFriendlyMessage_andKeepsPartialText() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        repository.chunks.send("Partial")
        repository.chunks.close(IOException("Model is overloaded"))
        advanceUntilIdle()

        assertEquals("Partial", reply.text)
        assertTrue(reply.failed)
        assertEquals(OFFLINE_MESSAGE, state.error)
        assertFalse(reply.isStreaming)
    }

    @Test
    fun retry_sendsTheSamePromptAgain_andReplacesTheFailedReply() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("Hi"))
        repository.chunks.close(IOException("offline"))
        advanceUntilIdle()

        repository.chunks = Channel(Channel.UNLIMITED)
        viewModel.onEvent(ChatEvent.RetryClicked)
        repository.chunks.send("Hello")
        repository.chunks.close()
        advanceUntilIdle()

        assertNull(state.error)
        assertEquals(listOf("Hi", "Hi"), repository.prompts)
        assertEquals(2, state.messages.size)
        assertEquals("Hello", reply.text)
    }

    @Test
    fun blankPrompt_isIgnored() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("   "))
        advanceUntilIdle()
        assertTrue(state.messages.isEmpty())
    }

    @Test
    fun sendWhileStreaming_isIgnored() = runTest {
        viewModel.onEvent(ChatEvent.SendClicked("First"))
        viewModel.onEvent(ChatEvent.SendClicked("Second"))
        advanceUntilIdle()

        assertEquals(2, state.messages.size)
        assertEquals(listOf("First"), repository.prompts)
    }

    @Test
    fun stopClicked_whenIdle_doesNothing() {
        viewModel.onEvent(ChatEvent.StopClicked)
        assertTrue(state.messages.isEmpty())
    }
}
