package com.task.a31daysandroidai.ui.quiz

import com.task.a31daysandroidai.data.quiz.NO_PRIZE
import com.task.a31daysandroidai.data.quiz.prizes
import com.task.a31daysandroidai.data.repository.quiz.FakeQuizRepository
import com.task.a31daysandroidai.data.repository.quiz.InMemoryReportRepository
import com.task.a31daysandroidai.domain.usecase.quiz.AskAiUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.NewGameUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.ReportQuestionUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeQuizRepository()
    private val reports = InMemoryReportRepository()
    private val viewModel = QuizViewModel(
        newGame = NewGameUseCase(repository),
        askAiForHint = AskAiUseCase(repository),
        reportQuestion = ReportQuestionUseCase(reports),
    )

    private val state get() = viewModel.uiState.value

    private fun test(block: suspend TestScope.() -> Unit) = runTest(mainRule.dispatcher) { block() }

    private fun TestScope.answerRight() {
        viewModel.answer(state.current!!.answer)
        advanceUntilIdle()
    }

    @Test
    fun `failed checks show the message and Retry starts again`() = test {
        repository.batches.add(emptyList())
        repository.batches.add(emptyList())
        viewModel.start("Cricket")
        advanceUntilIdle()
        assertEquals(CHECKS_FAILED, state.error)
        assertEquals(QuizStep.Topic, state.step)

        viewModel.onEvent(QuizEvent.RetryClicked)
        advanceUntilIdle()
        assertEquals(QuizStep.Question, state.step)
        assertNull(state.error)
    }

    @Test
    fun `ten right answers win a million`() = test {
        viewModel.start("Cricket")
        advanceUntilIdle()
        repeat(9) { answerRight() }
        assertEquals(9, state.index)
        assertEquals("€1,000,000", state.prize)

        answerRight()
        assertEquals(QuizStep.Result, state.step)
        assertEquals("€1,000,000", state.wonPrize)
        assertNull(state.missed)
    }

    @Test
    fun `wrong answer ends the game with the last prize won`() = test {
        viewModel.start("Space")
        advanceUntilIdle()
        repeat(3) { answerRight() }
        val missed = state.current!!

        viewModel.answer((missed.answer + 1) % 4)
        assertEquals(QuizStep.Question, state.step) // still showing green and red
        advanceUntilIdle()

        assertEquals(QuizStep.Result, state.step)
        assertEquals(prizes[2], state.wonPrize)
        assertEquals(missed, state.missed)
    }

    @Test
    fun `missing the first question wins nothing`() = test {
        viewModel.start("Food")
        advanceUntilIdle()
        viewModel.answer((state.current!!.answer + 1) % 4)
        advanceUntilIdle()
        assertEquals(NO_PRIZE, state.wonPrize)
    }

    @Test
    fun `lifelines work once per game`() = test {
        viewModel.start("Geography")
        advanceUntilIdle()

        viewModel.fiftyFifty()
        val hidden = state.hidden
        assertEquals(2, hidden.size)
        assertFalse(state.current!!.answer in hidden)

        viewModel.askAi()
        advanceUntilIdle()
        assertEquals("Think it through.", state.hint)

        answerRight()
        assertTrue(state.hidden.isEmpty())
        assertNull(state.hint)
        viewModel.fiftyFifty()
        viewModel.askAi()
        assertTrue(state.hidden.isEmpty())
        assertEquals(1, repository.hintCalls)
    }

    @Test
    fun `report saves the question and topic and says thanks`() = test {
        viewModel.start("Bollywood")
        advanceUntilIdle()
        viewModel.report()
        viewModel.report()

        assertEquals(1, reports.reports.size)
        assertEquals("Bollywood", reports.reports.single().topic)
        assertEquals(REPORT_THANKS, state.message)
    }
}
