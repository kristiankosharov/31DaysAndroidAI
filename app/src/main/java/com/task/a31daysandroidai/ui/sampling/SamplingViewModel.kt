package com.task.a31daysandroidai.ui.sampling

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.repository.LocalSamplerRepository
import com.task.a31daysandroidai.domain.usecase.SampleWordsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Pure local math: this screen never calls an AI model. */
class SamplingViewModel(
    private val sampleWords: SampleWordsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SamplingUiState().withWords())
    val uiState: StateFlow<SamplingUiState> = _uiState.asStateFlow()

    /** Single entry point for everything the UI does. */
    fun onEvent(event: SamplingEvent) {
        when (event) {
            is SamplingEvent.TemperatureChanged -> updateSettings { copy(temperature = event.value) }
            is SamplingEvent.TopKChanged -> updateSettings { copy(topK = event.value) }
            is SamplingEvent.TopPChanged -> updateSettings { copy(topP = event.value) }
            is SamplingEvent.PickWordsClicked -> pickWords(event.count)
        }
    }

    private fun pickWords(count: Int) {
        _uiState.update { it.copy(pickedWords = sampleWords.pick(it.settings, count)) }
    }

    // Old pick counts describe old settings, so a change clears them.
    private inline fun updateSettings(crossinline change: SamplingUiState.() -> SamplingUiState) {
        _uiState.update { it.change().copy(pickedWords = emptyList()).withWords() }
    }

    private fun SamplingUiState.withWords() = copy(words = sampleWords.rank(settings))

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { SamplingViewModel(SampleWordsUseCase(LocalSamplerRepository())) }
        }
    }
}
