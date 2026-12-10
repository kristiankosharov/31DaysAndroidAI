package com.task.a31daysandroidai.ui.localchat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.ContextFullException
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelMissingException
import com.task.a31daysandroidai.data.models.SUMMARY_PREFIX
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.localchat.CompactLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.LoadLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.NewLocalChatUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.ReleaseLocalModelUseCase
import com.task.a31daysandroidai.domain.usecase.localchat.SendLocalMessageUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocalChatViewModel(
    private val loadModel: LoadLocalModelUseCase,
    private val newChat: NewLocalChatUseCase,
    private val sendMessage: SendLocalMessageUseCase,
    private val compactChat: CompactLocalChatUseCase,
    private val releaseModel: ReleaseLocalModelUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocalChatUiState())
    val uiState: StateFlow<LocalChatUiState> = _uiState.asStateFlow()

    /** The last reply, reset or compaction; each new one waits for it, so the conversation is never used twice at once. */
    private var job: Job? = null
    private var nextId = 0L
    private var failedText: String? = null
    /** The message that didn't fit; sent again after a new chat or compaction. */
    private var pendingText: String? = null

    fun onEvent(event: LocalChatEvent) {
        when (event) {
            LocalChatEvent.LoadClicked -> load()
            is LocalChatEvent.SendClicked -> send(event.text)
            LocalChatEvent.StopClicked -> stop()
            LocalChatEvent.NewChatClicked -> startNewChat()
            LocalChatEvent.RetryClicked -> failedText?.let(::send)
            LocalChatEvent.StartFreshClicked -> startFreshWithPending()
            LocalChatEvent.CompactClicked -> compact()
            LocalChatEvent.DismissContextFullClicked -> dismissPending()
        }
    }

    // Once: a second tap while loading, or after, does nothing. The repository loads on Dispatchers.IO.
    private fun load() {
        val status = _uiState.value.model
        if (status is ModelStatus.Loading || status is ModelStatus.Loaded) return
        _uiState.update { it.copy(model = ModelStatus.Loading) }
        viewModelScope.launch {
            val next = try {
                ModelStatus.Loaded(loadModel())
            } catch (e: CancellationException) {
                throw e
            } catch (e: ModelMissingException) {
                ModelStatus.Missing(e.adbCommand)
            } catch (e: OutOfMemoryError) {
                ModelStatus.Failed(OUT_OF_MEMORY)
            } catch (e: Exception) {
                ModelStatus.Failed(loadFailure(e))
            }
            _uiState.update { it.copy(model = next) }
        }
    }

    private fun send(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || !_uiState.value.canSend) return
        failedText = null
        _uiState.update {
            it.copy(
                messages = it.messages + LocalMessage.User(nextId++, prompt) + LocalMessage.Model(nextId++),
                error = null,
            )
        }
        launchAfterCurrent { streamReply(prompt) }
    }

    /** Streams into the last message, a [LocalMessage.Model] bubble the caller has already added. */
    private suspend fun streamReply(prompt: String) {
        try {
            val stats = sendMessage(prompt) { piece -> updateReply { copy(text = this.text + piece) } }
            updateReply { copy(stats = stats, isStreaming = false) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ContextFullException) {
            // Nothing was generated: drop the empty bubble and keep the message for after the fix.
            pendingText = prompt
            _uiState.update {
                it.copy(
                    messages = it.messages.dropLast(1),
                    contextFull = ContextFull(e.usedTokens, e.inputTokens, e.maxTokens, e.messageTooLong),
                )
            }
        } catch (e: Exception) {
            failedText = prompt
            updateReply { copy(isStreaming = false, failed = true) }
            _uiState.update { it.copy(error = "The model stopped before finishing. Tap Retry.") }
        }
    }

    private fun stop() {
        if (!_uiState.value.isStreaming) return
        job?.cancel() // stops collecting, and LiteRT-LM stops generating
        updateReply { copy(isStreaming = false, cancelled = true) }
    }

    // Instant: the engine stays loaded, only the conversation is replaced.
    private fun startNewChat() {
        if (_uiState.value.model !is ModelStatus.Loaded) return
        job?.cancel()
        failedText = null
        pendingText = null
        _uiState.update { it.copy(messages = emptyList(), error = null, contextFull = null, compacting = false) }
        launchAfterCurrent { newChat() }
    }

    /** "Start new chat" on the full-chat card: a clean slate, then the message that didn't fit. */
    private fun startFreshWithPending() {
        val prompt = pendingText ?: return
        val pending = _uiState.value.messages.lastOrNull() as? LocalMessage.User ?: return
        pendingText = null
        _uiState.update {
            it.copy(messages = listOf(pending, LocalMessage.Model(nextId++)), contextFull = null, error = null)
        }
        launchAfterCurrent {
            newChat()
            streamReply(prompt)
        }
    }

    /** "Compact chat": summary + last exchange in a new conversation, then the message that didn't fit. */
    private fun compact() {
        val state = _uiState.value
        val full = state.contextFull ?: return
        val prompt = pendingText ?: return
        val pending = state.messages.lastOrNull() as? LocalMessage.User ?: return
        if (full.messageTooLong || full.compactFailed) return

        val history = state.messages.dropLast(1).filter { it !is LocalMessage.Model || it.text.isNotEmpty() }
        _uiState.update { it.copy(contextFull = null, compacting = true) }
        launchAfterCurrent {
            val compacted = try {
                compactChat(history.map(::toTurn), full.max)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The chat is now empty underneath, so only a fresh start is offered.
                _uiState.update { it.copy(compacting = false, contextFull = full.copy(compactFailed = true)) }
                return@launchAfterCurrent
            }
            pendingText = null
            _uiState.update {
                it.copy(
                    messages = listOf(LocalMessage.Summary(nextId++, compacted.summary)) +
                        history.takeLast(compacted.keptTurns) + pending + LocalMessage.Model(nextId++),
                    compacting = false,
                )
            }
            streamReply(prompt)
        }
    }

    private fun dismissPending() {
        if (_uiState.value.contextFull == null) return
        pendingText = null
        _uiState.update { state ->
            val withoutPending = if (state.messages.lastOrNull() is LocalMessage.User) state.messages.dropLast(1) else state.messages
            state.copy(messages = withoutPending, contextFull = null)
        }
    }

    private fun launchAfterCurrent(block: suspend () -> Unit) {
        val previous = job
        job = viewModelScope.launch {
            previous?.join()
            block()
        }
    }

    private fun toTurn(message: LocalMessage): ChatTurn = when (message) {
        is LocalMessage.User -> ChatTurn(fromUser = true, text = message.text)
        is LocalMessage.Model -> ChatTurn(fromUser = false, text = message.text)
        is LocalMessage.Summary -> ChatTurn(fromUser = true, text = SUMMARY_PREFIX + message.text)
    }

    private fun updateReply(transform: LocalMessage.Model.() -> LocalMessage.Model) {
        _uiState.update { state ->
            val last = state.messages.lastOrNull() as? LocalMessage.Model ?: return@update state
            state.copy(messages = state.messages.dropLast(1) + last.transform())
        }
    }

    private fun loadFailure(e: Exception): String = when {
        e is ModelLoadException && e.outOfMemory -> OUT_OF_MEMORY
        e is ModelLoadException ->
            "The model didn't load on the GPU or the CPU. Check that the file is a .litertlm model, then try again."
        else -> "Couldn't load the model. Try again."
    }

    override fun onCleared() {
        releaseModel()
    }

    companion object {
        private const val OUT_OF_MEMORY =
            "Not enough free memory for this model. Close other apps, or use a smaller model from your Day 8 report."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                LocalChatViewModel(
                    loadModel = AppModule.loadLocalModelUseCase(app),
                    newChat = AppModule.newLocalChatUseCase(app),
                    sendMessage = AppModule.sendLocalMessageUseCase(app),
                    compactChat = AppModule.compactLocalChatUseCase(app),
                    releaseModel = AppModule.releaseLocalModelUseCase(app),
                )
            }
        }
    }
}
