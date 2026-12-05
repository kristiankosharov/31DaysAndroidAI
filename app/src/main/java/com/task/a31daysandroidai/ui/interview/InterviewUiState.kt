package com.task.a31daysandroidai.ui.interview

import com.task.a31daysandroidai.data.interview.InterviewResult
import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import com.task.a31daysandroidai.data.interview.Usage

val TOPICS = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
val LEVELS = listOf("Junior", "Mid", "Senior")

/** Which of the three screens is showing. */
sealed interface InterviewStep {
    data object Setup : InterviewStep
    data object Chat : InterviewStep
    data object Scorecard : InterviewStep
}

data class ChatMessage(val text: String, val fromInterviewer: Boolean)

data class InterviewUiState(
    val step: InterviewStep = InterviewStep.Setup,
    val topic: String = TOPICS.first(),
    val level: String = LEVELS[1],
    val messages: List<ChatMessage> = emptyList(),
    /** Answers the model has accepted; the app counts these, never the model. */
    val answered: Int = 0,
    val draft: String = "",
    val isWaiting: Boolean = false,
    val error: String? = null,
    val usage: Usage = Usage(0, 0),
    /** Input tokens of each request, one meter bar per entry. */
    val requestInputTokens: List<Int> = emptyList(),
    val full: InterviewResult? = null,
    val lastThree: InterviewResult? = null,
) {
    /** The question on screen, 1..5. */
    val questionNumber: Int get() = (answered + 1).coerceAtMost(TOTAL_QUESTIONS)
    val canSend: Boolean get() = draft.isNotBlank() && !isWaiting && messages.isNotEmpty() && answered < TOTAL_QUESTIONS
}
