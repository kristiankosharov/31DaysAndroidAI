package com.task.a31daysandroidai.ui.summary

import com.task.a31daysandroidai.data.models.NanoState
import com.task.a31daysandroidai.data.models.SummaryPart

data class SummaryUiState(
    val nano: NanoState = NanoState.Checking,
    val cloudAllowed: Boolean = true,
    val answer: SummaryAnswer? = null,
    /** Route.Blocked: why nothing was called. */
    val blocked: String? = null,
    /** The last run failed with this friendly message; Retry runs it again. */
    val error: String? = null,
) {
    val isRunning: Boolean get() = answer?.isRunning == true
}

data class SummaryAnswer(
    val source: SummaryPart.Source? = null,
    val text: String = "",
    val firstWordsMs: Long? = null,
    val doneMs: Long? = null,
    val isRunning: Boolean = true,
    val cancelled: Boolean = false,
) {
    /** The "* " bullets, without their markers; the last one may still be growing. */
    val bullets: List<String>
        get() = text.lines()
            .map { it.trim().removePrefix("* ").removePrefix("- ").trim() }
            .filter { it.isNotEmpty() }
}
