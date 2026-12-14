package com.task.a31daysandroidai.data.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.harness.FakeEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class AnswerTest {
    private val rules = RoutingRules()
    private val good = Conditions(
        deviceReady = true, online = true, metered = false,
        powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED,
    )
    private val device = FakeEngine("Device", Where.DEVICE, pieces = listOf("on ", "phone"), pieceDelayMs = 0)
    private val cloud = FakeEngine("Cloud", Where.CLOUD, pieces = listOf("in ", "cloud"), pieceDelayMs = 0)
    private val decisions = mutableListOf<Decision>()
    private var clock = 1_000L

    private suspend fun run(req: AiRequest, c: Conditions = good) =
        answer(req, c, rules, device, cloud, onDecision = { decisions += it }, now = { clock.also { clock += 250 } }).toList()

    @Test fun cloudAnswersAndIsLogged() = runTest {
        val events = run(AiRequest(Kind.SUMMARY, "hello"))
        assertEquals(
            listOf(
                Event.Source("Cloud · better in the cloud for this task"),
                Event.Piece("in "), Event.Piece("cloud"),
            ),
            events,
        )
        assertEquals(listOf(Decision(Kind.SUMMARY, "CLOUD", "better in the cloud for this task", false, 250)), decisions)
    }

    @Test fun offlineAnswersOnThePhone() = runTest {
        val events = run(AiRequest(Kind.SHORT, "hello"), good.copy(online = false))
        assertEquals(Event.Source("On this phone · offline"), events.first())
        assertEquals(listOf("hello"), device.prompts)
        assertTrue(cloud.prompts.isEmpty())
    }

    @Test fun blockedEmitsTheReasonAndLogsNothing() = runTest {
        val events = run(AiRequest(Kind.SHORT, "hello"), good.copy(online = false, deviceReady = false))
        assertEquals(listOf(Event.Blocked("The on-device model isn't downloaded yet, and the cloud isn't available.")), events)
        assertTrue(decisions.isEmpty())
    }

    @Test fun cloudFailureFallsBackToThePhone() = runTest {
        cloud.failWith = IOException("dropped")
        val events = run(AiRequest(Kind.SUMMARY, "hello"))
        assertEquals(
            listOf(
                Event.Source("Cloud · better in the cloud for this task"),
                Event.Piece("in "), Event.Piece("cloud"),
                Event.Reset,
                Event.Source("On this phone · cloud failed"),
                Event.Piece("on "), Event.Piece("phone"),
            ),
            events,
        )
        assertEquals(Decision(Kind.SUMMARY, "CLOUD", "better in the cloud for this task", true, 250), decisions.single())
    }

    @Test fun deviceFailureFallsBackToTheCloud() = runTest {
        device.failWith = IllegalStateException("Load the model first")
        val events = answer(
            AiRequest(Kind.SHORT, "hello"), good, rules.copy(deviceWins = setOf(Kind.SHORT)), device, cloud,
            onDecision = { decisions += it }, now = { 0 },
        ).toList()
        assertEquals(Event.Source("On this phone · faster here for this task"), events.first())
        assertEquals(Event.Reset, events[3])
        assertEquals(Event.Source("Cloud · on-device failed"), events[4])
        assertEquals(listOf(Event.Piece("in "), Event.Piece("cloud")), events.drop(5))
        assertEquals(Decision(Kind.SHORT, "DEVICE", "faster here for this task", true, 0), decisions.single())
    }

    @Test fun privateFailureDoesNotFallBackToTheCloud() = runTest {
        device.failWith = IllegalStateException("boom")
        try {
            run(AiRequest(Kind.SHORT, "secret", private = true))
            fail("expected the device's error")
        } catch (e: IllegalStateException) {
            assertEquals("boom", e.message)
        }
        assertTrue(cloud.prompts.isEmpty())
        assertTrue(decisions.isEmpty())
    }

    @Test fun tooLongCloudFailureDoesNotFallBackToThePhone() = runTest {
        cloud.failWith = IOException("dropped")
        val tooLong = "x".repeat((rules.deviceMaxInputTokens + 1) * 4)
        try {
            run(AiRequest(Kind.SUMMARY, tooLong))
            fail("expected the cloud's error")
        } catch (e: IOException) {
            assertEquals("dropped", e.message)
        }
        assertTrue(device.prompts.isEmpty())
    }

    @Test fun cancellationIsRethrownWithoutFallingBack() = runTest {
        cloud.failWith = CancellationException("left the screen")
        try {
            run(AiRequest(Kind.SUMMARY, "hello"))
            fail("expected cancellation")
        } catch (e: CancellationException) {
            assertEquals("left the screen", e.message)
        }
        assertTrue(device.prompts.isEmpty())
    }
}
