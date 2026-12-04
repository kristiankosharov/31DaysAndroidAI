package com.task.a31daysandroidai.data.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoastParserTest {

    @Test
    fun parsesSingleLineFormat() {
        val roast = parseRoast(
            """
            Roast: Three !! in one line. That's a trust exercise.
            Fix: val name = user?.profile?.name ?: "Guest"
            Score: 2/10
            """.trimIndent(),
        )
        assertEquals(
            Roast("Three !! in one line. That's a trust exercise.", "val name = user?.profile?.name ?: \"Guest\"", 2),
            roast,
        )
    }

    @Test
    fun keepsMultiLineFixAndDropsFences() {
        val roast = parseRoast(
            """
            **Roast:** Thread.sleep on the main thread. ANR speedrun.
            **Fix:**
            ```kotlin
            viewModelScope.launch {
                val users = repo.load()
            }
            ```
            **Score:** 1/10
            """.trimIndent(),
        )!!
        assertEquals("viewModelScope.launch {\n    val users = repo.load()\n}", roast.fix)
        assertEquals("Thread.sleep on the main thread. ANR speedrun.", roast.roast)
        assertEquals(1, roast.score)
    }

    @Test
    fun clampsScore() {
        assertEquals(10, parseRoast("Roast: fine.\nFix: nothing\nScore: 11/10")!!.score)
    }

    @Test
    fun missingLabelReturnsNull() {
        assertNull(parseRoast("Roast: lol\nScore: 3/10"))
        assertNull(parseRoast("Roast: lol\nFix: x\nScore: none"))
        assertNull(parseRoast("Paste some code, I can't roast your feelings."))
    }
}
