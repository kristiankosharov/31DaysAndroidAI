package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChooseRouteUseCaseTest {

    private val chooseRoute = ChooseRouteUseCase()
    private val article = "a".repeat(2_000) // 500 tokens
    private val tooLong = "a".repeat(14_004) // 3,501 tokens

    @Test
    fun `short text is blocked even with everything on`() {
        assertTrue(chooseRoute("a".repeat(399), nanoReady = true, cloudAllowed = true) is Route.Blocked)
    }

    @Test
    fun `fits on device when Nano is ready`() {
        assertEquals(Route.OnDevice, chooseRoute(article, nanoReady = true, cloudAllowed = false))
    }

    @Test
    fun `no Nano goes to the cloud with the reason`() {
        assertEquals(
            Route.Cloud("Gemini Nano isn't available on this phone"),
            chooseRoute(article, nanoReady = false, cloudAllowed = true),
        )
    }

    @Test
    fun `too long goes to the cloud even with Nano`() {
        assertEquals(
            Route.Cloud("Too long for on-device (limit about 4,000 tokens)"),
            chooseRoute(tooLong, nanoReady = true, cloudAllowed = true),
        )
    }

    @Test
    fun `exactly at the limit stays on device`() {
        assertEquals(Route.OnDevice, chooseRoute("a".repeat(14_000), nanoReady = true, cloudAllowed = true))
    }

    @Test
    fun `cloud off blocks with the reason`() {
        assertEquals(
            Route.Blocked("Gemini Nano isn't available on this phone, and the cloud is off."),
            chooseRoute(article, nanoReady = false, cloudAllowed = false),
        )
    }
}
