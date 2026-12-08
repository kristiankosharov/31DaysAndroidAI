package com.task.a31daysandroidai.domain.usecase.quiz

import com.task.a31daysandroidai.data.repository.quiz.FakeQuizRepository
import com.task.a31daysandroidai.data.repository.quiz.sampleQuestion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewGameUseCaseTest {

    private val repository = FakeQuizRepository()

    @Test
    fun `invalid questions are dropped and options are shuffled without losing the answer`() = runTest {
        val bad = sampleQuestion(99).copy(options = listOf("Same", "same", "Other", "More"))
        repository.batches.add(List(10) { sampleQuestion(it + 1) } + bad)

        val game = NewGameUseCase(repository)("Cricket")!!

        assertEquals(10, game.size)
        game.forEachIndexed { i, q -> assertEquals("Right ${i + 1}", q.correctOption) }
    }

    @Test
    fun `asks again once when too few are valid, then gives up`() = runTest {
        val tooFew = List(9) { sampleQuestion(it + 1) }
        repository.batches.add(tooFew)
        repository.batches.add(tooFew)

        assertNull(NewGameUseCase(repository)("Space"))
        assertEquals(2, repository.generateCalls)
    }

    @Test
    fun `second batch is used when the first fails the checks`() = runTest {
        repository.batches.add(emptyList())

        assertEquals(10, NewGameUseCase(repository)("Food")!!.size)
        assertEquals(2, repository.generateCalls)
    }
}
