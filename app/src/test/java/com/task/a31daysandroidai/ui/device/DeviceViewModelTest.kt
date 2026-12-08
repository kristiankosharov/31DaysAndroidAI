package com.task.a31daysandroidai.ui.device

import com.task.a31daysandroidai.data.models.NanoStatus
import com.task.a31daysandroidai.data.repository.device.FakeDeviceRepository
import com.task.a31daysandroidai.domain.usecase.device.CheckNanoUseCase
import com.task.a31daysandroidai.domain.usecase.device.RateModelsUseCase
import com.task.a31daysandroidai.domain.usecase.device.ReadDeviceFactsUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeviceViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeDeviceRepository(nano = NanoStatus.DOWNLOADABLE)

    private fun viewModel() = DeviceViewModel(
        readFacts = ReadDeviceFactsUseCase(repository),
        checkNano = CheckNanoUseCase(repository),
        rateModels = RateModelsUseCase(repository),
    )

    @Test
    fun `starts loading, then shows facts, fits and Nano status`() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        assertNull(vm.uiState.value.facts)
        assertTrue(vm.uiState.value.isCheckingNano)

        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Test phone", state.facts?.name)
        assertEquals(NanoStatus.DOWNLOADABLE, state.nano)
        assertEquals("Gemma 3 1B", state.biggestFit?.name)
        assertEquals(1, repository.nanoChecks)
    }
}
