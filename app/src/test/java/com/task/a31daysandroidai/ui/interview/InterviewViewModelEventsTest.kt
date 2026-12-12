package com.task.a31daysandroidai.ui.interview

import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import com.task.a31daysandroidai.data.repository.interview.FakeInterviewRepository
import com.task.a31daysandroidai.domain.usecase.interview.AnswerQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.interview.FinishInterviewUseCase
import com.task.a31daysandroidai.domain.usecase.interview.InterviewUseCases
import com.task.a31daysandroidai.domain.usecase.interview.StartInterviewUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The interview driven only through onEvent, as the screens do. */
class InterviewViewModelEventsTest {

    @get:Rule
    val mainRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val repository = FakeInterviewRepository()
    private val vm = InterviewViewModel(
        InterviewUseCases(
            start = StartInterviewUseCase(repository),
            answer = AnswerQuestionUseCase(repository),
            finish = FinishInterviewUseCase(repository),
        ),
    )
    private val state get() = vm.uiState.value

    private fun startAndAnswer(count: Int) {
        vm.onEvent(InterviewEvent.TopicSelected("Kotlin"))
        vm.onEvent(InterviewEvent.LevelSelected("Senior"))
        vm.onEvent(InterviewEvent.StartClicked)
        repeat(count) {
            vm.onEvent(InterviewEvent.DraftChanged("Answer ${it + 1}"))
            vm.onEvent(InterviewEvent.SendClicked)
        }
    }

    @Test
    fun `setup choices start the chat with the opening question`() {
        startAndAnswer(0)

        assertEquals(InterviewStep.Chat, state.step)
        assertEquals("Kotlin", state.topic)
        assertEquals("Senior", state.level)
        assertEquals(1, state.messages.size)
        assertEquals(1, state.questionNumber)
        assertFalse(state.canSend) // empty box
    }

    @Test
    fun `five answers reach the scorecard`() {
        startAndAnswer(TOTAL_QUESTIONS)

        assertEquals(InterviewStep.Scorecard, state.step)
        assertEquals(TOTAL_QUESTIONS, state.questionNumber)
        assertEquals(7, state.full?.scorecard?.score)
        assertFalse(state.canSend)

        vm.onEvent(InterviewEvent.SendClicked) // nothing more to answer
        assertEquals(TOTAL_QUESTIONS, state.answered)
    }

    @Test
    fun `a failed opening can be retried`() {
        repository.failNext = true
        startAndAnswer(0)
        assertEquals("Something went wrong. Tap Retry.", state.error)
        assertTrue(state.messages.isEmpty())

        vm.onEvent(InterviewEvent.RetryClicked)
        assertNull(state.error)
        assertEquals(1, state.messages.size)
    }

    @Test
    fun `retry sends the answer again, or the edited one`() {
        startAndAnswer(0)
        repository.failNext = true
        vm.onEvent(InterviewEvent.DraftChanged("Answer 1"))
        vm.onEvent(InterviewEvent.SendClicked)
        assertEquals("Answer 1", state.draft)

        vm.onEvent(InterviewEvent.DraftChanged(""))
        vm.onEvent(InterviewEvent.RetryClicked)
        assertEquals(1, state.answered)
        assertEquals("Answer 1", repository.asked.last().first.substringBefore("\n").take(8))
    }

    @Test
    fun `retry with nothing failed does nothing`() {
        startAndAnswer(0)
        val before = repository.asked.size
        vm.onEvent(InterviewEvent.RetryClicked)
        assertEquals(before, repository.asked.size)
    }

    @Test
    fun `new interview goes back to setup and keeps the choices`() {
        startAndAnswer(2)
        vm.onEvent(InterviewEvent.NewInterviewClicked)

        assertEquals(InterviewStep.Setup, state.step)
        assertEquals("Kotlin", state.topic)
        assertTrue(state.messages.isEmpty())
    }
}
