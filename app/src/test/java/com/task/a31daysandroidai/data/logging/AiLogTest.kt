package com.task.a31daysandroidai.data.logging

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// android.util.Log is a no-op in JVM tests (isReturnDefaultValues), so these check that logging never
// changes what flows through it, and that every branch runs without throwing.
class AiLogTest {

    @Test
    fun `logged passes every piece through unchanged`() = runTest {
        assertEquals(listOf("Hel", "lo"), flowOf("Hel", "lo").logged("Test", "Say hello").toList())
    }

    @Test
    fun `logged can be collected twice`() = runTest {
        val flow = flowOf("a", "b").logged("Test", "prompt")
        assertEquals(listOf("a", "b"), flow.toList())
        assertEquals(listOf("a", "b"), flow.toList())
    }

    @Test
    fun `logged lets a cancelled collection stop early`() = runTest {
        assertEquals("first", flowOf("first", "second").logged("Test", "prompt").first())
    }

    @Test
    fun `logged rethrows the stream's error`() = runTest {
        val error = runCatching {
            flow { emit("part"); error("boom") }.logged("Test", "prompt").toList()
        }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
    }

    @Test
    fun `direct calls handle long messages`() {
        AiLog.request("Test", "x".repeat(8_000)) // over two Logcat lines
        AiLog.response("Test", "reply", 12)
        AiLog.cancelled("Test", "partial")
        AiLog.step("Test", "a milestone")
        AiLog.error("Test", RuntimeException("boom"))
    }
}
