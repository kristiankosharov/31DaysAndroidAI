package com.task.a31daysandroidai.ui.interview

import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.repository.interview.FakeInterviewRepository
import com.task.a31daysandroidai.domain.usecase.interview.AnswerQuestionUseCase
import com.task.a31daysandroidai.domain.usecase.interview.FinishInterviewUseCase
import com.task.a31daysandroidai.domain.usecase.interview.InterviewUseCases
import com.task.a31daysandroidai.domain.usecase.interview.StartInterviewUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InterviewViewModelTest {

    private val repository = FakeInterviewRepository()
    private lateinit var viewModel: InterviewViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = InterviewViewModel(
            InterviewUseCases(
                start = StartInterviewUseCase(repository),
                answer = AnswerQuestionUseCase(repository),
                finish = FinishInterviewUseCase(repository),
            ),
        )
        viewModel.start("Compose", "Mid")
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `failed answer is not remembered and goes back into the box`() {
        repository.failNext = true
        viewModel.submit("my answer")

        val state = viewModel.uiState.value
        assertEquals("Something went wrong. Tap Retry.", state.error)
        assertEquals("my answer", state.draft)
        assertEquals(0, state.answered)
        assertEquals(listOf("I'm ready. Ask question 1."), repository.remembered)

        viewModel.onEvent(InterviewEvent.RetryClicked)
        assertNull(viewModel.uiState.value.error)
        assertEquals(1, viewModel.uiState.value.answered)
        assertEquals("Answer 1 of 5: my answer", repository.remembered.last())
    }

    @Test
    fun `answer 5 asks with both memories and remembers neither`() {
        repeat(5) { viewModel.submit("answer ${it + 1}") }

        val finalAsks = repository.asked.filter { it.first.startsWith("Answer 5 of 5") }.map { it.second }
        assertEquals(setOf(Memory.FULL, Memory.LAST_3), finalAsks.toSet())
        assertEquals(5, repository.remembered.size) // opening + answers 1-4

        val state = viewModel.uiState.value
        assertEquals(InterviewStep.Scorecard, state.step)
        assertEquals(7, state.full?.scorecard?.score)
        assertEquals(7, state.requestInputTokens.size) // opening + 4 answers + 2 final requests
    }
}
