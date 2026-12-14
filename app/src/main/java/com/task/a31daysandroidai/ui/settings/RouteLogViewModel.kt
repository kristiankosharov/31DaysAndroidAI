package com.task.a31daysandroidai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.router.ObserveRouteLogUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class RouteLogViewModel(observeLog: ObserveRouteLogUseCase) : ViewModel() {

    val uiState: StateFlow<RouteLogUiState> = observeLog()
        .map { RouteLogUiState(decisions = it.asReversed()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RouteLogUiState())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RouteLogViewModel(AppModule.observeRouteLogUseCase()) }
        }
    }
}
