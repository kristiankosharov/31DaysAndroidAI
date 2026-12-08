package com.task.a31daysandroidai.domain.usecase.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.repository.interview.FakeInterviewRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InterviewUseCasesTest {

    private val repository = FakeInterviewRepository()

    @Test
    fun `start asks for question 1 and remembers it`() = runTest {
        val reply = StartInterviewUseCase(repository)("Compose", "Mid")

        assertEquals("Next question?", reply.text)
        assertEquals(listOf("I'm ready. Ask question 1."), repository.remembered)
    }

    @Test
    fun `answer is labelled by the app and sent with full memory`() = runTest {
        AnswerQuestionUseCase(repository)(number = 2, answer = "  use remember  ")

        assertEquals("Answer 2 of 5: use remember" to Memory.FULL, repository.asked.single())
        assertEquals(listOf("Answer 2 of 5: use remember"), repository.remembered)
    }

    @Test
    fun `failed answer is not remembered`() = runTest {
        repository.failNext = true
        runCatching { AnswerQuestionUseCase(repository)(number = 1, answer = "x") }

        assertTrue(repository.remembered.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `last answer must go through finish`() = runTest {
        AnswerQuestionUseCase(repository)(number = 5, answer = "x")
    }

    @Test
    fun `finish scores both memories and remembers neither`() = runTest {
        val result = FinishInterviewUseCase(repository)("profile it")

        assertEquals(setOf(Memory.FULL, Memory.LAST_3), repository.asked.map { it.second }.toSet())
        assertTrue(repository.asked.all { it.first == "Answer 5 of 5: profile it" })
        assertTrue(repository.remembered.isEmpty())
        assertEquals(7, result.full.scorecard?.score)
        assertEquals(7, result.lastThree.scorecard?.score)
    }
}
