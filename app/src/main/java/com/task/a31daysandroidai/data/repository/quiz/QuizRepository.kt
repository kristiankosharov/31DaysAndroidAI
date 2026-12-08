package com.task.a31daysandroidai.data.repository.quiz

import com.task.a31daysandroidai.data.quiz.Question

interface QuizRepository {
    /** One batch of questions from the model, not yet checked. Empty if the reply wasn't valid JSON. */
    suspend fun generateQuestions(topic: String): List<Question>

    /** A one-line hint for [question]. */
    suspend fun hint(question: Question): String
}
