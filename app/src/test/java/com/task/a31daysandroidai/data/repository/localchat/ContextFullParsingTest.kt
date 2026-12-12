package com.task.a31daysandroidai.data.repository.localchat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextFullParsingTest {

    @Test
    fun `reads the token counts from LiteRT-LM's message`() {
        val e = RuntimeException("Error: 2752 tokens in the context + 1401 input tokens >= 4096 max number of tokens.")

        val full = e.asContextFull()!!

        assertEquals(2752, full.usedTokens)
        assertEquals(1401, full.inputTokens)
        assertEquals(4096, full.maxTokens)
        assertEquals(e, full.cause)
    }

    @Test
    fun `finds the message in a cause`() {
        val inner = IllegalStateException("10 tokens in the context + 4000 input tokens >= 4096 max number of tokens")
        val full = RuntimeException("wrapped", inner).asContextFull()!!

        assertEquals(4000, full.inputTokens)
        assertTrue(full.messageTooLong)
    }

    @Test
    fun `other errors are not a full context`() {
        assertNull(RuntimeException("GPU lost").asContextFull())
        assertNull(RuntimeException().asContextFull())
    }
}
