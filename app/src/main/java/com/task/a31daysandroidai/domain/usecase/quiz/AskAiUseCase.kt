package com.task.a31daysandroidai.domain.usecase.quiz

import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.repository.quiz.QuizRepository

class AskAiUseCase(
    private val repository: QuizRepository,
) {
    /**
     * A one-line hint. The prompt says never to name the answer, but the app checks too:
     * a hint that contains the answer is asked for again once, then replaced with [FALLBACK].
     */
    suspend operator fun invoke(question: Question): String {
        repeat(ATTEMPTS) {
            val hint = repository.hint(question).lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            if (hint.isNotEmpty() && !hint.contains(question.correctOption.trim(), ignoreCase = true)) return hint
            AiLog.step("Quiz/Hint", "Hint was empty or gave the answer away, discarded")
        }
        return FALLBACK
    }

    internal companion object {
        const val ATTEMPTS = 2
        const val FALLBACK = "The AI's hint gave the answer away, so we hid it. Trust your gut!"
    }
}
