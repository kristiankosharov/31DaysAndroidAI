package com.task.a31daysandroidai.data.repository.router

import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.harness.FakeEngine
import com.task.a31daysandroidai.data.router.Decision
import com.task.a31daysandroidai.data.router.Kind
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RouterRepositoriesTest {

    @get:Rule val folder = TemporaryFolder()

    private fun decision(ms: Long) = Decision(Kind.SHORT, "CLOUD", "why", false, ms)

    @Test fun `the log keeps the last 50 decisions, oldest first`() {
        val log = InMemoryRouteLogRepository()
        repeat(60) { log.add(decision(it.toLong())) }
        assertEquals(50, log.decisions.value.size)
        assertEquals(10L, log.decisions.value.first().totalMs)
        assertEquals(59L, log.decisions.value.last().totalMs)
    }

    @Test fun `device is ready only once prepared and while the file exists`() = runTest {
        val file = folder.newFile("gemma.litertlm")
        val device = FakeEngine("Device · gemma (GPU)", Where.DEVICE)
        val engines = DefaultRouterEngineRepository(device, FakeEngine("Cloud", Where.CLOUD), file, backgroundScope)
        assertFalse(engines.deviceReady)

        assertEquals("Device · gemma (GPU)", engines.prepareDevice())
        assertTrue(engines.deviceReady)

        file.delete()
        assertFalse(engines.deviceReady)
    }

    @Test fun `prepare runs once, and close waits for a load in progress`() = runTest {
        val file = folder.newFile("gemma.litertlm")
        val device = FakeEngine("Device", Where.DEVICE, prepareDelayMs = 1_000)
        val engines = DefaultRouterEngineRepository(device, FakeEngine("Cloud", Where.CLOUD), file, this)

        launch { engines.prepareDevice() }
        testScheduler.advanceTimeBy(10)
        engines.closeDevice()
        testScheduler.runCurrent()
        assertEquals(0, device.closes) // still loading
        advanceUntilIdle()
        assertEquals(1, device.closes)
        assertFalse(engines.deviceReady)

        engines.prepareDevice()
        engines.prepareDevice()
        assertEquals(2, device.prepares)
    }
}
