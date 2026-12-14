package com.task.a31daysandroidai.ui.challenges

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeTest {

    @Test
    fun `days are unique and in order`() {
        val days = Challenge.entries.map { it.day }
        assertEquals(days.sorted(), days)
        assertEquals(days.size, days.toSet().size)
    }

    @Test
    fun `every challenge has a title and a description`() {
        Challenge.entries.forEach {
            assertTrue(it.name, it.title.isNotBlank())
            assertTrue(it.name, it.description.isNotBlank())
        }
    }

    @Test
    fun `every screen is opened by at least one challenge`() {
        assertEquals(ChallengeScreen.entries.toSet(), Challenge.entries.map { it.screen }.toSet())
    }

    @Test
    fun `day 12 opens the model setup`() {
        assertEquals(ChallengeScreen.MODEL_SETUP, Challenge.entries.first { it.day == 12 }.screen)
    }

    @Test
    fun `day 13 opens the harness`() {
        assertEquals(ChallengeScreen.HARNESS, Challenge.entries.first { it.day == 13 }.screen)
    }

    @Test
    fun `day 14 opens the router`() {
        assertEquals(ChallengeScreen.ROUTER, Challenge.entries.first { it.day == 14 }.screen)
    }
}
