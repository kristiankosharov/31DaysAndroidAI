package com.task.a31daysandroidai.data.error

import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

sealed interface AiError {
    val message: String
    val retry: Boolean
}
data class Temporary(override val message: String) : AiError { override val retry = true }
data class Permanent(override val message: String) : AiError { override val retry = false }

const val OFFLINE_MESSAGE = "No internet. Connect and tap Retry."

fun Throwable.toUiError(): AiError = when {
    this is CloudOffException -> Permanent(message.orEmpty())
    this is java.io.IOException || cause is java.io.IOException -> Temporary(OFFLINE_MESSAGE)
    this is QuotaExceededException -> Temporary("Too many people are using this right now. Trying again…")
    this is ServerException -> Temporary("The AI is busy. Trying again…")
    this is RequestTimeoutException -> Temporary("This is taking too long. Check your internet.")
    this is PromptBlockedException -> Permanent("That request was blocked. Try different words.")
    this is ResponseStoppedException -> Permanent("The AI stopped before finishing. Try again.")
    this is InvalidAPIKeyException || this is ServiceDisabledException ->
        Permanent("The app isn't set up correctly. Please update it.")
    else -> Permanent("Something went wrong. Tap Retry.")
}

/** Retries temporary errors with exponential backoff and jitter: 1 s, 2 s, … */
suspend fun <T> withRetry(times: Int = 3, block: suspend () -> T): T {
    var wait = 1_000L
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Throwable) {
            if (e is CancellationException || !e.toUiError().retry) throw e
            delay((wait + Random.nextLong(250)).milliseconds)
            wait *= 2
        }
    }
    return block()
}

/** Thrown before a request when the phone has no network, so the model is never called. */
class OfflineException : java.io.IOException("Offline")

fun ensureOnline() {
    if (!Connectivity.isOnline) throw OfflineException()
}

/** One AI request: fails at once when the setting forbids the cloud or when offline, otherwise retried by [withRetry]. */
suspend fun <T> safeCall(block: suspend () -> T): T {
    CloudGate.ensureAllowed()
    ensureOnline()
    return withRetry(block = block)
}

/**
 * A streamed AI reply. Fails at once when the setting forbids the cloud or when offline. A temporary error is retried only while no text
 * has arrived yet: once the user has seen part of a reply, a retry would repeat or garble it.
 */
fun safeStream(times: Int = 3, open: () -> Flow<String>): Flow<String> = flow {
    CloudGate.ensureAllowed()
    ensureOnline()
    var wait = 1_000L
    var attempt = 1
    while (true) {
        var gotText = false
        try {
            open().collect {
                gotText = true // set before emit, so errors from downstream are never retried
                emit(it)
            }
            return@flow
        } catch (e: Throwable) {
            if (e is CancellationException || gotText || attempt >= times || !e.toUiError().retry) throw e
            delay(wait + Random.nextLong(250))
            wait *= 2
            attempt++
        }
    }
}
