package com.task.a31daysandroidai.ui.localchat

/** Everything the user can do on the on-device chat screen, sent to [LocalChatViewModel]. */
sealed interface LocalChatEvent {
    data object LoadClicked : LocalChatEvent
    data class SendClicked(val text: String) : LocalChatEvent
    data object StopClicked : LocalChatEvent
    /** The top bar action: clear everything. */
    data object NewChatClicked : LocalChatEvent
    data object RetryClicked : LocalChatEvent

    // The "chat is full" card.
    /** Start over and send the message that didn't fit. */
    data object StartFreshClicked : LocalChatEvent
    /** Summarise the chat, then send the message that didn't fit. */
    data object CompactClicked : LocalChatEvent
    /** The message alone is too long: drop it. */
    data object DismissContextFullClicked : LocalChatEvent
}
