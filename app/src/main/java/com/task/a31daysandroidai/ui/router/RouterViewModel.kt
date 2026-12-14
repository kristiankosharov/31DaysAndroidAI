package com.task.a31daysandroidai.ui.router

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.error.toUiError
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.router.AiRequest
import com.task.a31daysandroidai.data.router.Event
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.data.router.ROUTER_MODEL
import com.task.a31daysandroidai.data.router.promptFor
import com.task.a31daysandroidai.di.AppModule
import com.task.a31daysandroidai.domain.usecase.download.CancelModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.download.ObserveModelStateUseCase
import com.task.a31daysandroidai.domain.usecase.download.StartModelDownloadUseCase
import com.task.a31daysandroidai.domain.usecase.router.AskRouterUseCase
import com.task.a31daysandroidai.domain.usecase.router.CloseRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.router.ObserveNetworkUseCase
import com.task.a31daysandroidai.domain.usecase.router.PrepareRouterDeviceUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveCloudPolicyUseCase
import com.task.a31daysandroidai.domain.usecase.settings.ObserveDownloadWifiOnlyUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RouterViewModel(
    observeModelState: ObserveModelStateUseCase,
    observePolicy: ObserveCloudPolicyUseCase,
    observeDownloadWifiOnly: ObserveDownloadWifiOnlyUseCase,
    observeNetwork: ObserveNetworkUseCase,
    private val startDownload: StartModelDownloadUseCase,
    private val cancelDownload: CancelModelDownloadUseCase,
    private val prepareDevice: PrepareRouterDeviceUseCase,
    private val closeDevice: CloseRouterDeviceUseCase,
    private val ask: AskRouterUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouterUiState())
    val uiState: StateFlow<RouterUiState> = _uiState.asStateFlow()

    private var foreground = false
    private var prepareJob: Job? = null
    private var sendJob: Job? = null
    private var nextId = 0L

    init {
        viewModelScope.launch {
            observeModelState(ROUTER_MODEL).collect { state ->
                _uiState.update { it.copy(modelState = state) }
                syncDevice()
            }
        }
        viewModelScope.launch { observePolicy().collect { p -> _uiState.update { it.copy(policy = p) } } }
        viewModelScope.launch {
            observeNetwork().collect { n ->
                // Back online: the "no connection" error no longer applies.
                _uiState.update { it.copy(network = n, downloadError = if (n.online) null else it.downloadError) }
            }
        }
        viewModelScope.launch {
            var first = true
            observeDownloadWifiOnly().collect { wifiOnly ->
                val changed = !first && wifiOnly != _uiState.value.downloadWifiOnly
                first = false
                _uiState.update { it.copy(downloadWifiOnly = wifiOnly) }
                // A running download restarts with the new rule; it keeps the bytes it has.
                if (changed && _uiState.value.canCancelDownload) startDownload(ROUTER_MODEL, wifiOnly, replace = true)
            }
        }
    }

    fun onEvent(event: RouterEvent) {
        when (event) {
            is RouterEvent.KindSelected -> _uiState.update { it.copy(kind = event.kind) }
            is RouterEvent.TextChanged -> _uiState.update { it.copy(text = event.text) }
            is RouterEvent.PrivateChanged -> if (!event.private || _uiState.value.privateAvailable) {
                _uiState.update { it.copy(private = event.private) }
            }
            is RouterEvent.SuggestionClicked -> _uiState.update { it.copy(text = event.text, kind = event.kind) }
            RouterEvent.SendClicked -> send()
            RouterEvent.StopClicked -> sendJob?.cancel()
            is RouterEvent.RetryClicked -> retry(event.id)
            RouterEvent.ClearClicked -> if (!_uiState.value.sending) _uiState.update { it.copy(messages = emptyList()) }
            RouterEvent.DownloadClicked -> download()
            RouterEvent.CancelDownloadClicked -> cancelDownload(ROUTER_MODEL)
            RouterEvent.AppStarted -> { foreground = true; syncDevice() }
            RouterEvent.AppStopped -> { foreground = false; syncDevice() }
        }
    }

    // Starting a download offline would only queue it silently, so say why nothing happens instead.
    private fun download() {
        val state = _uiState.value
        if (!state.canDownload) return
        if (!state.online) {
            _uiState.update { it.copy(downloadError = DOWNLOAD_OFFLINE_MESSAGE) }
            return
        }
        _uiState.update { it.copy(downloadError = null) }
        startDownload(ROUTER_MODEL, state.downloadWifiOnly)
    }

    // Prepared once while the app is in front and the model is downloaded; freed as soon as either stops being true.
    private fun syncDevice() {
        val wanted = foreground && _uiState.value.modelState == ModelState.Ready
        if (wanted) {
            if (prepareJob != null) return
            prepareJob = viewModelScope.launch(dispatcher) {
                _uiState.update { it.copy(device = DeviceStatus.Loading) }
                try {
                    val name = prepareDevice()
                    _uiState.update { it.copy(device = DeviceStatus.Ready(name)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(device = DeviceStatus.Failed(e.message ?: e::class.simpleName.orEmpty())) }
                }
            }
        } else if (prepareJob != null) {
            prepareJob?.cancel()
            prepareJob = null
            closeDevice()
            _uiState.update { it.copy(device = DeviceStatus.Off) }
        }
    }

    private fun send() {
        val state = _uiState.value
        if (!state.canSend) return
        val text = state.text.trim()
        val question = ChatMessage(nextId++, fromUser = true, text = text, kind = state.kind, private = state.private)
        _uiState.update { it.copy(messages = it.messages + question, text = "") }
        reply(text, state.kind, state.private)
    }

    // Replaces the failed reply with a new one; the question stays where it was.
    private fun retry(id: Long) {
        val state = _uiState.value
        if (state.sending) return
        val failed = state.messages.firstOrNull { it.id == id && !it.fromUser } ?: return
        _uiState.update { it.copy(messages = it.messages - failed) }
        reply(failed.question, failed.kind, failed.private)
    }

    private fun reply(text: String, kind: Kind, private: Boolean) {
        val id = nextId++
        val reply = ChatMessage(id, fromUser = false, text = "", kind = kind, private = private, streaming = true, question = text)
        _uiState.update { it.copy(messages = it.messages + reply, sending = true) }
        sendJob = viewModelScope.launch(dispatcher) {
            try {
                ask(AiRequest(kind, promptFor(kind, text), private)).collect { event ->
                    updateReply(id) {
                        when (event) {
                            is Event.Source -> it.copy(source = event.label)
                            is Event.Piece -> it.copy(text = it.text + event.text)
                            Event.Reset -> it.copy(text = "")
                            is Event.Blocked -> it.copy(blocked = event.why)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateReply(id) { it.copy(error = e.toUiError().message) }
            } finally {
                updateReply(id) { it.copy(streaming = false) }
                _uiState.update { it.copy(sending = false) }
            }
        }
    }

    private fun updateReply(id: Long, change: (ChatMessage) -> ChatMessage) =
        _uiState.update { state -> state.copy(messages = state.messages.map { if (it.id == id) change(it) else it }) }

    override fun onCleared() {
        if (prepareJob != null) closeDevice()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                RouterViewModel(
                    observeModelState = AppModule.observeModelStateUseCase(app),
                    observePolicy = AppModule.observeCloudPolicyUseCase(app),
                    observeDownloadWifiOnly = AppModule.observeDownloadWifiOnlyUseCase(app),
                    observeNetwork = AppModule.observeNetworkUseCase(app),
                    startDownload = AppModule.startModelDownloadUseCase(app),
                    cancelDownload = AppModule.cancelModelDownloadUseCase(app),
                    prepareDevice = AppModule.prepareRouterDeviceUseCase(app),
                    closeDevice = AppModule.closeRouterDeviceUseCase(app),
                    ask = AppModule.askRouterUseCase(app),
                )
            }
        }
    }
}
