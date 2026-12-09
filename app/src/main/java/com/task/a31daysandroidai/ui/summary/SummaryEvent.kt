package com.task.a31daysandroidai.ui.summary

/** Everything the user can do on the summariser screen, sent from the UI to [SummaryViewModel]. */
sealed interface SummaryEvent {
    data class CloudToggled(val allowed: Boolean) : SummaryEvent
    data class SummariseClicked(val text: String) : SummaryEvent
    data object CancelClicked : SummaryEvent
    data object RetryClicked : SummaryEvent
}
