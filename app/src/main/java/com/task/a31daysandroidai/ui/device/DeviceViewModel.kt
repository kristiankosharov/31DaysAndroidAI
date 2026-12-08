package com.task.a31daysandroidai.ui.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.device.CheckNanoUseCase
import com.task.a31daysandroidai.domain.usecase.device.RateModelsUseCase
import com.task.a31daysandroidai.domain.usecase.device.ReadDeviceFactsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Reads the device facts and asks AICore about Nano, once each. Never downloads or runs a model. */
class DeviceViewModel(
    private val readFacts: ReadDeviceFactsUseCase,
    private val checkNano: CheckNanoUseCase,
    private val rateModels: RateModelsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceUiState())
    val uiState: StateFlow<DeviceUiState> = _uiState.asStateFlow()

    init {
        // The repository switches to Dispatchers.IO itself, so this is safe on Main.
        viewModelScope.launch {
            val facts = readFacts()
            _uiState.update { it.copy(facts = facts, models = rateModels(facts)) }
            val nano = checkNano()
            _uiState.update { it.copy(nano = nano) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                DeviceViewModel(
                    readFacts = AppModule.readDeviceFactsUseCase(app),
                    checkNano = AppModule.checkNanoUseCase(app),
                    rateModels = AppModule.rateModelsUseCase(app),
                )
            }
        }
    }
}
