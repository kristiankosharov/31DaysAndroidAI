package com.task.a31daysandroidai.data.repository

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.data.quiz.hintMaster
import com.task.a31daysandroidai.data.quiz.parseQuiz
import com.task.a31daysandroidai.data.quiz.quizMaster
import com.task.a31daysandroidai.data.quiz.quizSchema
import kotlinx.coroutines.CancellationException
import kotlin.time.TimeSource

class GeminiQuizRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    ai: FirebaseAI = Firebase.ai(backend = GenerativeBackend.googleAI()),
) : QuizRepository {

    /** Writes the questions as JSON in the shape of [quizSchema]. */
    private val quizModel: GenerativeModel = ai.generativeModel(
        modelName = MODEL_NAME,
        systemInstruction = content { text(quizMaster) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
        },
    )

    /** Same setup but plain text and no schema: it only writes one-line hints. */
    private val hintModel: GenerativeModel = ai.generativeModel(
        modelName = MODEL_NAME,
        systemInstruction = content { text(hintMaster) },
    )

    override suspend fun generateQuestions(topic: String): List<Question> {
        val json = call("Quiz", quizModel, "Topic: $topic")
        return runCatching { parseQuiz(json) }
            .onFailure { AiLog.step("Quiz", "Reply was not valid quiz JSON: ${it.message}") }
            .getOrDefault(emptyList())
    }

    override suspend fun hint(question: Question): String {
        val prompt = """
            Question: ${question.question}
            Options: ${question.options.joinToString(" | ")}
            Correct answer: ${question.correctOption}
        """.trimIndent()
        return call("Quiz/Hint", hintModel, prompt)
    }

    private suspend fun call(source: String, model: GenerativeModel, prompt: String): String {
        AiLog.request(source, prompt)
        val start = TimeSource.Monotonic.markNow()
        val text = try {
            model.generateContent(prompt).text?.trim().orEmpty()
        } catch (e: CancellationException) {
            AiLog.cancelled(source, "")
            throw e
        } catch (e: Exception) {
            AiLog.error(source, e)
            throw e
        }
        AiLog.response(source, text, start.elapsedNow().inWholeMilliseconds)
        return text
    }

    private companion object {
        const val MODEL_NAME = "gemini-3.5-flash-lite"
    }
}
