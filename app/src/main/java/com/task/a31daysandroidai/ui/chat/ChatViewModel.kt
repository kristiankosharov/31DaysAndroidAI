package com.task.a31daysandroidai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.repository.GeminiChatRepository
import com.task.a31daysandroidai.domain.usecase.SendPromptUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.TimeSource

class ChatViewModel(
    private val sendPrompt: SendPromptUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var nextId = 0L
    private var streamJob: Job? = null
    private var activeReplyId: Long? = null
    private var requestStart: TimeSource.Monotonic.ValueTimeMark? = null

    /** Single entry point for everything the UI does. */
    fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.SendClicked -> send(event.prompt)
            ChatEvent.StopClicked -> cancel()
        }
    }

    private fun send(prompt: String) {
        if (prompt.isBlank() || _uiState.value.isStreaming) return

        val userId = nextId++
        val replyId = nextId++
        val start = TimeSource.Monotonic.markNow()
        activeReplyId = replyId
        requestStart = start
        _uiState.update {
            it.copy(
                messages = it.messages +
                    ChatMessage.User(id = userId, text = prompt.trim()) +
                    ChatMessage.Model(id = replyId),
            )
        }

        streamJob = viewModelScope.launch {
            // Counted in parallel so the extra round trip doesn't inflate TTFT.
            launch {
                try {
                    val tokens = sendPrompt.countTokens(prompt)
                    updateMessage<ChatMessage.User>(userId) { copy(promptTokens = tokens) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The count is informational; a failure must not kill the reply.
                }
            }

            var ttft: Duration? = null
            try {
                sendPrompt(prompt).collect { chunk ->
                    val firstTokenAt = ttft ?: start.elapsedNow().also { ttft = it }
                    updateMessage<ChatMessage.Model>(replyId) {
                        copy(text = text + chunk, timeToFirstToken = firstTokenAt)
                    }
                }
                updateMessage<ChatMessage.Model>(replyId) {
                    copy(totalTime = start.elapsedNow(), isStreaming = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateMessage<ChatMessage.Model>(replyId) {
                    copy(
                        totalTime = start.elapsedNow(),
                        isStreaming = false,
                        error = e.message ?: e.javaClass.simpleName,
                    )
                }
            }
        }
    }

    private fun cancel() {
        val replyId = activeReplyId ?: return
        if (!_uiState.value.isStreaming) return
        streamJob?.cancel()
        // Update synchronously so Send comes back right away and a late chunk can't race us.
        val total = requestStart?.elapsedNow()
        updateMessage<ChatMessage.Model>(replyId) {
            copy(totalTime = total, isStreaming = false, cancelled = true)
        }
    }

    private inline fun <reified T : ChatMessage> updateMessage(
        id: Long,
        crossinline transform: T.() -> T,
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { message ->
                    if (message.id == id && message is T) message.transform() else message
                },
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(SendPromptUseCase(GeminiChatRepository())) }
        }
    }
}
