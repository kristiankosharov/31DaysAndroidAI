package com.task.a31daysandroidai.ui.summary

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.error.toUiError
import com.task.a31daysandroidai.data.models.NanoException
import com.task.a31daysandroidai.data.models.NanoState
import com.task.a31daysandroidai.data.models.Route
import com.task.a31daysandroidai.data.models.SummaryPart
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.summary.ChooseRouteUseCase
import com.task.a31daysandroidai.domain.usecase.summary.PrepareNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.ReleaseNanoUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeInCloudUseCase
import com.task.a31daysandroidai.domain.usecase.summary.SummarizeOnDeviceUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val prepareNano: PrepareNanoUseCase,
    private val chooseRoute: ChooseRouteUseCase,
    private val summarizeOnDevice: SummarizeOnDeviceUseCase,
    private val summarizeInCloud: SummarizeInCloudUseCase,
    private val releaseNano: ReleaseNanoUseCase,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var startedAt = 0L
    /** The text of the run that failed, for Retry. */
    private var failedText: String? = null

    init {
        // Once per screen. The repository does the work on Dispatchers.IO.
        viewModelScope.launch {
            prepareNano().collect { nano -> _uiState.update { it.copy(nano = nano) } }
        }
    }

    fun onEvent(event: SummaryEvent) {
        when (event) {
            is SummaryEvent.CloudToggled -> _uiState.update { it.copy(cloudAllowed = event.allowed) }
            is SummaryEvent.SummariseClicked -> summarise(event.text)
            SummaryEvent.CancelClicked -> cancel()
            SummaryEvent.RetryClicked -> failedText?.let(::summarise)
        }
    }

    private fun summarise(text: String) {
        val state = _uiState.value
        if (state.isRunning) return
        failedText = null

        val route = chooseRoute(text, state.nano == NanoState.Ready, state.cloudAllowed)
        val parts = when (route) {
            is Route.Blocked -> {
                _uiState.update { it.copy(answer = null, error = null, blocked = route.why) }
                return
            }
            Route.OnDevice -> summarizeOnDevice(text, state.cloudAllowed)
            is Route.Cloud -> summarizeInCloud(text, route.why)
        }

        startedAt = now()
        _uiState.update { it.copy(answer = SummaryAnswer(), error = null, blocked = null) }
        job = viewModelScope.launch {
            try {
                parts.collect { onPart(it) }
                updateAnswer { copy(doneMs = now() - startedAt, isRunning = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failedText = text
                updateAnswer { copy(doneMs = now() - startedAt, isRunning = false) }
                _uiState.update { it.copy(error = friendlyMessage(e)) }
            }
        }
    }

    private fun onPart(part: SummaryPart) = when (part) {
        is SummaryPart.Source -> updateAnswer { copy(source = part) }
        is SummaryPart.Piece -> updateAnswer {
            copy(text = text + part.text, firstWordsMs = firstWordsMs ?: (now() - startedAt))
        }
        // Nano gave up halfway: the cloud starts over, so its first words are timed afresh.
        SummaryPart.Reset -> updateAnswer { copy(text = "", firstWordsMs = null) }
    }

    private fun cancel() {
        if (!_uiState.value.isRunning) return
        job?.cancel() // stops collecting, which cancels the Nano request or the cloud stream
        updateAnswer { copy(doneMs = now() - startedAt, isRunning = false, cancelled = true) }
    }

    private fun friendlyMessage(e: Exception): String = when {
        e is NanoException && e.fallbackReason == null ->
            "Gemini Nano paused while the app was in the background. Tap Retry."
        e is NanoException -> "${e.fallbackReason}, and the cloud is off. Turn it on or tap Retry."
        else -> e.toUiError().message
    }

    private inline fun updateAnswer(crossinline transform: SummaryAnswer.() -> SummaryAnswer) {
        _uiState.update { state -> state.copy(answer = state.answer?.transform()) }
    }

    override fun onCleared() {
        releaseNano()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                SummaryViewModel(
                    prepareNano = AppModule.prepareNanoUseCase(app),
                    chooseRoute = AppModule.chooseRouteUseCase(),
                    summarizeOnDevice = AppModule.summarizeOnDeviceUseCase(app),
                    summarizeInCloud = AppModule.summarizeInCloudUseCase(),
                    releaseNano = AppModule.releaseNanoUseCase(app),
                )
            }
        }
    }
}
