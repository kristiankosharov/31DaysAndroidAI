package com.task.a31daysandroidai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.task.a31daysandroidai.data.repository.GeminiChatRepository
import com.task.a31daysandroidai.domain.usecase.SendPromptUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatViewModel(
    private val sendPrompt: SendPromptUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun send(prompt: String) {
        if (prompt.isBlank() || _uiState.value is ChatUiState.Loading) return

        _uiState.value = ChatUiState.Loading
        viewModelScope.launch {
            try {
                val reply = sendPrompt(prompt)
                _uiState.update { ChatUiState.Success(reply.text, reply.promptTokens) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { ChatUiState.Error(e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(SendPromptUseCase(GeminiChatRepository())) }
        }
    }
}
