package com.task.a31daysandroidai.data.repository.harness

import com.task.a31daysandroidai.data.models.Where
import kotlinx.coroutines.flow.Flow

/** Anything that turns a prompt into an answer. The harness (and tomorrow's router) only knows this. */
interface InferenceEngine {
    val name: String
    val where: Where

    /** Loads a model, opens a connection…; the harness times it as the cold start. */
    suspend fun prepare()

    /** The answer, piece by piece. Stopping collection stops the generation. */
    fun generate(prompt: String): Flow<String>

    /** Frees what prepare() took. */
    fun close()
}
