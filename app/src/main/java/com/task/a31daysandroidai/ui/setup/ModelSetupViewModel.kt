package com.task.a31daysandroidai.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.models.MODELS
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.download.LoadDownloadedModelUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ModelSetupViewModel(
    observeModelState: ObserveModelStateUseCase,
    private val startDownload: StartModelDownloadUseCase,
    private val cancelDownload: CancelModelDownloadUseCase,
    private val loadModel: LoadDownloadedModelUseCase,
    models: List<ModelSpec> = MODELS,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelSetupUiState(models = models))
    val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    init {
        // WorkManager's state outlives this screen and the app, so it's the source of truth; one collector per model.
        models.forEach { model ->
            viewModelScope.launch {
                observeModelState(model).collect { state ->
                    _uiState.update { it.copy(states = it.states + (model.fileName to state)) }
                }
            }
        }
    }

    fun onEvent(event: ModelSetupEvent) {
        when (event) {
            is ModelSetupEvent.WifiOnlyChanged -> changeWifiOnly(event.wifiOnly)
            is ModelSetupEvent.DownloadClicked -> startDownload(event.model, _uiState.value.wifiOnly)
            is ModelSetupEvent.CancelClicked -> cancelDownload(event.model)
            is ModelSetupEvent.StartChattingClicked -> startChatting(event.model)
            ModelSetupEvent.ChatOpened -> _uiState.update { it.copy(openChat = false) }
        }
    }

    // Each running download is re-enqueued with REPLACE: its .part file stays, so the new request resumes.
    private fun changeWifiOnly(wifiOnly: Boolean) {
        val state = _uiState.value
        if (state.wifiOnly == wifiOnly) return
        _uiState.update { it.copy(wifiOnly = wifiOnly) }
        state.models.filter { state.stateOf(it).isActive }.forEach { startDownload(it, wifiOnly, replace = true) }
    }

    // One load at a time: the repository holds one model, and loading another frees the first.
    private fun startChatting(model: ModelSpec) {
        val state = _uiState.value
        if (state.stateOf(model) != ModelState.Ready || state.loading != null) return
        _uiState.update { it.copy(loading = model, loadError = null) }
        viewModelScope.launch {
            val error = try {
                loadModel(model)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                OUT_OF_MEMORY
            } catch (e: ModelLoadException) {
                if (e.outOfMemory) OUT_OF_MEMORY else "The model didn't load on the GPU or the CPU. Try again."
            } catch (e: Exception) {
                "Couldn't load the model. Try again."
            }
            _uiState.update {
                it.copy(loading = null, loadError = error?.let { m -> LoadError(model, m) }, openChat = error == null)
            }
        }
    }

    companion object {
        private const val OUT_OF_MEMORY =
            "Not enough free memory for this model. Close other apps, or pick the smaller model."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                ModelSetupViewModel(
                    observeModelState = AppModule.observeModelStateUseCase(app),
                    startDownload = AppModule.startModelDownloadUseCase(app),
                    cancelDownload = AppModule.cancelModelDownloadUseCase(app),
                    loadModel = AppModule.loadDownloadedModelUseCase(app),
                )
            }
        }
    }
}
