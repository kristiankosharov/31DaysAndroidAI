package com.task.a31daysandroidai.data.logging

import android.util.Log
import com.task.a31daysandroidai.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlin.time.TimeSource

/**
 * Logcat logging for prompts and model replies. Filter with tag "AiLog".
 * Debug builds only: user input and replies must not end up in release logs.
 */
object AiLog {
    private const val TAG = "AiLog"
    private const val MAX_LINE = 3500 // Logcat truncates entries around 4 KB.

    fun request(source: String, prompt: String) = log(Log.DEBUG, "[$source] ▶ USER INPUT (${prompt.length} chars)\n$prompt")

    fun response(source: String, reply: String, millis: Long) =
        log(Log.DEBUG, "[$source] ◀ MODEL RESPONSE (${reply.length} chars, ${millis} ms)\n$reply")

    fun cancelled(source: String, partial: String) =
        log(Log.WARN, "[$source] ■ CANCELLED after ${partial.length} chars\n$partial")

    /** A milestone in a flow, e.g. "interview started" or "scorecard parsed". */
    fun step(source: String, message: String) = log(Log.INFO, "[$source] • $message")

    fun error(source: String, error: Throwable) {
        if (BuildConfig.DEBUG) Log.e(TAG, "[$source] ✖ ERROR: ${error.message}", error)
    }

    private fun log(priority: Int, message: String) {
        if (!BuildConfig.DEBUG) return
        message.chunked(MAX_LINE).forEach { Log.println(priority, TAG, it) }
    }
}

/** Logs [prompt] when collection starts, then the whole reply (not each chunk) when the stream ends. */
fun Flow<String>.logged(source: String, prompt: String): Flow<String> {
    val reply = StringBuilder()
    var start = TimeSource.Monotonic.markNow()
    return onStart {
        reply.clear()
        start = TimeSource.Monotonic.markNow()
        AiLog.request(source, prompt)
    }
        .onEach { reply.append(it) }
        .onCompletion { cause ->
            when (cause) {
                null -> AiLog.response(source, reply.toString(), start.elapsedNow().inWholeMilliseconds)
                is CancellationException -> AiLog.cancelled(source, reply.toString())
                else -> AiLog.error(source, cause)
            }
        }
}
