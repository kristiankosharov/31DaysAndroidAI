package com.task.a31daysandroidai.ui.interview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.error.toUiError
import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import com.task.a31daysandroidai.data.interview.Usage
import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.interview.InterviewUseCases
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SOURCE = "Interview"

/**
 * Holds the interview's [InterviewUseCases] (and through them its history) for as long as the
 * ViewModel lives, so the interview survives rotation.
 */
class InterviewViewModel(
    private val useCases: InterviewUseCases,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    /** What Retry sends again. */
    private sealed interface Request {
        data object Opening : Request
        data class Answer(val text: String) : Request
    }
    private var failed: Request? = null

    fun onEvent(event: InterviewEvent) {
        when (event) {
            is InterviewEvent.TopicSelected -> _uiState.update { it.copy(topic = event.topic) }
            is InterviewEvent.LevelSelected -> _uiState.update { it.copy(level = event.level) }
            InterviewEvent.StartClicked -> _uiState.value.let { start(it.topic, it.level) }
            is InterviewEvent.DraftChanged -> _uiState.update { it.copy(draft = event.text) }
            InterviewEvent.SendClicked -> submit(_uiState.value.draft)
            InterviewEvent.RetryClicked -> retry()
            InterviewEvent.NewInterviewClicked -> reset()
        }
    }

    fun start(topic: String, level: String) {
        job?.cancel()
        _uiState.value = InterviewUiState(step = InterviewStep.Chat, topic = topic, level = level)
        AiLog.step(SOURCE, "Interview started: topic=$topic, level=$level")
        sendOpening()
    }

    fun submit(answer: String) {
        val text = answer.trim()
        val state = _uiState.value
        if (text.isEmpty() || state.isWaiting || state.answered >= TOTAL_QUESTIONS) return

        val number = state.answered + 1
        AiLog.step(SOURCE, "Submitting answer $number of $TOTAL_QUESTIONS")
        _uiState.update { it.copy(messages = it.messages + ChatMessage(text, fromInterviewer = false), draft = "") }

        launchRequest(Request.Answer(text)) {
            if (number < TOTAL_QUESTIONS) {
                val reply = useCases.answer(number, text)
                addUsage(reply.usage)
                _uiState.update {
                    it.copy(answered = number, messages = it.messages + ChatMessage(reply.text, fromInterviewer = true))
                }
            } else {
                finish(text)
            }
        }
    }

    private suspend fun finish(answer: String) {
        val (full, lastThree) = useCases.finish(answer)
        addUsage(full.usage)
        addUsage(lastThree.usage)
        _uiState.update {
            it.copy(answered = TOTAL_QUESTIONS, full = full, lastThree = lastThree, step = InterviewStep.Scorecard)
        }
        AiLog.step(SOURCE, "Interview finished: FULL=${full.scorecard?.score ?: "?"}/10, LAST_3=${lastThree.scorecard?.score ?: "?"}/10, total ${_uiState.value.usage}")
    }

    private fun sendOpening() = launchRequest(Request.Opening) {
        val state = _uiState.value
        val reply = useCases.start(state.topic, state.level)
        addUsage(reply.usage)
        _uiState.update { it.copy(messages = it.messages + ChatMessage(reply.text, fromInterviewer = true)) }
    }

    private fun retry() {
        if (_uiState.value.isWaiting) return
        val request = failed ?: return
        AiLog.step(SOURCE, "Retry: $request")
        _uiState.update { it.copy(error = null) }
        when (request) {
            Request.Opening -> sendOpening()
            // Send whatever is in the box now, in case the answer was edited.
            is Request.Answer -> submit(_uiState.value.draft.ifBlank { request.text })
        }
    }

    private fun reset() {
        job?.cancel()
        failed = null
        _uiState.update { InterviewUiState(topic = it.topic, level = it.level) }
        AiLog.step(SOURCE, "New interview: back to setup")
    }

    private fun launchRequest(request: Request, block: suspend () -> Unit) {
        job?.cancel()
        failed = null
        _uiState.update { it.copy(isWaiting = true, error = null) }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed = request
                _uiState.update { state ->
                    val restored = if (request is Request.Answer) {
                        // Take my answer back out of the chat and into the box, ready for Retry.
                        state.copy(messages = state.messages.dropLast(1), draft = request.text)
                    } else {
                        state
                    }
                    restored.copy(error = e.toUiError().message)
                }
            } finally {
                _uiState.update { it.copy(isWaiting = false) }
            }
        }
    }

    /** Every request's cost goes onto the token meter: one bar per request, sized by its input tokens. */
    private fun addUsage(usage: Usage) {
        _uiState.update {
            it.copy(usage = it.usage + usage, requestInputTokens = it.requestInputTokens + usage.input)
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { InterviewViewModel(AppModule.interviewUseCases()) } }
    }
}
