package com.task.a31daysandroidai.ui.quiz

import com.task.a31daysandroidai.data.quiz.NO_PRIZE
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.prizes

val QUIZ_TOPICS = listOf("Cricket", "Bollywood", "Space", "Indian history", "Food", "Geography")

/** Which of the three screens is showing. */
sealed interface QuizStep {
    data object Topic : QuizStep
    data object Question : QuizStep
    data object Result : QuizStep
}

data class QuizUiState(
    val step: QuizStep = QuizStep.Topic,

    // Topic
    val selectedTopic: String? = QUIZ_TOPICS.first(),
    val customTopic: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,

    // Question
    val topic: String = "",
    val questions: List<Question> = emptyList(),
    val index: Int = 0,
    /** The option the player tapped; set while the answer is being revealed. */
    val selected: Int? = null,
    /** Options removed by 50:50. */
    val hidden: Set<Int> = emptySet(),
    val fiftyFiftyUsed: Boolean = false,
    val askAiUsed: Boolean = false,
    val isHintLoading: Boolean = false,
    val hint: String? = null,
    /** The hint request failed with this message; Retry asks again (the lifeline was given back). */
    val hintError: String? = null,
    val reported: Boolean = false,
    /** A short note under the question, e.g. the thank-you after a report. */
    val message: String? = null,

    // Result
    val wonPrize: String = NO_PRIZE,
    /** The question the player got wrong, or null if they won it all. */
    val missed: Question? = null,
) {
    /** The topic Start would use: typed text wins over the chip. */
    val chosenTopic: String get() = customTopic.trim().ifEmpty { selectedTopic.orEmpty() }
    val canStart: Boolean get() = chosenTopic.isNotEmpty() && !isLoading

    val current: Question? get() = questions.getOrNull(index)
    val questionNumber: Int get() = index + 1
    val prize: String get() = prizes[index.coerceIn(prizes.indices)]
    val isRevealing: Boolean get() = selected != null
    val canUseFiftyFifty: Boolean get() = !fiftyFiftyUsed && !isRevealing
    val canAskAi: Boolean get() = !askAiUsed && !isRevealing && !isHintLoading
}
