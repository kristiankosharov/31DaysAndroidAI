package com.task.a31daysandroidai.data.repository.localchat

import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.LoadedModel
import kotlinx.coroutines.flow.Flow

/** A language model that runs on the phone: nothing leaves it, so it works in airplane mode. */
interface LocalLlmRepository {
    /** Loads the model once; later calls return the model that's already in memory. */
    suspend fun load(): LoadedModel

    /** Starts a new conversation that already contains [history]. The model stays loaded. */
    fun newChat(history: List<ChatTurn> = emptyList())

    /**
     * Streams the reply, piece by piece. Stopping collection stops the generation.
     * Throws [com.task.a31daysandroidai.data.models.ContextFullException] when the message doesn't fit.
     */
    fun send(text: String): Flow<String>

    /**
     * Summarises [transcript] in a throwaway conversation. It ends the current chat first,
     * so only one conversation holds memory at a time: call [newChat] afterwards.
     */
    suspend fun summarize(transcript: String): String

    /** Frees the model's memory; [load] can bring it back. */
    fun close()
}
