package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SendLocalMessageUseCaseTest {

    private val repository = FakeLocalLlmRepository()

    @Test
    fun `measures first token and decode speed`() = runTest {
        // sent at 0, first piece at 640, done at 1,640: 40 chars ≈ 10 tokens in 1 s.
        val times = ArrayDeque(listOf(0L, 640L, 1_640L))
        repository.pieces = listOf("a".repeat(20), "b".repeat(20))
        val pieces = mutableListOf<String>()

        val stats = SendLocalMessageUseCase(repository) { times.removeFirst() }("Hi") { pieces += it }

        assertEquals(listOf("a".repeat(20), "b".repeat(20)), pieces)
        assertEquals(640L, stats.firstTokenMs)
        assertEquals(10.0, stats.tokensPerSecond, 0.001)
        assertEquals(listOf("Hi"), repository.sent)
    }

    @Test
    fun `an empty reply has no decode speed`() = runTest {
        val times = ArrayDeque(listOf(0L, 500L))
        repository.pieces = emptyList()

        val stats = SendLocalMessageUseCase(repository) { times.removeFirst() }("Hi") {}

        assertEquals(500L, stats.firstTokenMs)
        assertEquals(0.0, stats.tokensPerSecond, 0.0)
    }
}
