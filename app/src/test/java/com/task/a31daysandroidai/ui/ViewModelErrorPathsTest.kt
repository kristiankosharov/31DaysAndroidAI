package com.task.a31daysandroidai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.models.NanoException
import com.task.a31daysandroidai.data.repository.download.FakeModelDownloadRepository
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import com.task.a31daysandroidai.data.repository.summary.FakeCloudSummaryRepository
import com.task.a31daysandroidai.data.repository.summary.FakeOnDeviceSummaryRepository
import com.task.a31daysandroidai.domain.usecase.bench.BenchModelUseCase
import com.task.a31daysandroidai.domain.usecase.bench.ListModelFilesUseCase
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.download.LoadDownloadedModelUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.CompactLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.LoadLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.NewLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.ReleaseLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.SendLocalMessageUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ChooseRouteUseCase
import com.task.a31daysandroidai.domain.usecase.summary.PrepareNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ReleaseNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeInCloudUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeOnDeviceUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import com.task.a31daysandroidai.ui.bench.BenchColumn
import com.task.a31daysandroidai.ui.bench.ModelBenchEvent
import com.task.a31daysandroidai.ui.bench.ModelBenchViewModel
import com.task.a31daysandroidai.ui.localchat.LocalChatEvent
import com.task.a31daysandroidai.ui.localchat.LocalChatViewModel
import com.task.a31daysandroidai.ui.localchat.ModelStatus
import com.task.a31daysandroidai.ui.setup.ModelSetupEvent
import com.task.a31daysandroidai.ui.setup.ModelSetupViewModel
import com.task.a31daysandroidai.ui.summary.SummaryEvent
import com.task.a31daysandroidai.ui.summary.SummaryViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/** The failure messages and clean-up of the on-device features, one case per kind of error. */
class ViewModelErrorPathsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val llm = FakeLocalLlmRepository()

    /** What the system does when the screen goes away for good. */
    private fun ViewModel.clear() = ViewModelStore().apply { put("vm", this@clear) }.clear()

    // Day 10

    private fun localChat() = LocalChatViewModel(
        loadModel = LoadLocalModelUseCase(llm),
        newChat = NewLocalChatUseCase(llm),
        sendMessage = SendLocalMessageUseCase(llm) { 0L },
        compactChat = CompactLocalChatUseCase(llm),
        releaseModel = ReleaseLocalModelUseCase(llm),
    )

    private fun localChatFailure(error: Throwable): String = runTestResult {
        llm.loadError = error
        val vm = localChat()
        vm.onEvent(LocalChatEvent.LoadClicked)
        advanceUntilIdle()
        (vm.uiState.value.model as ModelStatus.Failed).message
    }

    @Test
    fun `local chat load failures`() {
        assertEquals(true, localChatFailure(OutOfMemoryError()).startsWith("Not enough free memory"))
        assertEquals(true, localChatFailure(ModelLoadException(RuntimeException("bad file"))).contains(".litertlm"))
        assertEquals("Couldn't load the model. Try again.", localChatFailure(IllegalStateException()))
    }

    @Test
    fun `local chat frees the model when it goes away`() {
        localChat().clear()
        assertEquals(1, llm.closes)
    }

    // Day 11

    private fun benchFailure(error: Throwable): BenchColumn = runTestResult {
        val file = ModelFile(File("/data/files/model.litertlm"), 100)
        llm.files = listOf(file)
        llm.loadErrors = mapOf(file.name to error)
        val vm = ModelBenchViewModel(ListModelFilesUseCase(llm), BenchModelUseCase(llm) { 0L }, mainRule.dispatcher)
        advanceUntilIdle()
        vm.onEvent(ModelBenchEvent.RunClicked)
        advanceUntilIdle()
        vm.uiState.value.columns.single()
    }

    @Test
    fun `bench failures`() {
        assertEquals("Out of memory", (benchFailure(OutOfMemoryError()) as BenchColumn.Failed).reason)
        assertEquals("Didn't load", (benchFailure(ModelLoadException(RuntimeException("bad"))) as BenchColumn.Failed).reason)
        assertEquals("Failed: disk", (benchFailure(IllegalStateException("disk")) as BenchColumn.Failed).reason)
    }

    // Day 12

    private fun setupFailure(error: Throwable): String = runTestResult {
        val downloads = FakeModelDownloadRepository().apply { states(GEMMA3_1B).value = ModelState.Ready }
        llm.loadError = error
        val vm = ModelSetupViewModel(
            ObserveModelStateUseCase(downloads),
            StartModelDownloadUseCase(downloads),
            CancelModelDownloadUseCase(downloads),
            LoadDownloadedModelUseCase(downloads, llm),
        )
        advanceUntilIdle()
        vm.onEvent(ModelSetupEvent.StartChattingClicked(GEMMA3_1B))
        advanceUntilIdle()
        vm.uiState.value.loadError!!.message
    }

    @Test
    fun `setup load failures`() {
        assertEquals(true, setupFailure(OutOfMemoryError()).startsWith("Not enough free memory"))
        assertEquals("The model didn't load on the GPU or the CPU. Try again.", setupFailure(ModelLoadException(RuntimeException())))
        assertEquals("Couldn't load the model. Try again.", setupFailure(IllegalStateException()))
    }

    // Day 9

    private val nano = FakeOnDeviceSummaryRepository()

    private fun summary(): SummaryViewModel {
        val inCloud = SummarizeInCloudUseCase(FakeCloudSummaryRepository())
        return SummaryViewModel(
            prepareNano = PrepareNanoUseCase(nano),
            chooseRoute = ChooseRouteUseCase(),
            summarizeOnDevice = SummarizeOnDeviceUseCase(nano, inCloud),
            summarizeInCloud = inCloud,
            releaseNano = ReleaseNanoUseCase(nano),
            now = { 0L },
        )
    }

    @Test
    fun `Nano paused in the background asks for a retry`() = runTest(mainRule.dispatcher) {
        nano.failWith = NanoException(fallbackReason = null)
        val vm = summary()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.SummariseClicked("word ".repeat(100)))
        advanceUntilIdle()

        assertEquals("Gemini Nano paused while the app was in the background. Tap Retry.", vm.uiState.value.error)
    }

    @Test
    fun `cancel with nothing running does nothing`() = runTest(mainRule.dispatcher) {
        val vm = summary()
        advanceUntilIdle()
        vm.onEvent(SummaryEvent.CancelClicked)
        assertEquals(null, vm.uiState.value.answer)
    }

    @Test
    fun `summary releases Nano when it goes away`() {
        summary().clear()
        assertEquals(1, nano.closes)
    }

    private fun <T> runTestResult(block: suspend kotlinx.coroutines.test.TestScope.() -> T): T {
        var result: Result<T>? = null
        runTest(mainRule.dispatcher) { result = runCatching { block() } }
        return result!!.getOrThrow()
    }
}
