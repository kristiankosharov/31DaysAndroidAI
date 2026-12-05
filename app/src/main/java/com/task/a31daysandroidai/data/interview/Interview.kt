package com.task.a31daysandroidai.data.interview

import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.content

/** Questions per interview. The app counts the answers; the model never has to. */
const val TOTAL_QUESTIONS = 5

enum class Memory { FULL, LAST_3 }

class Interview(private val model: GenerativeModel) {
    private val history = mutableListOf<Content>()

    /** How many messages and replies the model has seen so far, for the logs. */
    val size: Int get() = history.size

    suspend fun ask(message: String, memory: Memory): GenerateContentResponse {
        val visible = when (memory) {
            Memory.FULL -> history.toList()
            Memory.LAST_3 -> history.takeLast(6) // 3 messages + 3 replies
        }
        return model.startChat(visible).sendMessage(message)
    }

    /** Adds [message] and the model's [reply] to the history. */
    fun remember(message: String, reply: String) {
        history += content("user") { text(message) }
        history += content("model") { text(reply) }
    }
}

data class Usage(val input: Int, val output: Int) {
    // gemini-3.5-flash-lite, paid tier, December 2026
    val usd get() = (input * 0.30 + output * 2.50) / 1_000_000
    val total get() = input + output

    operator fun plus(other: Usage) = Usage(input + other.input, output + other.output)
}

fun GenerateContentResponse.usage() = Usage(
    input = usageMetadata?.promptTokenCount ?: 0,
    output = (usageMetadata?.candidatesTokenCount ?: 0) +
        (usageMetadata?.thoughtsTokenCount ?: 0),
)
