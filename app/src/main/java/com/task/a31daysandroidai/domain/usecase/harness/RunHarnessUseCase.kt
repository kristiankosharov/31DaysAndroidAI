package com.task.a31daysandroidai.domain.usecase.harness

import android.os.SystemClock
import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.EngineReport
import com.task.a31daysandroidai.data.models.HARNESS_TIMEOUT_MS
import com.task.a31daysandroidai.data.models.RunResult
import com.task.a31daysandroidai.data.models.TASKS
import com.task.a31daysandroidai.data.models.Task
import com.task.a31daysandroidai.data.repository.harness.HarnessRepository
import com.task.a31daysandroidai.data.repository.harness.InferenceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Times every task on every engine, one engine at a time: prepare it once (the cold start), then per task one
 * warm-up run that's thrown away and [runs] measured runs, then close it before the next engine starts.
 * The clock is elapsedRealtime, which never jumps when the phone's time changes.
 */
class RunHarnessUseCase(
    private val repository: HarnessRepository,
    private val now: () -> Long = SystemClock::elapsedRealtime,
    private val timeoutMs: Long = HARNESS_TIMEOUT_MS,
) {
    suspend operator fun invoke(
        choices: List<EngineChoice>,
        runs: Int = 5,
        tasks: List<Task> = TASKS,
        onProgress: (String) -> Unit = {},
    ): List<EngineReport> = choices.map { choice ->
        val engine = repository.engine(choice)
        val prepareStart = now()
        try {
            onProgress("${engine.name} · loading")
            try {
                engine.prepare()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A model that won't load becomes a row with an error; the other engines still run.
                return@map EngineReport(engine.name, now() - prepareStart, emptyList(), error = e.javaClass.simpleName)
            }
            val prepareMs = now() - prepareStart
            val results = mutableListOf<RunResult>()
            for (task in tasks) {
                onProgress("${engine.name} · ${task.name} · warm-up")
                measure(engine, task) // thrown away: the first run pays for caches and connections
                repeat(runs) { i ->
                    onProgress("${engine.name} · ${task.name} · run ${i + 1} of $runs")
                    results += measure(engine, task)
                }
            }
            EngineReport(engine.name, prepareMs, results)
        } finally {
            engine.close()
        }
    }

    /**
     * One run. Speed skips the first piece, because the cloud's first piece can hold many tokens.
     * A timeout or an error becomes a result; a cancelled harness stays cancelled.
     */
    internal suspend fun measure(engine: InferenceEngine, task: Task): RunResult {
        val start = now()
        var first: Long? = null
        var chars = 0
        var firstChars = 0
        val error = try {
            withTimeout(timeoutMs) {
                engine.generate(task.prompt).collect { piece ->
                    if (first == null) {
                        first = now()
                        firstChars = piece.length
                    }
                    chars += piece.length
                }
            }
            null
        } catch (e: TimeoutCancellationException) {
            "timeout" // before CancellationException: it's a subclass
        } catch (e: CancellationException) {
            throw e // the harness was stopped: don't record it
        } catch (e: Exception) {
            e.javaClass.simpleName
        }
        val end = now()
        val firstAt = first
        val decodeSeconds = (end - (firstAt ?: end)).coerceAtLeast(1) / 1000.0
        val decodedChars = chars - firstChars
        return RunResult(
            engine = engine.name,
            task = task.name,
            ttftMs = firstAt?.let { it - start },
            totalMs = end - start,
            tokensPerSecond = if (firstAt != null && decodedChars > 0) (decodedChars / 4.0) / decodeSeconds else null,
            outTokens = chars / 4,
            error = error,
            thermal = repository.thermalStatus(),
        )
    }
}
