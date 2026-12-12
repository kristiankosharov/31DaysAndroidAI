package com.task.a31daysandroidai.data.error

import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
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

    @Test
    fun `every error type maps to the right message`() {
        assertEquals(Temporary(OFFLINE_MESSAGE), IOException().toUiError())
        assertEquals(Temporary(OFFLINE_MESSAGE), RuntimeException(IOException()).toUiError())
        assertTrue(firebaseError<QuotaExceededException>().toUiError().retry)
        assertEquals("The AI is busy. Trying again…", firebaseError<ServerException>().toUiError().message)
        val timeout = RequestTimeoutException::class.java
            .getConstructor(String::class.java, Throwable::class.java, List::class.java)
            .newInstance("t", null, emptyList<Any>())
        assertEquals("This is taking too long. Check your internet.", timeout.toUiError().message)
        assertEquals(Permanent("The app isn't set up correctly. Please update it."), firebaseError<InvalidAPIKeyException>().toUiError())
        assertEquals(Permanent("The app isn't set up correctly. Please update it."), firebaseError<ServiceDisabledException>().toUiError())
        assertEquals(Permanent("Something went wrong. Tap Retry."), IllegalStateException().toUiError())
    }

    @Test
    fun `withRetry gives up after the last try`() = runTest {
        var calls = 0
        val error = runCatching { withRetry(times = 2) { calls++; throw IOException("down") } }.exceptionOrNull()
        assertTrue(error is IOException)
        assertEquals(2, calls)
    }

    @Test
    fun `safeCall runs the block when online`() = runTest {
        assertEquals("ok", safeCall { "ok" })
    }

    @Test
    fun `offline is a temporary network error`() {
        assertEquals(Temporary(OFFLINE_MESSAGE), OfflineException().toUiError())
    }

    @Test
    fun `stream gives up after the last try`() = runTest {
        var opens = 0
        val error = runCatching { safeStream(times = 2) { opens++; flow<String> { throw IOException("down") } }.toList() }
            .exceptionOrNull()
        assertTrue(error is IOException)
        assertEquals(2, opens)
    }
}

/** Firebase's exception constructors are Kotlin-internal but public in bytecode. */
private inline fun <reified T : Throwable> firebaseError(): T =
    T::class.java.getConstructor(String::class.java, Throwable::class.java).newInstance("test", null)
