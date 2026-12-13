package com.task.a31daysandroidai.domain.usecase.harness

import com.task.a31daysandroidai.data.models.Task
import com.task.a31daysandroidai.data.models.TASKS
import com.task.a31daysandroidai.data.repository.harness.FakeHarnessRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RunHarnessUseCaseTest {

    private val repository = FakeHarnessRepository()
    private val device get() = repository.engines.getValue("gemma.litertlm")
    private val cloud get() = repository.engines.getValue("cloud")
    private val task = Task("short", "Say hi")

    private fun TestScope.useCase(timeoutMs: Long = 60_000) =
        RunHarnessUseCase(repository, now = { testScheduler.currentTime }, timeoutMs = timeoutMs)

    @Test
    fun `measure times the first piece and the speed after it`() = runTest {
        val result = useCase().measure(device, task)

        assertEquals("Device · gemma (GPU)", result.engine)
        assertEquals("short", result.task)
        assertEquals(100L, result.ttftMs)
        assertEquals(200L, result.totalMs)
        // 18 characters after the first piece ≈ 4.5 tokens in 0.1 s.
        assertEquals(45.0, result.tokensPerSecond!!, 0.001)
        assertEquals(6, result.outTokens)
        assertNull(result.error)
        assertEquals(1, result.thermal)
    }

    @Test
    fun `a single piece has no speed`() = runTest {
        device.pieces = listOf("{\"name\":\"Priya\"}")
        val result = useCase().measure(device, task)
        assertEquals(100L, result.ttftMs)
        assertNull(result.tokensPerSecond)
    }

    @Test
    fun `a timeout becomes a result`() = runTest {
        device.pieceDelayMs = 40_000
        val result = useCase(timeoutMs = 60_000).measure(device, task)
        assertEquals("timeout", result.error)
        assertEquals(40_000L, result.ttftMs)
        assertEquals(60_000L, result.totalMs)
    }

    @Test
    fun `an error becomes a result`() = runTest {
        device.pieces = emptyList()
        device.failWith = IOException("offline")
        val result = useCase().measure(device, task)
        assertEquals("IOException", result.error)
        assertNull(result.ttftMs)
        assertNull(result.tokensPerSecond)
        assertEquals(0, result.outTokens)
    }

    @Test
    fun `a stopped harness stays stopped and still closes the engine`() = runTest {
        val gate = CompletableDeferred<Unit>()
        device.gate = gate
        val harness = async { useCase()(repository.choices, runs = 5) }
        runCurrent()
        testScheduler.advanceTimeBy(1_000)

        harness.cancel()
        runCurrent()

        assertTrue(harness.isCancelled)
        assertEquals(1, device.closes)
        assertEquals(0, cloud.prepares)
    }

    @Test
    fun `cancellation inside generate is rethrown, not recorded`() = runTest {
        device.pieces = emptyList()
        device.failWith = CancellationException("stopped")
        val outcome = runCatching { useCase().measure(device, task) }
        assertTrue(outcome.exceptionOrNull() is CancellationException)
    }

    @Test
    fun `each engine is prepared once, warmed up per task and closed before the next`() = runTest {
        val progress = mutableListOf<String>()

        val reports = useCase()(repository.choices, runs = 3, onProgress = progress::add)

        assertEquals(listOf("Device · gemma (GPU)", "Cloud · gemini"), reports.map { it.engine })
        assertEquals(listOf(500L, 0L), reports.map { it.prepareMs })
        // One warm-up and three measured runs per task; only the measured ones are kept.
        assertEquals(TASKS.size * 3, reports[0].runs.size)
        assertEquals(TASKS.size * 4, device.prompts.size)
        assertEquals(TASKS.map { it.name }, reports[0].runs.map { it.task }.distinct())
        assertEquals(listOf(1, 1), listOf(device.closes, cloud.closes))
        assertEquals("Device · gemma (GPU) · loading", progress.first())
        assertTrue("Device · gemma (GPU) · short · warm-up" in progress)
        assertEquals("Cloud · gemini · json · run 3 of 3", progress.last())
    }

    @Test
    fun `an engine that won't prepare is reported and the next one still runs`() = runTest {
        device.prepareError = IllegalStateException("Out of memory")

        val reports = useCase()(repository.choices, runs = 3)

        assertEquals("IllegalStateException", reports[0].error)
        assertTrue(reports[0].runs.isEmpty())
        assertEquals(1, device.closes)
        assertEquals(TASKS.size * 3, reports[1].runs.size)
    }

    @Test
    fun `lists the repository's engines`() = runTest {
        assertEquals(repository.choices, ListEnginesUseCase(repository)())
    }

}
