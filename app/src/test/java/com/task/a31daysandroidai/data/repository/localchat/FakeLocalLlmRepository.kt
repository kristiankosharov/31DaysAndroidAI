package com.task.a31daysandroidai.data.repository.localchat

import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.LoadedModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Loads [model] or throws [loadError]. Each reply throws [failOnce] (then clears it) before any piece,
 * or emits [pieces], waits for [gate] if set, then fails with [failWith] if set.
 */
class FakeLocalLlmRepository(
    var model: LoadedModel = LoadedModel("Gemma", "GPU", 3_420),
    var loadError: Throwable? = null,
    var pieces: List<String> = listOf("Hello", " there"),
    var failWith: Exception? = null,
    var summary: String = "They talked about Compose.",
    var summarizeError: Exception? = null,
) : LocalLlmRepository {
    var loads = 0
    var closes = 0
    var failOnce: Exception? = null
    var gate: CompletableDeferred<Unit>? = null
    val sent = mutableListOf<String>()
    val transcripts = mutableListOf<String>()
    /** The history of every newChat call, in order. */
    val newChats = mutableListOf<List<ChatTurn>>()

    override suspend fun load(): LoadedModel {
        loads++
        loadError?.let { throw it }
        return model
    }

    override fun newChat(history: List<ChatTurn>) { newChats += history }

    override fun send(text: String): Flow<String> = flow {
        sent += text
        failOnce?.let { failOnce = null; throw it }
        pieces.forEach { emit(it) }
        gate?.await()
        failWith?.let { throw it }
    }

    override suspend fun summarize(transcript: String): String {
        transcripts += transcript
        summarizeError?.let { throw it }
        return summary
    }

    override fun close() { closes++ }
}
