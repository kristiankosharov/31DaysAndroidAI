package com.task.a31daysandroidai.data.repository.harness

import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.Where
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits [pieces] with [pieceDelayMs] of (virtual) time before each, then throws [failWith] if set.
 * [prepareDelayMs] is the cold start; [prepareError] makes prepare() fail. Waits for [gate] before generating.
 */
class FakeEngine(
    override val name: String,
    override val where: Where = Where.DEVICE,
    var pieces: List<String> = listOf("Hello ", "there, how are you"),
    var pieceDelayMs: Long = 100,
    var prepareDelayMs: Long = 500,
    var prepareError: Exception? = null,
    var failWith: Exception? = null,
) : InferenceEngine {
    var prepares = 0
    var closes = 0
    var gate: CompletableDeferred<Unit>? = null
    val prompts = mutableListOf<String>()

    override suspend fun prepare() {
        prepares++
        delay(prepareDelayMs)
        prepareError?.let { throw it }
    }

    override fun generate(prompt: String): Flow<String> = flow {
        prompts += prompt
        gate?.await()
        pieces.forEach {
            delay(pieceDelayMs)
            emit(it)
        }
        failWith?.let { throw it }
    }

    override fun close() { closes++ }
}

/** Hands out [engines] by choice id; [thermal] is what every run records. */
class FakeHarnessRepository(
    val engines: MutableMap<String, FakeEngine> = mutableMapOf(
        "gemma.litertlm" to FakeEngine("Device · gemma (GPU)"),
        "cloud" to FakeEngine("Cloud · gemini", where = Where.CLOUD, prepareDelayMs = 0),
    ),
    var thermal: Int = 1,
) : HarnessRepository {
    var choices = listOf(
        EngineChoice("gemma.litertlm", "Device · gemma", Where.DEVICE),
        EngineChoice("cloud", "Cloud · gemini", Where.CLOUD),
    )

    override suspend fun choices() = choices

    override fun engine(choice: EngineChoice): InferenceEngine = engines.getValue(choice.id)

    override fun thermalStatus() = thermal
}
