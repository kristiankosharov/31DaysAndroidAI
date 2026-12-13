package com.task.a31daysandroidai.ui.harness

import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.TASKS
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.harness.FakeHarnessRepository
import com.task.a31daysandroidai.data.repository.harness.HarnessRepository
import com.task.a31daysandroidai.domain.usecase.harness.ListEnginesUseCase
import com.task.a31daysandroidai.domain.usecase.harness.RunHarnessUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class HarnessViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeHarnessRepository()
    private val device get() = repository.engines.getValue("gemma.litertlm")
    private val cloud get() = repository.engines.getValue("cloud")

    private fun viewModel(harnessRepository: HarnessRepository = repository) = HarnessViewModel(
        listEngines = ListEnginesUseCase(harnessRepository),
        runHarness = RunHarnessUseCase(harnessRepository, now = { mainRule.dispatcher.scheduler.currentTime }),
        dispatcher = mainRule.dispatcher,
    )

    @Test
    fun `lists every engine, all checked, five runs`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(repository.choices, state.choices)
        assertEquals(setOf("gemma.litertlm", "cloud"), state.checked)
        assertEquals(5, state.runs)
        assertTrue(state.canRun)
    }

    @Test
    fun `a refresh keeps unchecked engines unchecked and checks new ones`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(HarnessEvent.EngineToggled("cloud"))
        repository.choices = repository.choices + EngineChoice("gemma4.litertlm", "Device · gemma4", Where.DEVICE)

        vm.onEvent(HarnessEvent.RefreshClicked)
        advanceUntilIdle()

        assertEquals(setOf("gemma.litertlm", "gemma4.litertlm"), vm.uiState.value.checked)
        vm.onEvent(HarnessEvent.EngineToggled("cloud"))
        assertTrue("cloud" in vm.uiState.value.checked)
    }

    @Test
    fun `nothing checked can't run`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(HarnessEvent.EngineToggled("cloud"))
        vm.onEvent(HarnessEvent.EngineToggled("gemma.litertlm"))

        vm.onEvent(HarnessEvent.RunClicked)
        runCurrent()

        assertFalse(vm.uiState.value.canRun)
        assertFalse(vm.uiState.value.running)
    }

    @Test
    fun `runs per task stays between 3 and 10`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        repeat(10) { vm.onEvent(HarnessEvent.RunsChanged(+1)) }
        assertEquals(MAX_RUNS, vm.uiState.value.runs)
        repeat(10) { vm.onEvent(HarnessEvent.RunsChanged(-1)) }
        assertEquals(MIN_RUNS, vm.uiState.value.runs)
    }

    @Test
    fun `a run shows progress, then a table per task with the best medians`() = runTest(mainRule.dispatcher) {
        cloud.pieceDelayMs = 300 // slower first token, faster speed
        cloud.pieces = listOf("Hi", " there, this is a much longer cloud reply")
        val vm = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        device.gate = gate

        vm.onEvent(HarnessEvent.RunsChanged(-2))
        vm.onEvent(HarnessEvent.RunClicked)
        runCurrent()
        // Inputs are locked while it runs.
        vm.onEvent(HarnessEvent.EngineToggled("cloud"))
        vm.onEvent(HarnessEvent.RunsChanged(+1))
        vm.onEvent(HarnessEvent.RefreshClicked)
        vm.onEvent(HarnessEvent.RunClicked)
        val running = vm.uiState.value
        assertTrue(running.running)
        assertEquals("cloud" in running.checked, true)
        assertEquals(3, running.runs)
        assertEquals("Device · gemma (GPU) · loading", running.progress)

        gate.complete(Unit)
        advanceUntilIdle()

        val done = vm.uiState.value
        assertFalse(done.running)
        assertNull(done.progress)
        assertEquals(listOf("Device · gemma (GPU): 0.5 s", "Cloud · gemini: 0.0 s"), done.coldStarts)
        assertEquals(TASKS.map { it.name }, done.tables.map { it.task })
        val short = done.tables.first()
        assertEquals(listOf("100 / 100 ms", "300 / 300 ms"), short.rows.map { it.firstTokenText })
        assertEquals(listOf("45.0", "34.2"), short.rows.map { it.speedText })
        assertEquals(listOf("200 ms", "600 ms"), short.rows.map { it.totalText })
        assertEquals(listOf("0/3", "0/3"), short.rows.map { it.errorsText })
        assertEquals(setOf(0), short.bestFirstToken)
        assertEquals(setOf(0), short.bestSpeed)
        assertEquals(setOf(0), short.bestTotal)
        assertEquals(1 + 2 * TASKS.size * 3, done.csv.lines().size)
    }

    @Test
    fun `errors show as a count and get no highlight`() = runTest(mainRule.dispatcher) {
        cloud.pieces = emptyList()
        cloud.failWith = IOException("offline")
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(HarnessEvent.RunClicked)
        advanceUntilIdle()

        val cloudRow = vm.uiState.value.tables.first().rows[1]
        assertEquals("5/5", cloudRow.errorsText)
        assertEquals("—", cloudRow.firstTokenText)
        assertEquals("—", cloudRow.speedText)
        assertEquals("—", cloudRow.totalText)
        assertTrue(vm.uiState.value.tables.first().bestFirstToken.isEmpty())
    }

    @Test
    fun `an engine that didn't start says why`() = runTest(mainRule.dispatcher) {
        device.prepareError = IllegalStateException("no memory")
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(HarnessEvent.RunClicked)
        advanceUntilIdle()

        assertEquals("Device · gemma (GPU): didn't start (IllegalStateException)", vm.uiState.value.coldStarts.first())
    }

    @Test
    fun `stop cancels the run, frees the engine and keeps nothing`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(HarnessEvent.StopClicked) // nothing running: ignored
        assertFalse(vm.uiState.value.stopped)
        device.gate = CompletableDeferred()

        vm.onEvent(HarnessEvent.RunClicked)
        runCurrent()
        vm.onEvent(HarnessEvent.StopClicked)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.stopped)
        assertFalse(state.running)
        assertTrue(state.reports.isEmpty())
        assertEquals(1, device.closes)
        assertEquals(0, cloud.prepares)

        vm.onEvent(HarnessEvent.StopClicked) // already stopped: ignored
        assertTrue(vm.uiState.value.stopped)
    }

    @Test
    fun `a harness that blows up shows an error`() = runTest(mainRule.dispatcher) {
        val broken = object : HarnessRepository by repository {
            override fun engine(choice: EngineChoice) = throw IllegalArgumentException("no engine")
        }
        val vm = viewModel(broken)
        advanceUntilIdle()

        vm.onEvent(HarnessEvent.RunClicked)
        advanceUntilIdle()

        assertEquals("The harness failed: no engine", vm.uiState.value.error)
        assertFalse(vm.uiState.value.running)
    }

}
