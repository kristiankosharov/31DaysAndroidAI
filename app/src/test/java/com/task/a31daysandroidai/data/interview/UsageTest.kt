package com.task.a31daysandroidai.data.interview

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageTest {

    @Test
    fun `adds up tokens and prices them`() {
        val total = Usage(input = 1_000_000, output = 0) + Usage(input = 0, output = 1_000_000)

        assertEquals(Usage(1_000_000, 1_000_000), total)
        assertEquals(2_000_000, total.total)
        assertEquals(2.80, total.usd, 1e-9) // $0.30 in + $2.50 out per million
    }
}
