package com.task.a31daysandroidai.ui.summary

import com.task.a31daysandroidai.data.models.NanoException
import com.task.a31daysandroidai.data.models.NanoState
import com.task.a31daysandroidai.data.repository.summary.FakeCloudSummaryRepository
import com.task.a31daysandroidai.data.repository.summary.FakeOnDeviceSummaryRepository
import com.task.a31daysandroidai.domain.usecase.summary.ChooseRouteUseCase
import com.task.a31daysandroidai.domain.usecase.summary.PrepareNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ReleaseNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeInCloudUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeOnDeviceUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SummaryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val nano = FakeOnDeviceSummaryRepository()
    private val cloud = FakeCloudSummaryRepository()
    private var clock = 1_000L
    private val article = "word ".repeat(100) // 500 chars, 125 tokens

    private fun viewModel(): SummaryViewModel {
        val inCloud = SummarizeInCloudUseCase(cloud)
        return SummaryViewModel(
            prepareNano = PrepareNanoUseCase(nano),
            chooseRoute = ChooseRouteUseCase(),
            summarizeOnDevice = SummarizeOnDeviceUseCase(nano, inCloud),
            summarizeInCloud = inCloud,
            releaseNano = ReleaseNanoUseCase(nano),
            now = { clock.also { clock += 100 } },
        )
    }

    @Test
    fun `prepares Nano once and ends Ready`() = runTest(mainRule.dispatcher) {
        nano.progress = listOf(0.5f, 1f)
        val vm = viewModel()
        assertEquals(NanoState.Checking, vm.uiState.value.nano)
        advanceUntilIdle()
        assertEquals(NanoState.Ready, vm.uiState.value.nano)
    }

    @Test
    fun `on device answer streams with label and timing`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.SummariseClicked(article))
        advanceUntilIdle()

        val answer = vm.uiState.value.answer!!
        assertTrue(answer.source!!.onDevice)
        assertEquals(listOf("On-device"), answer.bullets)
        assertEquals(100L, answer.firstWordsMs)
        assertEquals(200L, answer.doneMs)
        assertFalse(vm.uiState.value.isRunning)
        assertTrue(cloud.texts.isEmpty())
    }

    @Test
    fun `no Nano uses the cloud with the reason`() = runTest(mainRule.dispatcher) {
        nano.ready = false
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.SummariseClicked(article))
        advanceUntilIdle()

        val answer = vm.uiState.value.answer!!
        assertEquals("Cloud · Gemini Nano isn't available on this phone", answer.source!!.label)
        assertEquals(listOf("Cloud"), answer.bullets)
        assertTrue(nano.texts.isEmpty())
    }

    @Test
    fun `blocked route calls nothing`() = runTest(mainRule.dispatcher) {
        nano.ready = false
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.CloudToggled(false))
        vm.onEvent(SummaryEvent.SummariseClicked(article))
        advanceUntilIdle()

        assertEquals("Gemini Nano isn't available on this phone, and the cloud is off.", vm.uiState.value.blocked)
        assertNull(vm.uiState.value.answer)
        assertTrue(nano.texts.isEmpty() && cloud.texts.isEmpty())
    }

    @Test
    fun `fallback clears Nano's half answer`() = runTest(mainRule.dispatcher) {
        nano.failWith = NanoException("Gemini Nano was busy")
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.SummariseClicked(article))
        advanceUntilIdle()

        val answer = vm.uiState.value.answer!!
        assertEquals("Cloud · Gemini Nano was busy", answer.source!!.label)
        assertEquals("* Cloud", answer.text)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `Nano error with the cloud off is a friendly message, and Retry runs again`() = runTest(mainRule.dispatcher) {
        nano.failWith = NanoException("Gemini Nano was busy")
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(SummaryEvent.CloudToggled(false))

        vm.onEvent(SummaryEvent.SummariseClicked(article))
        advanceUntilIdle()
        assertEquals("Gemini Nano was busy, and the cloud is off. Turn it on or tap Retry.", vm.uiState.value.error)

        nano.failWith = null
        vm.onEvent(SummaryEvent.RetryClicked)
        advanceUntilIdle()
        assertNull(vm.uiState.value.error)
        assertEquals(2, nano.texts.size)
    }

    @Test
    fun `cancel keeps what arrived and marks it cancelled`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onEvent(SummaryEvent.SummariseClicked(article))
        vm.onEvent(SummaryEvent.CancelClicked)
        advanceUntilIdle()

        val answer = vm.uiState.value.answer!!
        assertTrue(answer.cancelled)
        assertFalse(answer.isRunning)
        assertEquals("", answer.text)
    }
}
