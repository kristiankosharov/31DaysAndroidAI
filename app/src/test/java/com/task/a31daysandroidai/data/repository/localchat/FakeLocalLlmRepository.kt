package com.task.a31daysandroidai.data.repository.localchat

import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.ModelFiles
import com.task.a31daysandroidai.data.models.SamplingSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File

/**
 * Loads [model] or throws [loadError] (or [loadErrors] per file name). Each reply throws [failOnce]
 * (then clears it) before any piece, or emits [answers] for that text if set, else [pieces];
 * then waits for [gate] if set, then fails with [failWith] if set.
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
    /** The sampling and instruction of every newChat call, in order. */
    val chatSettings = mutableListOf<Pair<SamplingSettings, String>>()

    // Day 11: model files, per-question answers, per-file load failures, memory readings.
    var folder = File("/data/files")
    var files: List<ModelFile> = emptyList()
    var answers: Map<String, String> = emptyMap()
    var loadErrors: Map<String, Throwable> = emptyMap()
    /** Each call takes the next value; the last one repeats. */
    var memoryReadings = ArrayDeque(listOf(100, 700))
    val loadedFiles = mutableListOf<File?>()

    override suspend fun load(file: File?): LoadedModel {
        loads++
        loadedFiles += file
        loadError?.let { throw it }
        file?.let { loadErrors[it.name] }?.let { throw it }
        return model
    }

    override suspend fun modelFiles() = ModelFiles(folder, files)

    override fun newChat(history: List<ChatTurn>, sampling: SamplingSettings, instruction: String) {
        newChats += history
        chatSettings += sampling to instruction
    }

    override fun send(text: String): Flow<String> = flow {
        sent += text
        failOnce?.let { failOnce = null; throw it }
        val answer = answers[text]
        if (answer != null) emit(answer) else pieces.forEach { emit(it) }
        gate?.await()
        failWith?.let { throw it }
    }

    override suspend fun summarize(transcript: String): String {
        transcripts += transcript
        summarizeError?.let { throw it }
        return summary
    }

    override suspend fun memoryUsedMb(): Int =
        if (memoryReadings.size > 1) memoryReadings.removeFirst() else memoryReadings.first()

    override fun close() { closes++ }
}
