package com.task.a31daysandroidai.domain.usecase.bench

import com.task.a31daysandroidai.data.models.BENCH_INSTRUCTION
import com.task.a31daysandroidai.data.models.BenchStep
import com.task.a31daysandroidai.data.models.GREEDY_SAMPLING
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.PROBES
import com.task.a31daysandroidai.data.models.SPEED_PROMPT
import com.task.a31daysandroidai.data.repository.localchat.FakeLocalLlmRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class BenchModelUseCaseTest {

    private val repository = FakeLocalLlmRepository(model = LoadedModel("Gemma", "GPU", 2_500)).apply {
        // Right answers for every probe except spelling backwards.
        answers = PROBES.associate { it.question to it.mustContain.joinToString(" ") } +
            (PROBES.last().question to "dniordA")
        memoryReadings = ArrayDeque(listOf(150, 830))
    }
    private val model = ModelFile(File("/data/files/gemma3-1b-it-int4.litertlm"), sizeMb = 584)

    @Test
    fun `measures memory, scores probes, keeps the middle speed, then frees the model`() = runTest {
        // Three speed runs of "Hello there" (11 chars ≈ 2.75 tokens): 1 s, 0.25 s and 0.5 s of decoding.
        val times = ArrayDeque(listOf(10L, 10L, 1_010L, 10L, 10L, 260L, 10L, 10L, 510L))
        val steps = mutableListOf<BenchStep>()

        val bench = BenchModelUseCase(repository) { times.removeFirst() }(model) { steps += it }

        assertEquals("gemma3-1b-it-int4.litertlm", bench.name)
        assertEquals(584L, bench.fileMb)
        assertEquals(680, bench.ramMb)
        assertEquals(2_500L, bench.loadMs)
        assertEquals("GPU", bench.backend)
        assertEquals(7, bench.passed)
        assertEquals(8, bench.total)
        assertFalse(bench.probes.last().passed)
        assertEquals("dniordA", bench.probes.last().answer)
        assertEquals(5.5, bench.tokensPerSecond, 0.001) // speeds 2.75, 11, 5.5 → middle is 5.5

        assertEquals(listOf(model.file), repository.loadedFiles)
        assertEquals(PROBES.map { it.question } + List(3) { SPEED_PROMPT }, repository.sent)
        // A fresh greedy chat before every probe and every speed run.
        assertEquals(List(11) { GREEDY_SAMPLING to BENCH_INSTRUCTION }, repository.chatSettings)
        assertEquals(1, repository.closes)
        assertEquals(BenchStep.Loading, steps.first())
        assertTrue(BenchStep.Probing(3, 8) in steps)
        assertEquals(BenchStep.Timing(3, 3), steps.last())
    }

    @Test
    fun `a model that fails to load is still closed`() = runTest {
        repository.loadError = ModelLoadException(OutOfMemoryError())
        try {
            BenchModelUseCase(repository) { 0L }(model)
            fail("Expected ModelLoadException")
        } catch (e: ModelLoadException) {
            assertTrue(e.outOfMemory)
        }
        assertEquals(1, repository.closes)
        assertTrue(repository.sent.isEmpty())
    }
}
