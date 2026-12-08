package com.task.a31daysandroidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.error.toUiError
import com.task.a31daysandroidai.data.models.Style
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.roast.RoastCodeUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RoastViewModel(
    private val roastCode: RoastCodeUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoastUiState())
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    /** The code and style of the last roast, for Retry. */
    private var lastRequest: Pair<String, Style>? = null

    /** Single entry point for everything the UI does. */
    fun onEvent(event: RoastEvent) {
        when (event) {
            is RoastEvent.CodeChanged -> _uiState.update { it.copy(code = event.code) }
            is RoastEvent.StyleSelected -> _uiState.update { it.copy(style = event.style) }
            RoastEvent.RoastClicked -> _uiState.value.let { if (it.canRoast) roast(it.code.trimEnd(), it.style) }
            RoastEvent.RetryClicked -> lastRequest?.let { (code, style) -> if (!_uiState.value.isStreaming) roast(code, style) }
        }
    }

    private fun roast(code: String, style: Style) {
        lastRequest = code to style
        _uiState.update {
            it.copy(roastedCode = code, reply = "", error = null, isStreaming = true)
        }
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            try {
                roastCode(code, style)
                    .collect { text -> _uiState.update { it.copy(reply = it.reply + text) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.toUiError().message) }
            } finally {
                _uiState.update { it.copy(isStreaming = false) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RoastViewModel(AppModule.roastCodeUseCase()) }
        }
    }
}
