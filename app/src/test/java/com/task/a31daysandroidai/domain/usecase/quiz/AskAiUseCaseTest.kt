package com.task.a31daysandroidai.domain.usecase.quiz

import com.task.a31daysandroidai.data.repository.quiz.FakeQuizRepository
import com.task.a31daysandroidai.data.repository.quiz.sampleQuestion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AskAiUseCaseTest {

    private val repository = FakeQuizRepository()

    @Test
    fun `hint that names the answer is asked again, then replaced`() = runTest {
        val question = sampleQuestion(1)
        repository.hints.add("It's right 1, obviously.")
        repository.hints.add("RIGHT 1!")

        assertEquals(AskAiUseCase.FALLBACK, AskAiUseCase(repository)(question))
        assertEquals(2, repository.hintCalls)
    }

    @Test
    fun `hint keeps only its first line`() = runTest {
        repository.hints.add("\nThink of the first option you'd rule out.\nExtra line")

        assertEquals("Think of the first option you'd rule out.", AskAiUseCase(repository)(sampleQuestion(1)))
    }
}
