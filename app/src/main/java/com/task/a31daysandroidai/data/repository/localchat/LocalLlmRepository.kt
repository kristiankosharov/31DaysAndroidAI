package com.task.a31daysandroidai.data.repository.localchat

import com.task.a31daysandroidai.data.models.CHAT_INSTRUCTION
import com.task.a31daysandroidai.data.models.CHAT_SAMPLING
import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ModelFiles
import com.task.a31daysandroidai.data.models.SamplingSettings
import kotlinx.coroutines.flow.Flow
import java.io.File

/** A language model that runs on the phone: nothing leaves it, so it works in airplane mode. */
interface LocalLlmRepository {
    /**
     * Loads [file]. null = the model already in memory, or else gemma3-1b-it-int4.litertlm (Day 12's download, else
     * Day 10's adb push). Loading the model that's already in memory returns it;
     * loading another one frees the current one first, so two models are never in memory together.
     */
    suspend fun load(file: File? = null): LoadedModel

    /** The .litertlm files in the app's folder, smallest first. Main-safe. */
    suspend fun modelFiles(): ModelFiles

    /** Starts a new conversation that already contains [history]. The model stays loaded. */
    fun newChat(
        history: List<ChatTurn> = emptyList(),
        sampling: SamplingSettings = CHAT_SAMPLING,
        instruction: String = CHAT_INSTRUCTION,
    )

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

    /** The app's memory use (total PSS) in MB, to see how much a model adds. */
    suspend fun memoryUsedMb(): Int

    /** Frees the model's memory; [load] can bring it back. */
    fun close()
}
