package com.task.a31daysandroidai.domain.usecase.bench

import android.os.SystemClock
import com.task.a31daysandroidai.data.models.BENCH_INSTRUCTION
import com.task.a31daysandroidai.data.models.Bench
import com.task.a31daysandroidai.data.models.BenchStep
import com.task.a31daysandroidai.data.models.GREEDY_SAMPLING
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.PROBES
import com.task.a31daysandroidai.data.models.ProbeResult
import com.task.a31daysandroidai.data.models.SPEED_PROMPT
import com.task.a31daysandroidai.data.models.SPEED_RUNS
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository
import com.task.a31daysandroidai.domain.usecase.localchat.measure

/**
 * Benches one model: load it and measure the memory it added, run every probe in a fresh greedy chat,
 * run the speed prompt [SPEED_RUNS] times and keep the middle speed, then free the model.
 * It always frees the model, even on failure, so the next one has the memory to itself.
 */
class BenchModelUseCase(
    private val repository: LocalLlmRepository,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    suspend operator fun invoke(model: ModelFile, onStep: (BenchStep) -> Unit = {}): Bench {
        try {
            onStep(BenchStep.Loading)
            val before = repository.memoryUsedMb()
            val loaded = repository.load(model.file)
            val ramMb = repository.memoryUsedMb() - before

            val probes = PROBES.mapIndexed { index, probe ->
                onStep(BenchStep.Probing(index + 1, PROBES.size))
                freshGreedyChat()
                val answer = StringBuilder()
                repository.send(probe.question).collect { answer.append(it) }
                ProbeResult(probe, answer.toString().trim(), probe.passes(answer.toString()))
            }

            val speeds = List(SPEED_RUNS) { run ->
                onStep(BenchStep.Timing(run + 1, SPEED_RUNS))
                freshGreedyChat()
                repository.send(SPEED_PROMPT).measure(now) {}.tokensPerSecond
            }.sorted()

            return Bench(
                name = model.name,
                fileMb = model.sizeMb,
                loadMs = loaded.loadMs,
                ramMb = ramMb,
                probes = probes,
                tokensPerSecond = speeds[speeds.size / 2],
                backend = loaded.backend,
            )
        } finally {
            repository.close()
        }
    }

    private fun freshGreedyChat() = repository.newChat(sampling = GREEDY_SAMPLING, instruction = BENCH_INSTRUCTION)
}
