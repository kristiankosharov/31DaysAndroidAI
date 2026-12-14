package com.task.a31daysandroidai.ui.router

import com.task.a31daysandroidai.data.router.Kind

sealed interface RouterEvent {
    data class KindSelected(val kind: Kind) : RouterEvent
    data class TextChanged(val text: String) : RouterEvent
    data class PrivateChanged(val private: Boolean) : RouterEvent
    /** An example on the empty chat: fills the box, doesn't send. */
    data class SuggestionClicked(val text: String, val kind: Kind) : RouterEvent
    data object SendClicked : RouterEvent
    data object StopClicked : RouterEvent
    /** Ask again what the reply [id] failed to answer. */
    data class RetryClicked(val id: Long) : RouterEvent
    data object ClearClicked : RouterEvent
    data object DownloadClicked : RouterEvent
    data object CancelDownloadClicked : RouterEvent
    /** The app came to the foreground: prepare the device engine if the model is downloaded. */
    data object AppStarted : RouterEvent
    /** The app went to the background: free the device engine. */
    data object AppStopped : RouterEvent
}
