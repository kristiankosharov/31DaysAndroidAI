package com.task.a31daysandroidai.ui.interview

sealed interface InterviewEvent {
    data class TopicSelected(val topic: String) : InterviewEvent
    data class LevelSelected(val level: String) : InterviewEvent
    data object StartClicked : InterviewEvent
    data class DraftChanged(val text: String) : InterviewEvent
    data object SendClicked : InterviewEvent
    data object RetryClicked : InterviewEvent
    data object NewInterviewClicked : InterviewEvent
}
