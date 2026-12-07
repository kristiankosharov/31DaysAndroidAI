package com.task.a31daysandroidai.ui.chat

import kotlin.time.Duration

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    /** The last request failed with this message; Retry sends it again. */
    val error: String? = null,
) {
    val isStreaming: Boolean
        get() = (messages.lastOrNull() as? ChatMessage.Model)?.isStreaming == true
}

sealed interface ChatMessage {
    val id: Long

    data class User(
        override val id: Long,
        val text: String,
        val promptTokens: Int? = null,
    ) : ChatMessage

    data class Model(
        override val id: Long,
        val text: String = "",
        val timeToFirstToken: Duration? = null,
        val totalTime: Duration? = null,
        val isStreaming: Boolean = true,
        val cancelled: Boolean = false,
        val failed: Boolean = false,
    ) : ChatMessage
}
