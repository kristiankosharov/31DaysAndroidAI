package com.task.a31daysandroidai.ui.bench

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.models.BenchStep
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.bench.BenchModelUseCase
import com.task.a31daysandroidai.domain.usecase.bench.ListModelFilesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ModelBenchViewModel(
    private val listModelFiles: ListModelFilesUseCase,
    private val benchModel: BenchModelUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelBenchUiState())
    val uiState: StateFlow<ModelBenchUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun onEvent(event: ModelBenchEvent) {
        when (event) {
            ModelBenchEvent.RefreshClicked -> refresh()
            is ModelBenchEvent.FileToggled -> toggle(event.name)
            ModelBenchEvent.RunClicked -> run()
        }
    }

    // Every file starts checked; a refresh keeps what the user unchecked.
    private fun refresh() {
        if (_uiState.value.running) return
        viewModelScope.launch(dispatcher) {
            val found = listModelFiles()
            _uiState.update { state ->
                val known = state.files.map { it.name }.toSet()
                val names = found.files.map { it.name }
                state.copy(
                    folder = found.folder.path,
                    files = found.files,
                    checked = names.filter { it in state.checked || it !in known }.toSet(),
                )
            }
        }
    }

    private fun toggle(name: String) {
        if (_uiState.value.running) return
        _uiState.update { it.copy(checked = if (name in it.checked) it.checked - name else it.checked + name) }
    }

    // One model at a time, smallest first: two loaded together would run most phones out of memory.
    private fun run() {
        val state = _uiState.value
        if (!state.canRun) return
        val selected = state.files.filter { it.name in state.checked }
        _uiState.update { it.copy(running = true, columns = emptyList()) }
        viewModelScope.launch(dispatcher) {
            try {
                for (model in selected) {
                    val column = benchOne(model)
                    _uiState.update { it.copy(columns = it.columns + column) }
                }
            } finally {
                _uiState.update { it.copy(running = false, progress = null) }
            }
        }
    }

    private suspend fun benchOne(model: ModelFile): BenchColumn = try {
        BenchColumn.Done(benchModel(model) { step -> _uiState.update { it.copy(progress = progressText(model, step)) } })
    } catch (e: CancellationException) {
        throw e
    } catch (e: OutOfMemoryError) {
        BenchColumn.Failed(model.name, model.sizeMb, OUT_OF_MEMORY)
    } catch (e: ModelLoadException) {
        BenchColumn.Failed(model.name, model.sizeMb, if (e.outOfMemory) OUT_OF_MEMORY else "Didn't load")
    } catch (e: Exception) {
        BenchColumn.Failed(model.name, model.sizeMb, "Failed: ${e.message ?: e::class.simpleName}")
    }

    private fun progressText(model: ModelFile, step: BenchStep): String = "Benching ${model.name}… " + when (step) {
        BenchStep.Loading -> "loading"
        is BenchStep.Probing -> "probe ${step.number} of ${step.total}"
        is BenchStep.Timing -> "speed run ${step.run} of ${step.total}"
    }

    companion object {
        const val OUT_OF_MEMORY = "Out of memory"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                ModelBenchViewModel(
                    listModelFiles = AppModule.listModelFilesUseCase(app),
                    benchModel = AppModule.benchModelUseCase(app),
                )
            }
        }
    }
}
