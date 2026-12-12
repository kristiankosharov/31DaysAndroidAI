package com.task.a31daysandroidai.ui.setup

import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.GEMMA4_E2B
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.repository.download.FakeModelDownloadRepository
import com.task.a31daysandroidai.data.repository.download.FakeModelDownloadRepository.Start
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.download.LoadDownloadedModelUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class ModelSetupViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val downloads = FakeModelDownloadRepository()
    private val llm = FakeLocalLlmRepository()

    private fun viewModel() = ModelSetupViewModel(
        observeModelState = ObserveModelStateUseCase(downloads),
        startDownload = StartModelDownloadUseCase(downloads),
        cancelDownload = CancelModelDownloadUseCase(downloads),
        loadModel = LoadDownloadedModelUseCase(downloads, llm),
    )

    @Test
    fun `follows each model's download state`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(ModelState.NotDownloaded, vm.uiState.value.stateOf(GEMMA3_1B))
        assertEquals(ModelState.NotDownloaded, vm.uiState.value.stateOf(GEMMA4_E2B))

        downloads.states(GEMMA4_E2B).value = ModelState.Downloading(312, 2588)
        advanceUntilIdle()
        assertEquals(ModelState.NotDownloaded, vm.uiState.value.stateOf(GEMMA3_1B))
        assertEquals(ModelState.Downloading(312, 2588), vm.uiState.value.stateOf(GEMMA4_E2B))
    }

    @Test
    fun `download starts that model, Wi-Fi only by default, without replacing`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.DownloadClicked(GEMMA4_E2B))
        assertEquals(listOf(Start(GEMMA4_E2B, wifiOnly = true, replace = false)), downloads.starts)
    }

    @Test
    fun `changing the switch with nothing downloading only changes the setting`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.WifiOnlyChanged(false))
        assertFalse(vm.uiState.value.wifiOnly)
        assertTrue(downloads.starts.isEmpty())

        vm.onEvent(ModelSetupEvent.DownloadClicked(GEMMA3_1B))
        assertEquals(listOf(Start(GEMMA3_1B, wifiOnly = false, replace = false)), downloads.starts)
    }

    @Test
    fun `changing the switch re-enqueues every waiting or running download with replace`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Waiting
        downloads.states(GEMMA4_E2B).value = ModelState.Downloading(100, 2588)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.WifiOnlyChanged(false))
        assertEquals(
            listOf(Start(GEMMA3_1B, false, true), Start(GEMMA4_E2B, false, true)),
            downloads.starts,
        )
    }

    @Test
    fun `changing the switch skips finished downloads`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        downloads.states(GEMMA4_E2B).value = ModelState.Downloading(100, 2588)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.WifiOnlyChanged(false))
        assertEquals(listOf(Start(GEMMA4_E2B, false, true)), downloads.starts)
    }

    @Test
    fun `cancel cancels only that model`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA4_E2B).value = ModelState.Downloading(100, 2588)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.CancelClicked(GEMMA4_E2B))
        assertEquals(listOf(GEMMA4_E2B), downloads.cancels)
    }

    @Test
    fun `start chatting loads that model's file and opens the chat once`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA4_E2B).value = ModelState.Ready
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.StartChattingClicked(GEMMA4_E2B))
        assertEquals(GEMMA4_E2B, vm.uiState.value.loading)
        advanceUntilIdle()

        assertEquals(listOf<File?>(File("/data/no_backup/gemma-4-E2B-it.litertlm")), llm.loadedFiles)
        assertTrue(vm.uiState.value.openChat)
        assertNull(vm.uiState.value.loading)

        vm.onEvent(ModelSetupEvent.ChatOpened)
        assertFalse(vm.uiState.value.openChat)
    }

    @Test
    fun `start chatting does nothing for a model that isn't ready`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA3_1B).value = ModelState.Ready
        downloads.states(GEMMA4_E2B).value = ModelState.Checking
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.StartChattingClicked(GEMMA4_E2B))
        advanceUntilIdle()
        assertEquals(0, llm.loads)
        assertFalse(vm.uiState.value.openChat)
    }

    @Test
    fun `out of memory shows an error on that model and stays on the screen`() = runTest(mainRule.dispatcher) {
        downloads.states(GEMMA4_E2B).value = ModelState.Ready
        llm.loadError = ModelLoadException(OutOfMemoryError())
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(ModelSetupEvent.StartChattingClicked(GEMMA4_E2B))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(GEMMA4_E2B, state.loadError!!.model)
        assertTrue(state.loadError!!.message.startsWith("Not enough free memory"))
        assertFalse(state.openChat)
        assertNull(state.loading)

        llm.loadError = null
        vm.onEvent(ModelSetupEvent.StartChattingClicked(GEMMA4_E2B))
        advanceUntilIdle()
        assertNull(vm.uiState.value.loadError)
        assertTrue(vm.uiState.value.openChat)
    }
}
