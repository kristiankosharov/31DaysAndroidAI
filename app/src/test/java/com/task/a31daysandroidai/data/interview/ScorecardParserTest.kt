package com.task.a31daysandroidai.data.interview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScorecardParserTest {

    @Test
    fun `reads all four lines`() {
        val card = parseScorecard(
            """
            Score: 7/10
            Strongest: Answer 2, clear on stability.
            Weakest: Answer 4, vague on derivedStateOf.
            Study next: Snapshot state
            """.trimIndent(),
        )
        assertEquals(Scorecard(7, "Answer 2, clear on stability.", "Answer 4, vague on derivedStateOf.", "Snapshot state"), card)
    }

    @Test
    fun `tolerates markdown bold and clamps the score`() {
        val card = parseScorecard("**Score:** 12/10\n- **Strongest:** A1\n**Weakest:** A5\n**Study next:** Flows")
        assertEquals(10, card?.score)
        assertEquals("Flows", card?.studyNext)
    }

    @Test
    fun `missing label returns null`() {
        assertNull(parseScorecard("Score: 6/10\nStrongest: A1\nWeakest: A3"))
        assertNull(parseScorecard("What is a coroutine scope?"))
    }
}
