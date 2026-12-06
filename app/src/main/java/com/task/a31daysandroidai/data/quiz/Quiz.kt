package com.task.a31daysandroidai.data.quiz

import com.google.firebase.ai.type.Schema
import org.json.JSONObject

/** Questions in one game: one per rung of the prize ladder. */
const val QUESTIONS_PER_GAME = 10

/** The prize for each question, lowest first. Answer the last one and you win the top prize. */
val prizes = listOf(
    "€100", "€200", "€500", "€1,000", "€2,000",
    "€5,000", "€10,000", "€25,000", "€100,000", "€1,000,000",
)

/** What you take home if you miss the first question. */
const val NO_PRIZE = "€0"

/** The JSON the quiz model must return. Firebase enforces the shape; [isValid] checks the content. */
val quizSchema = Schema.obj(
    mapOf(
        "questions" to Schema.array(
            Schema.obj(
                mapOf(
                    "question" to Schema.string(),
                    "options" to Schema.array(Schema.string()),
                    "answer" to Schema.integer(),
                    "explanation" to Schema.string(),
                    "level" to Schema.enumeration(listOf("easy", "medium", "hard")),
                ),
            ),
        ),
    ),
)

val quizMaster = """
    You write the questions for AI Euro quiz, a TV quiz show.
    For the topic I give, write 12 multiple-choice questions.
    Rules:
    - Exactly 4 options, all different, and only one of them correct.
    - "answer" is the 0-based index of the correct option.
    - Go from easy to hard: 4 easy, 4 medium, 4 hard.
    - Only well-known facts that can be checked. No opinions, no trick questions.
    - Questions under 25 words. Options under 6 words.
    - "explanation": one sentence under 20 words that says why the answer is right.
    - If the topic is unsafe or makes no sense, write general knowledge questions instead.
""".trimIndent()

val hintMaster = """
    You help a player on a TV quiz show.
    You get a multiple-choice question, its options and the correct answer.
    Reply with one short line, under 20 words, that nudges the player toward the correct answer.
    Never name, quote, spell out or translate the correct answer. Never mention a letter A to D.
    No preamble, just the hint.
""".trimIndent()

data class Question(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val level: String,
) {
    val correctOption: String get() = options[answer]
}

fun parseQuiz(json: String): List<Question> {
    val list = JSONObject(json).getJSONArray("questions")
    return List(list.length()) { i ->
        val q = list.getJSONObject(i)
        val options = q.getJSONArray("options")
        Question(
            question = q.getString("question"),
            options = List(options.length()) { options.getString(it) },
            answer = q.getInt("answer"),
            explanation = q.getString("explanation"),
            level = q.getString("level"),
        )
    }
}

fun Question.isValid(): Boolean =
    question.isNotBlank() &&
        options.size == 4 &&
        options.map { it.trim().lowercase() }.distinct().size == 4 &&
        answer in 0..3

fun Question.shuffled(): Question {
    val order = options.indices.shuffled()
    return copy(options = order.map { options[it] }, answer = order.indexOf(answer))
}

/** Two wrong options to hide. */
fun Question.fiftyFifty(): Set<Int> =
    (options.indices - answer).shuffled().take(2).toSet()

/** A question the player says has a wrong answer. */
data class Report(val topic: String, val question: Question)
