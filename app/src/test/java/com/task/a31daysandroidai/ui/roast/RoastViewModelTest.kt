package com.task.a31daysandroidai.ui.roast

import com.task.a31daysandroidai.data.error.OFFLINE_MESSAGE
import com.task.a31daysandroidai.data.models.Style
import com.task.a31daysandroidai.data.repository.roast.FakeRoastRepository
import com.task.a31daysandroidai.domain.usecase.roast.RoastCodeUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class RoastViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeRoastRepository()
    private val vm = RoastViewModel(RoastCodeUseCase(repository))
    private val state get() = vm.uiState.value

    @Test
    fun `starts empty with few-shot examples and nothing to roast`() {
        assertEquals(Style.EXAMPLES, state.style)
        assertFalse(state.canRoast)
        assertNull(state.roast)
    }

    @Test
    fun `code and style changes update the state`() {
        vm.onEvent(RoastEvent.CodeChanged("val x = 1"))
        vm.onEvent(RoastEvent.StyleSelected(Style.PLAIN))

        assertEquals("val x = 1", state.code)
        assertEquals(Style.PLAIN, state.style)
        assertTrue(state.canRoast)
    }

    @Test
    fun `roast streams the reply, then parses it into a card`() = runTest(mainRule.dispatcher) {
        repository.gate = CompletableDeferred()
        vm.onEvent(RoastEvent.CodeChanged("val x = 1\n\n"))
        vm.onEvent(RoastEvent.RoastClicked)
        runCurrent()

        assertTrue(state.isStreaming)
        assertFalse(state.canRoast)
        assertNull(state.roast) // never parsed mid-stream
        assertEquals("val x = 1", state.roastedCode)

        repository.gate!!.complete(Unit)
        advanceUntilIdle()

        assertFalse(state.isStreaming)
        val roast = assertNotNull(state.roast).let { state.roast!! }
        assertEquals(6, roast.score)
        assertEquals(listOf("val x = 1" to Style.EXAMPLES), repository.requests)
    }

    @Test
    fun `roast is ignored while the box is blank`() = runTest(mainRule.dispatcher) {
        vm.onEvent(RoastEvent.CodeChanged("   "))
        vm.onEvent(RoastEvent.RoastClicked)
        advanceUntilIdle()

        assertTrue(repository.requests.isEmpty())
    }

    @Test
    fun `a failure shows a friendly message and Retry sends the same code and style`() = runTest(mainRule.dispatcher) {
        repository.failWith = IOException("offline")
        vm.onEvent(RoastEvent.CodeChanged("fun a() = 1"))
        vm.onEvent(RoastEvent.StyleSelected(Style.PERSONA))
        vm.onEvent(RoastEvent.RoastClicked)
        advanceUntilIdle()

        assertEquals(OFFLINE_MESSAGE, state.error)
        assertFalse(state.isStreaming)

        repository.failWith = null
        vm.onEvent(RoastEvent.CodeChanged("edited since"))
        vm.onEvent(RoastEvent.RetryClicked)
        advanceUntilIdle()

        assertNull(state.error)
        assertEquals(listOf("fun a() = 1" to Style.PERSONA, "fun a() = 1" to Style.PERSONA), repository.requests)
    }

    @Test
    fun `Retry does nothing before the first roast or while one streams`() = runTest(mainRule.dispatcher) {
        vm.onEvent(RoastEvent.RetryClicked)
        advanceUntilIdle()
        assertTrue(repository.requests.isEmpty())

        repository.gate = CompletableDeferred()
        vm.onEvent(RoastEvent.CodeChanged("x"))
        vm.onEvent(RoastEvent.RoastClicked)
        runCurrent()
        vm.onEvent(RoastEvent.RetryClicked)
        runCurrent()
        assertEquals(1, repository.requests.size)
        repository.gate!!.complete(Unit)
        advanceUntilIdle()
    }
}
