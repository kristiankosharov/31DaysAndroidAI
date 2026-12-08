package com.task.a31daysandroidai.domain.usecase.quiz

import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.quiz.QUESTIONS_PER_GAME
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.isValid
import com.task.a31daysandroidai.data.quiz.shuffled
import com.task.a31daysandroidai.data.repository.quiz.QuizRepository

class NewGameUseCase(
    private val repository: QuizRepository,
) {
    /**
     * Asks for questions up to [ATTEMPTS] times and keeps only the ones that pass [isValid].
     * Returns [QUESTIONS_PER_GAME] questions with shuffled options, or null if no batch had enough.
     */
    suspend operator fun invoke(topic: String): List<Question>? {
        repeat(ATTEMPTS) { attempt ->
            val all = repository.generateQuestions(topic)
            val good = all.filter { it.isValid() }
            AiLog.step("Quiz", "Attempt ${attempt + 1}: valid ${good.size} of ${all.size}")
            if (good.size >= QUESTIONS_PER_GAME) return good.take(QUESTIONS_PER_GAME).map { it.shuffled() }
        }
        return null
    }

    private companion object {
        const val ATTEMPTS = 2
    }
}
