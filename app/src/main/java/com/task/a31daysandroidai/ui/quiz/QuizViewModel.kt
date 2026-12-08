package com.task.a31daysandroidai.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.error.toUiError
import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.quiz.NO_PRIZE
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.fiftyFifty
import com.task.a31daysandroidai.data.quiz.prizes
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.quiz.AskAiUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.NewGameUseCase
import com.task.a31daysandroidai.domain.usecase.quiz.ReportQuestionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SOURCE = "Quiz"

const val CHECKS_FAILED = "Those questions didn't pass our checks. Try again."
const val REPORT_THANKS = "Thanks! We'll check that question."

/** How long the green and red stay on screen before the game moves on. */
internal const val REVEAL_MILLIS = 1_500L

/** The game lives here, not in the composables, so it survives rotation. */
class QuizViewModel(
    private val newGame: NewGameUseCase,
    private val askAiForHint: AskAiUseCase,
    private val reportQuestion: ReportQuestionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var gameJob: Job? = null
    private var hintJob: Job? = null
    /** The topic of the last new-game request, which Retry sends again. */
    private var lastTopic: String? = null

    fun onEvent(event: QuizEvent) {
        when (event) {
            is QuizEvent.TopicSelected -> _uiState.update { it.copy(selectedTopic = event.topic, customTopic = "") }
            is QuizEvent.CustomTopicChanged -> _uiState.update {
                it.copy(customTopic = event.text, selectedTopic = if (event.text.isBlank()) it.selectedTopic else null)
            }
            QuizEvent.StartClicked -> start(_uiState.value.chosenTopic)
            QuizEvent.RetryClicked -> start(lastTopic ?: _uiState.value.chosenTopic)
            is QuizEvent.OptionClicked -> answer(event.index)
            QuizEvent.FiftyFiftyClicked -> fiftyFifty()
            QuizEvent.AskAiClicked -> askAi()
            QuizEvent.ReportClicked -> report()
            QuizEvent.PlayAgainClicked -> playAgain()
        }
    }

    fun start(topic: String) {
        val chosen = topic.trim()
        if (chosen.isEmpty() || _uiState.value.isLoading) return
        lastTopic = chosen
        gameJob?.cancel()
        hintJob?.cancel()
        _uiState.update { it.copy(isLoading = true, error = null) }
        AiLog.step(SOURCE, "New game: topic=$chosen")
        gameJob = viewModelScope.launch {
            val questions = try {
                newGame(chosen)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.toUiError().message) }
                return@launch
            }
            if (questions == null) {
                _uiState.update { it.copy(isLoading = false, error = CHECKS_FAILED) }
                return@launch
            }
            // A fresh game, keeping only what the topic screen needs.
            _uiState.update {
                QuizUiState(
                    step = QuizStep.Question,
                    selectedTopic = it.selectedTopic,
                    customTopic = it.customTopic,
                    topic = chosen,
                    questions = questions,
                )
            }
        }
    }

    fun answer(choice: Int) {
        val state = _uiState.value
        val question = state.current ?: return
        if (state.step != QuizStep.Question || state.isRevealing || choice in state.hidden || choice !in question.options.indices) return

        hintJob?.cancel()
        _uiState.update { it.copy(selected = choice, isHintLoading = false) }
        gameJob = viewModelScope.launch {
            delay(REVEAL_MILLIS)
            val index = state.index
            when {
                choice != question.answer -> {
                    AiLog.step(SOURCE, "Wrong on question ${index + 1}")
                    finish(won = if (index == 0) NO_PRIZE else prizes[index - 1], missed = question)
                }
                index == state.questions.lastIndex -> {
                    AiLog.step(SOURCE, "Won the top prize")
                    finish(won = prizes.last(), missed = null)
                }
                else -> _uiState.update {
                    it.copy(index = index + 1, selected = null, hidden = emptySet(), hint = null, hintError = null, reported = false, message = null)
                }
            }
        }
    }

    private fun finish(won: String, missed: Question?) {
        _uiState.update { it.copy(step = QuizStep.Result, wonPrize = won, missed = missed, selected = null) }
    }

    fun fiftyFifty() {
        val state = _uiState.value
        val question = state.current ?: return
        if (!state.canUseFiftyFifty) return
        _uiState.update { it.copy(fiftyFiftyUsed = true, hidden = question.fiftyFifty()) }
    }

    fun askAi() {
        val state = _uiState.value
        val question = state.current ?: return
        if (!state.canAskAi) return
        _uiState.update { it.copy(askAiUsed = true, isHintLoading = true, hint = null, hintError = null) }
        hintJob = viewModelScope.launch {
            try {
                val hint = askAiForHint(question)
                _uiState.update { it.copy(isHintLoading = false, hint = hint) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The lifeline didn't work, so give it back.
                _uiState.update { it.copy(isHintLoading = false, askAiUsed = false, hintError = e.toUiError().message) }
            }
        }
    }

    fun report() {
        val state = _uiState.value
        val question = state.current ?: return
        if (state.reported) return
        reportQuestion(state.topic, question)
        _uiState.update { it.copy(reported = true, message = REPORT_THANKS) }
    }

    private fun playAgain() {
        gameJob?.cancel()
        hintJob?.cancel()
        _uiState.update { QuizUiState(selectedTopic = it.selectedTopic, customTopic = it.customTopic) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                QuizViewModel(
                    newGame = AppModule.newGameUseCase(),
                    askAiForHint = AppModule.askAiUseCase(),
                    reportQuestion = AppModule.reportQuestionUseCase(),
                )
            }
        }
    }
}
