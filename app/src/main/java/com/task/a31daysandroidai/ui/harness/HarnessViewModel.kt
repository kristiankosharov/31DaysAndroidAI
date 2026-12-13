package com.task.a31daysandroidai.ui.harness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.harness.ListEnginesUseCase
import com.task.a31daysandroidai.domain.usecase.harness.RunHarnessUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HarnessViewModel(
    private val listEngines: ListEnginesUseCase,
    private val runHarness: RunHarnessUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HarnessUiState())
    val uiState: StateFlow<HarnessUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    init {
        refresh()
    }

    fun onEvent(event: HarnessEvent) {
        when (event) {
            HarnessEvent.RefreshClicked -> refresh()
            is HarnessEvent.EngineToggled -> toggle(event.id)
            is HarnessEvent.RunsChanged -> changeRuns(event.delta)
            HarnessEvent.RunClicked -> run()
            HarnessEvent.StopClicked -> stop()
        }
    }

    // Every engine starts checked; a refresh keeps what the user unchecked.
    private fun refresh() {
        if (_uiState.value.running) return
        viewModelScope.launch(dispatcher) {
            val found = listEngines()
            _uiState.update { state ->
                val known = state.choices.map { it.id }.toSet()
                state.copy(
                    choices = found,
                    checked = found.map { it.id }.filter { it in state.checked || it !in known }.toSet(),
                )
            }
        }
    }

    private fun toggle(id: String) {
        if (_uiState.value.running) return
        _uiState.update { it.copy(checked = if (id in it.checked) it.checked - id else it.checked + id) }
    }

    private fun changeRuns(delta: Int) {
        if (_uiState.value.running) return
        _uiState.update { it.copy(runs = (it.runs + delta).coerceIn(MIN_RUNS, MAX_RUNS)) }
    }

    private fun run() {
        val state = _uiState.value
        if (!state.canRun) return
        val selected = state.choices.filter { it.id in state.checked }
        _uiState.update { it.copy(running = true, reports = emptyList(), stopped = false, error = null) }
        job = viewModelScope.launch(dispatcher) {
            try {
                val reports = runHarness(selected, state.runs) { step -> _uiState.update { it.copy(progress = step) } }
                _uiState.update { it.copy(reports = reports) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "The harness failed: ${e.message ?: e::class.simpleName}") }
            } finally {
                _uiState.update { it.copy(running = false, progress = null) }
            }
        }
    }

    // runHarness closes the engine in its finally, so a stopped model doesn't stay in memory.
    private fun stop() {
        val running = job ?: return
        if (!running.isActive) return
        running.cancel()
        _uiState.update { it.copy(stopped = true) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                HarnessViewModel(
                    listEngines = AppModule.listEnginesUseCase(app),
                    runHarness = AppModule.runHarnessUseCase(app),
                )
            }
        }
    }
}
