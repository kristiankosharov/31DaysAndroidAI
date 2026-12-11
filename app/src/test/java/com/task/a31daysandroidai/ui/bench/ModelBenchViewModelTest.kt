package com.task.a31daysandroidai.ui.bench

import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.PROBES
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import com.task.a31daysandroidai.domain.usecase.bench.BenchModelUseCase
import com.task.a31daysandroidai.domain.usecase.bench.ListModelFilesUseCase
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
import java.io.File

class ModelBenchViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val small = ModelFile(File("/data/files/gemma3-1b-it-int4.litertlm"), 584)
    private val large = ModelFile(File("/data/files/gemma-4-E2B-it.litertlm"), 2588)
    private val repository = FakeLocalLlmRepository().apply {
        files = listOf(small, large)
        answers = PROBES.associate { it.question to it.mustContain.joinToString(" ") }
    }

    private fun viewModel() = ModelBenchViewModel(
        listModelFiles = ListModelFilesUseCase(repository),
        benchModel = BenchModelUseCase(repository) { 0L },
        dispatcher = mainRule.dispatcher,
    )

    @Test
    fun `lists the files, all checked`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(listOf(small, large), state.files)
        assertEquals(setOf(small.name, large.name), state.checked)
        assertTrue(state.adbCommands.isEmpty())
        assertTrue(state.canRun)
    }

    @Test
    fun `fewer than two files shows the adb push command`() = runTest(mainRule.dispatcher) {
        repository.files = listOf(small)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals("adb push model-a.litertlm /data/files/", vm.uiState.value.adbCommands.first())
    }

    @Test
    fun `runs the checked models one after another and compares them`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        vm.onEvent(ModelBenchEvent.RunClicked)
        runCurrent()
        assertTrue(vm.uiState.value.running)
        assertFalse(vm.uiState.value.canRun)
        assertEquals("Benching gemma3-1b-it-int4.litertlm… probe 1 of 8", vm.uiState.value.progress)

        repository.gate = null
        gate.complete(Unit)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.running)
        assertNull(state.progress)
        assertEquals(listOf(small.file, large.file), repository.loadedFiles)
        assertEquals(2, repository.closes) // each model freed before the next loads
        assertEquals(listOf(small.name, large.name), state.columns.map { it.name })
        assertEquals("Smaller model passes 8 of 8 probes at 23% of the size.", state.verdict)

        val file = state.table.first { it.label == "File" }
        assertEquals(listOf("584 MB", "2588 MB"), file.cells)
        assertEquals(setOf(0), file.best)
        assertEquals(setOf(0, 1), state.table.first { it.label == "Probes passed" }.best)
        assertTrue(state.copyText.lines().first().contains("gemma-4-E2B-it.litertlm"))
        assertTrue(state.copyText.endsWith(state.verdict!!))
    }

    @Test
    fun `out of memory shows in its column and the bench continues`() = runTest(mainRule.dispatcher) {
        repository.loadErrors = mapOf(large.name to ModelLoadException(OutOfMemoryError()))
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelBenchEvent.FileToggled(small.name))
        vm.onEvent(ModelBenchEvent.FileToggled(small.name))
        vm.onEvent(ModelBenchEvent.RunClicked)
        advanceUntilIdle()

        val columns = vm.uiState.value.columns
        assertTrue(columns[0] is BenchColumn.Done)
        assertEquals(BenchColumn.Failed(large.name, 2588, ModelBenchViewModel.OUT_OF_MEMORY), columns[1])
        assertEquals(ModelBenchViewModel.OUT_OF_MEMORY, vm.uiState.value.table.first { it.label == "Backend" }.cells[1])
        assertNull(vm.uiState.value.verdict) // only one model finished
    }

    @Test
    fun `only checked models run`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelBenchEvent.FileToggled(large.name))
        vm.onEvent(ModelBenchEvent.RunClicked)
        advanceUntilIdle()

        assertEquals(listOf(small.file), repository.loadedFiles)
    }
}
