package com.task.a31daysandroidai.ui.chat

sealed interface ChatUiState {
    data object Idle : ChatUiState
    data object Loading : ChatUiState
    data class Success(val reply: String, val promptTokens: Int) : ChatUiState
    data class Error(val message: String) : ChatUiState
}
