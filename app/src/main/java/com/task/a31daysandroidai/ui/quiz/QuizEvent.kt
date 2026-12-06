package com.task.a31daysandroidai.ui.quiz

sealed interface QuizEvent {
    data class TopicSelected(val topic: String) : QuizEvent
    data class CustomTopicChanged(val text: String) : QuizEvent
    data object StartClicked : QuizEvent
    data object RetryClicked : QuizEvent
    data class OptionClicked(val index: Int) : QuizEvent
    data object FiftyFiftyClicked : QuizEvent
    data object AskAiClicked : QuizEvent
    data object ReportClicked : QuizEvent
    data object PlayAgainClicked : QuizEvent
}
