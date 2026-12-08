package com.task.a31daysandroidai.data.repository.quiz

import com.task.a31daysandroidai.data.quiz.Question

fun sampleQuestion(n: Int) = Question(
    question = "Question $n?",
    options = listOf("Right $n", "Wrong A$n", "Wrong B$n", "Wrong C$n"),
    answer = 0,
    explanation = "Because $n.",
    level = "easy",
)

/** Returns each queued batch in turn, then [defaultBatch]. Hints come from [hints] the same way. */
class FakeQuizRepository : QuizRepository {
    val batches = ArrayDeque<List<Question>>()
    var defaultBatch: List<Question> = List(12) { sampleQuestion(it + 1) }
    val hints = ArrayDeque<String>()
    var failGenerate = false
    var generateCalls = 0
    var hintCalls = 0

    override suspend fun generateQuestions(topic: String): List<Question> {
        generateCalls++
        if (failGenerate) error("offline")
        return batches.removeFirstOrNull() ?: defaultBatch
    }

    override suspend fun hint(question: Question): String {
        hintCalls++
        return hints.removeFirstOrNull() ?: "Think it through."
    }
}
