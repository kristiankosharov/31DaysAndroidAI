package com.task.a31daysandroidai.data.error

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SafeTest {

    @Test
    fun `withRetry retries temporary errors then succeeds`() = runTest {
        var calls = 0
        val result = withRetry {
            calls++
            if (calls < 3) throw IOException("blip") else "ok"
        }
        assertEquals("ok", result)
        assertEquals(3, calls)
    }

    @Test
    fun `withRetry does not retry permanent errors`() = runTest {
        var calls = 0
        val error = runCatching { withRetry { calls++; error("bad") } }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        assertEquals(1, calls)
    }

    @Test
    fun `stream is retried while no text has arrived`() = runTest {
        var opens = 0
        val text = safeStream {
            opens++
            flow {
                if (opens == 1) throw IOException("blip")
                emit("Hello")
            }
        }.toList()
        assertEquals(listOf("Hello"), text)
        assertEquals(2, opens)
    }

    @Test
    fun `stream is not retried once text has arrived`() = runTest {
        var opens = 0
        val seen = mutableListOf<String>()
        val error = runCatching {
            safeStream {
                opens++
                flow {
                    emit("Part")
                    throw IOException("blip")
                }
            }.collect { seen += it }
        }.exceptionOrNull()
        assertTrue(error is IOException)
        assertEquals(listOf("Part"), seen)
        assertEquals(1, opens)
    }
}
