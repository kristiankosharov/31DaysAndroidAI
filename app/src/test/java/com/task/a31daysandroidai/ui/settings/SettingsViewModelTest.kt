package com.task.a31daysandroidai.ui.settings

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.repository.router.InMemoryRouteLogRepository
import com.task.a31daysandroidai.data.repository.settings.FakeSettingsRepository
import com.task.a31daysandroidai.data.router.Decision
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.domain.usecase.router.ObserveRouteLogUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val log = InMemoryRouteLogRepository()

    private fun decision(kind: Kind, fellBack: Boolean = false) = Decision(kind, "DEVICE", "offline", fellBack, 1340)

    @Test
    fun `wi-fi only by default, and a choice is saved`() = runTest(mainRule.dispatcher) {
        val vm = SettingsViewModel(
            ObserveCloudPolicyUseCase(settings), ObserveRouteLogUseCase(log), ObserveDownloadWifiOnlyUseCase(settings),
            SetCloudPolicyUseCase(settings), SetDownloadWifiOnlyUseCase(settings),
            dispatcher = mainRule.dispatcher,
        )
        advanceUntilIdle()
        assertEquals(CloudPolicy.WIFI_ONLY, vm.uiState.value.policy)

        vm.onEvent(SettingsEvent.PolicySelected(CloudPolicy.ALLOWED))
        advanceUntilIdle()
        assertEquals(CloudPolicy.ALLOWED, settings.cloudPolicy.value)
        assertEquals(CloudPolicy.ALLOWED, vm.uiState.value.policy)

        assertEquals(true, vm.uiState.value.downloadWifiOnly)
        vm.onEvent(SettingsEvent.DownloadWifiOnlyChanged(false))
        advanceUntilIdle()
        assertEquals(false, settings.downloadWifiOnly.value)
        assertEquals(false, vm.uiState.value.downloadWifiOnly)
    }

    @Test
    fun `the route log item counts the decisions`() = runTest(mainRule.dispatcher) {
        val vm = SettingsViewModel(
            ObserveCloudPolicyUseCase(settings), ObserveRouteLogUseCase(log), ObserveDownloadWifiOnlyUseCase(settings),
            SetCloudPolicyUseCase(settings), SetDownloadWifiOnlyUseCase(settings),
            dispatcher = mainRule.dispatcher,
        )
        log.add(decision(Kind.SHORT))
        log.add(decision(Kind.JSON))
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.decisionCount)
    }

    @Test
    fun `the route log shows the newest first`() = runTest(mainRule.dispatcher) {
        val vm = RouteLogViewModel(ObserveRouteLogUseCase(log))
        log.add(decision(Kind.SHORT))
        log.add(decision(Kind.JSON))
        advanceUntilIdle()
        assertEquals(listOf(Kind.JSON, Kind.SHORT), vm.uiState.value.decisions.map { it.kind })
    }

    @Test
    fun `route log labels`() {
        val d = decision(Kind.SHORT)
        assertEquals("Phone", d.routeText())
        assertEquals("Phone → Cloud", d.copy(fellBack = true).routeText())
        assertEquals("Cloud → Phone", d.copy(route = "CLOUD", fellBack = true).routeText())
        assertEquals("Cloud", d.copy(route = "CLOUD").routeText())
        assertEquals("1.3 s", d.timeText())
    }
}
