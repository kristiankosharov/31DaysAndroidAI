package com.task.a31daysandroidai.data.models

/** Below this many characters there is nothing worth summarising. */
const val MIN_SUMMARY_CHARS = 400

/** Gemini Nano's input limit is about 4,000 tokens; above this the text goes to the cloud. */
const val ON_DEVICE_TOKEN_LIMIT = 3_500

/** A rough English estimate: one token is about four characters. */
fun estimateTokens(text: String) = text.length / 4

/** Where Gemini Nano is on this phone, from first check to ready. */
sealed interface NanoState {
    data object Checking : NanoState
    data class Downloading(val progress: Float) : NanoState
    data object Ready : NanoState
    data object Unavailable : NanoState
}

/** Which engine should answer, decided before any call. */
sealed interface Route {
    data object OnDevice : Route
    data class Cloud(val why: String) : Route
    data class Blocked(val why: String) : Route
}

/** One step of a streamed summary: which engine is answering, a piece of text, or "start over". */
sealed interface SummaryPart {
    data class Source(val label: String, val onDevice: Boolean) : SummaryPart
    data class Piece(val text: String) : SummaryPart
    /** Nano failed halfway: throw away what it wrote before the cloud starts. */
    data object Reset : SummaryPart
}

/**
 * Gemini Nano failed. [fallbackReason] says why, for the cloud label; it is null when the text
 * must not be sent away (e.g. the app was in the background), so the user simply tries again.
 */
class NanoException(
    val fallbackReason: String?,
    cause: Throwable? = null,
) : Exception(fallbackReason ?: "Gemini Nano paused", cause)
