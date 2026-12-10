package com.task.a31daysandroidai.data.models

import java.io.File

/** The model file Day 10 expects; on Day 12 an in-app download replaces the adb push. */
const val LOCAL_MODEL_FILE_NAME = "gemma.litertlm"

/** A model that's in memory and ready to chat. */
data class LoadedModel(val name: String, val backend: String, val loadMs: Long)

/** Time to first token, and decode speed estimated as characters ÷ 4 per second after it. */
data class ReplyStats(val firstTokenMs: Long, val tokensPerSecond: Double)

/** There's no model file yet; copy one over USB with [adbCommand]. */
class ModelMissingException(val file: File) : Exception("No model at ${file.path}") {
    val adbCommand: String get() = "adb push ${file.name} ${file.parent}/"
}

/** Neither the GPU nor the CPU could load the model. [cause] is the last failure. */
class ModelLoadException(cause: Throwable?) : Exception("The model didn't load on the GPU or the CPU", cause) {
    /** True when the phone ran out of memory, so a smaller model is the fix. */
    val outOfMemory: Boolean
        get() = generateSequence(cause) { it.cause }.any {
            it is OutOfMemoryError || it.message.orEmpty().contains("memory", ignoreCase = true)
        }
}

/** One message of the history a new conversation starts from. */
data class ChatTurn(val fromUser: Boolean, val text: String)

/** How a compacted chat's summary is handed to the model as its first message. */
const val SUMMARY_PREFIX = "Summary of our conversation so far: "

/** A compacted chat: the model's summary, and how many of the latest turns were kept word for word. */
data class CompactedChat(val summary: String, val keptTurns: Int)

/** The message doesn't fit: [usedTokens] already in the chat + [inputTokens] ≥ [maxTokens]. */
class ContextFullException(
    val usedTokens: Int,
    val inputTokens: Int,
    val maxTokens: Int,
    cause: Throwable? = null,
) : Exception("$usedTokens tokens in the context + $inputTokens input tokens >= $maxTokens max number of tokens", cause) {
    /** Even an empty chat can't hold this message and leave room for a reply, so only a shorter one helps. */
    val messageTooLong: Boolean get() = inputTokens + MIN_REPLY_TOKENS > maxTokens

    private companion object {
        const val MIN_REPLY_TOKENS = 512
    }
}
