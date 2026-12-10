package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.SUMMARY_PREFIX
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactLocalChatUseCaseTest {

    private val repository = FakeLocalLlmRepository(summary = "  Short summary.  ")
    private val compact = CompactLocalChatUseCase(repository)

    private val turns = listOf(
        ChatTurn(true, "First question"),
        ChatTurn(false, "First answer"),
        ChatTurn(true, "Second question"),
        ChatTurn(false, "Second answer"),
    )

    @Test
    fun `summarises older turns and keeps the last exchange`() = runTest {
        val result = compact(turns, maxTokens = 4_096)

        assertEquals("Short summary.", result.summary)
        assertEquals(2, result.keptTurns)
        assertEquals("User: First question\nAssistant: First answer", repository.transcripts.single())
        assertEquals(
            listOf(
                ChatTurn(true, SUMMARY_PREFIX + "Short summary."),
                ChatTurn(false, "Got it. Let's continue."),
                ChatTurn(true, "Second question"),
                ChatTurn(false, "Second answer"),
            ),
            repository.newChats.single(),
        )
    }

    @Test
    fun `a huge last exchange is summarised too`() = runTest {
        val big = turns.dropLast(1) + ChatTurn(false, "x".repeat(6_000)) // ≈ 1,500 tokens > 4,096 / 4

        val result = compact(big, maxTokens = 4_096)

        assertEquals(0, result.keptTurns)
        assertTrue(repository.transcripts.single().contains("Second question"))
        assertEquals(2, repository.newChats.single().size)
    }

    @Test
    fun `the transcript is capped at about half the window, newest kept`() = runTest {
        val long = listOf(ChatTurn(true, "old ".repeat(2_000) + "recent"), ChatTurn(false, "ok"))

        compact(long, maxTokens = 1_000)

        val transcript = repository.transcripts.single()
        assertEquals(2_000, transcript.length)
        assertTrue(transcript.endsWith("recent\nAssistant: ok"))
        assertFalse(transcript.startsWith("User:"))
    }

    @Test
    fun `a failed summary leaves an empty chat`() = runTest {
        repository.summarizeError = IllegalStateException("boom")

        val result = runCatching { compact(turns, maxTokens = 4_096) }

        assertTrue(result.isFailure)
        assertEquals(listOf(emptyList<ChatTurn>()), repository.newChats)
    }
}
