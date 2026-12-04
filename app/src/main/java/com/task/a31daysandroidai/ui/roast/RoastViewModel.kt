package com.task.a31daysandroidai.ui.roast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.ai.GenerativeModel
import com.task.a31daysandroidai.data.logging.logged
import com.task.a31daysandroidai.data.prompts.Style
import com.task.a31daysandroidai.data.prompts.modelFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RoastViewModel : ViewModel() {

    // One model per style, built once and reused for every roast.
    private val models: Map<Style, GenerativeModel> = Style.entries.associateWith(::modelFor)

    private val _uiState = MutableStateFlow(RoastUiState())
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null

    /** Single entry point for everything the UI does. */
    fun onEvent(event: RoastEvent) {
        when (event) {
            is RoastEvent.CodeChanged -> _uiState.update { it.copy(code = event.code) }
            is RoastEvent.StyleSelected -> _uiState.update { it.copy(style = event.style) }
            RoastEvent.RoastClicked -> roast()
        }
    }

    private fun roast() {
        val state = _uiState.value
        if (!state.canRoast) return
        val code = state.code.trimEnd()
        val style = state.style
        val model = models.getValue(style)

        _uiState.update {
            it.copy(roastedCode = code, reply = "", error = null, isStreaming = true)
        }
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            try {
                model.generateContentStream(code)
                    .mapNotNull { it.text }
                    .logged(source = "Roast/$style", prompt = code)
                    .collect { text -> _uiState.update { it.copy(reply = it.reply + text) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            } finally {
                _uiState.update { it.copy(isStreaming = false) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RoastViewModel() }
        }
    }
}
