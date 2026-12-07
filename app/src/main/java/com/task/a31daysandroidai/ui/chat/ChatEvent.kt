package com.task.a31daysandroidai.ui.chat

/** Everything the user can do on the chat screen, sent from the UI to [ChatViewModel]. */
sealed interface ChatEvent {
    data class SendClicked(val prompt: String) : ChatEvent
    data object StopClicked : ChatEvent
    data object RetryClicked : ChatEvent
}
