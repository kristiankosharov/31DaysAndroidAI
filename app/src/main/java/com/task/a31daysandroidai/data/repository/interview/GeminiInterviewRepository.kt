package com.task.a31daysandroidai.data.repository.interview

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.task.a31daysandroidai.data.interview.Interview
import com.task.a31daysandroidai.data.interview.Memory
import com.task.a31daysandroidai.data.interview.usage
import com.task.a31daysandroidai.data.error.safeCall
import com.task.a31daysandroidai.data.error.safeModel
import com.task.a31daysandroidai.data.logging.AiLog
import kotlinx.coroutines.CancellationException
import kotlin.time.TimeSource

class GeminiInterviewRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    private val ai: FirebaseAI = Firebase.ai(backend = GenerativeBackend.googleAI()),
) : InterviewRepository {

    private var interview: Interview? = null

    override val historySize: Int get() = interview?.size ?: 0

    override fun start(topic: String, level: String) {
        interview = Interview(modelFor(topic, level))
    }

    override suspend fun ask(message: String, memory: Memory): InterviewReply {
        val session = checkNotNull(interview) { "Start the interview first" }
        val source = "Interview/$memory"
        AiLog.request(source, message)
        val start = TimeSource.Monotonic.markNow()
        val response = try {
            safeCall { session.ask(message, memory) }
        } catch (e: CancellationException) {
            AiLog.cancelled(source, "")
            throw e
        } catch (e: Exception) {
            AiLog.error(source, e)
            throw e
        }
        val text = response.text?.trim().orEmpty()
        AiLog.response(source, text, start.elapsedNow().inWholeMilliseconds)
        check(text.isNotEmpty()) { "The model sent an empty reply" }

        val usage = response.usage()
        AiLog.step(source, "Usage: ${usage.input} in + ${usage.output} out = \$${"%.6f".format(usage.usd)}")
        return InterviewReply(text, usage)
    }

    override fun remember(message: String, reply: InterviewReply) {
        checkNotNull(interview) { "Start the interview first" }.remember(message, reply.text)
    }

    /** A model whose system instruction is the interviewer for this [topic] and [level]. */
    internal fun modelFor(topic: String, level: String): GenerativeModel =
        safeModel(systemInstruction = content { text(interviewer(topic, level)) }, ai = ai)

    internal companion object {
        fun interviewer(topic: String, level: String) = """
            You are a senior Android interviewer: calm, fair, hard to fool.
            Topic: $topic. Level: $level.
            Rules:
            - Ask one question at a time, under 40 words.
            - Build on my earlier answers. If one was vague or wrong, dig in.
            - Never give the answer or a score during the interview.
            - The app labels my answers, for example "Answer 2 of 5".
            - After "Answer 5 of 5", stop asking and write only this:
              Score: n/10
              Strongest: the answer number and why, in one line
              Weakest: the answer number and why, in one line
              Study next: one topic
            - Judge only the answers you can see. Name any that are missing.
        """.trimIndent()
    }
}
