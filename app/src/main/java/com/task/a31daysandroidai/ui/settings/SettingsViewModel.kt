package com.task.a31daysandroidai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.router.ObserveRouteLogUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveDownloadWifiOnlyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.SetDownloadWifiOnlyUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    observePolicy: ObserveCloudPolicyUseCase,
    observeLog: ObserveRouteLogUseCase,
    observeDownloadWifiOnly: ObserveDownloadWifiOnlyUseCase,
    private val setPolicy: SetCloudPolicyUseCase,
    private val setDownloadWifiOnly: SetDownloadWifiOnlyUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { observePolicy().collect { p -> _uiState.update { it.copy(policy = p) } } }
        viewModelScope.launch {
            observeDownloadWifiOnly().collect { w -> _uiState.update { it.copy(downloadWifiOnly = w) } }
        }
        viewModelScope.launch { observeLog().collect { log -> _uiState.update { it.copy(decisionCount = log.size) } } }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.PolicySelected -> viewModelScope.launch(dispatcher) { setPolicy(event.policy) }
            is SettingsEvent.DownloadWifiOnlyChanged ->
                viewModelScope.launch(dispatcher) { setDownloadWifiOnly(event.wifiOnly) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                SettingsViewModel(
                    observePolicy = AppModule.observeCloudPolicyUseCase(app),
                    observeLog = AppModule.observeRouteLogUseCase(),
                    observeDownloadWifiOnly = AppModule.observeDownloadWifiOnlyUseCase(app),
                    setPolicy = AppModule.setCloudPolicyUseCase(app),
                    setDownloadWifiOnly = AppModule.setDownloadWifiOnlyUseCase(app),
                )
            }
        }
    }
}
