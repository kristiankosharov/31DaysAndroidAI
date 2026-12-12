package com.task.a31daysandroidai.ui.quiz

import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.prizes
import com.task.a31daysandroidai.data.repository.quiz.FakeQuizRepository
import com.task.a31daysandroidai.data.repository.quiz.InMemoryReportRepository
import com.task.a31daysandroidai.data.repository.quiz.QuizRepository
import com.task.a31daysandroidai.domain.usecase.quiz.AskAiUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.NewGameUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.ReportQuestionUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The quiz driven only through onEvent, as the screen does. */
class QuizViewModelEventsTest {

    @get:Rule
    val mainRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeQuizRepository()
    private val reports = InMemoryReportRepository()

    private fun viewModel(repo: QuizRepository = repository) = QuizViewModel(
        newGame = NewGameUseCase(repo),
        askAiForHint = AskAiUseCase(repo),
        reportQuestion = ReportQuestionUseCase(reports),
    )

    @Test
    fun `typed topic wins over the chip, and clearing it brings the chip back`() {
        val vm = viewModel()
        vm.onEvent(QuizEvent.TopicSelected("Space"))
        assertEquals("Space", vm.uiState.value.chosenTopic)

        vm.onEvent(QuizEvent.CustomTopicChanged("Rivers"))
        assertNull(vm.uiState.value.selectedTopic)
        assertEquals("Rivers", vm.uiState.value.chosenTopic)
        assertTrue(vm.uiState.value.canStart)

        vm.onEvent(QuizEvent.TopicSelected("Space"))
        vm.onEvent(QuizEvent.CustomTopicChanged(" "))
        assertEquals("Space", vm.uiState.value.selectedTopic)
    }

    @Test
    fun `start with no topic does nothing`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(QuizEvent.CustomTopicChanged("x")) // clears the default chip
        vm.onEvent(QuizEvent.CustomTopicChanged(""))
        vm.onEvent(QuizEvent.StartClicked)
        advanceUntilIdle()
        assertEquals(0, repository.generateCalls)
        assertFalse(vm.uiState.value.canStart)
    }

    @Test
    fun `a failed request shows the error and Retry uses the same topic`() = runTest(mainRule.dispatcher) {
        repository.failGenerate = true
        val vm = viewModel()
        vm.onEvent(QuizEvent.TopicSelected("Space"))
        vm.onEvent(QuizEvent.StartClicked)
        advanceUntilIdle()
        assertEquals("Something went wrong. Tap Retry.", vm.uiState.value.error)

        repository.failGenerate = false
        vm.onEvent(QuizEvent.TopicSelected("Other"))
        vm.onEvent(QuizEvent.RetryClicked)
        advanceUntilIdle()
        assertEquals(QuizStep.Question, vm.uiState.value.step)
        assertEquals("Space", vm.uiState.value.topic)
    }

    @Test
    fun `options, lifelines, report and play again through events`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(QuizEvent.TopicSelected("Space"))
        vm.onEvent(QuizEvent.StartClicked)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.questionNumber)

        vm.onEvent(QuizEvent.FiftyFiftyClicked)
        assertEquals(2, vm.uiState.value.hidden.size)
        vm.onEvent(QuizEvent.AskAiClicked)
        advanceUntilIdle()
        assertEquals("Think it through.", vm.uiState.value.hint)
        vm.onEvent(QuizEvent.ReportClicked)
        vm.onEvent(QuizEvent.ReportClicked) // once only
        assertEquals(1, reports.reports.size)

        vm.onEvent(QuizEvent.OptionClicked(vm.uiState.value.current!!.answer)) // options are shuffled
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.questionNumber)

        vm.onEvent(QuizEvent.PlayAgainClicked)
        assertEquals(QuizStep.Topic, vm.uiState.value.step)
        assertEquals("Space", vm.uiState.value.selectedTopic)
    }

    @Test
    fun `invalid option taps are ignored`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.onEvent(QuizEvent.OptionClicked(0)) // no game yet
        vm.onEvent(QuizEvent.TopicSelected("Space"))
        vm.onEvent(QuizEvent.StartClicked)
        advanceUntilIdle()

        vm.onEvent(QuizEvent.OptionClicked(9))
        assertNull(vm.uiState.value.selected)
        vm.onEvent(QuizEvent.FiftyFiftyClicked)
        val hidden = vm.uiState.value.hidden.first()
        vm.onEvent(QuizEvent.OptionClicked(hidden))
        assertNull(vm.uiState.value.selected)
    }

    @Test
    fun `a failed hint gives the lifeline back`() = runTest(mainRule.dispatcher) {
        val failingHints = object : QuizRepository by repository {
            override suspend fun hint(question: Question): String = error("offline")
        }
        val vm = viewModel(failingHints)
        vm.onEvent(QuizEvent.TopicSelected("Space"))
        vm.onEvent(QuizEvent.StartClicked)
        advanceUntilIdle()

        vm.onEvent(QuizEvent.AskAiClicked)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.askAiUsed)
        assertEquals("Something went wrong. Tap Retry.", vm.uiState.value.hintError)
    }

    @Test
    fun `the prize never goes past the ladder`() {
        val state = QuizUiState(index = 99)
        assertEquals(prizes.last(), state.prize)
    }
}
