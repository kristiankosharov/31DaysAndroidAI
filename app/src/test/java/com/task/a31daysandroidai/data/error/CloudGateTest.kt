package com.task.a31daysandroidai.data.error

import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CloudGateTest {

    @After fun reset() { CloudGate.policy = CloudPolicy.ALLOWED }

    @Test fun `each policy's reason`() {
        assertEquals("The cloud is off in Settings.", cloudOffReason(CloudPolicy.NEVER, metered = false))
        assertEquals(
            "The cloud is set to Wi-Fi only in Settings, and this is mobile data.",
            cloudOffReason(CloudPolicy.WIFI_ONLY, metered = true),
        )
        assertNull(cloudOffReason(CloudPolicy.WIFI_ONLY, metered = false))
        assertNull(cloudOffReason(CloudPolicy.ALLOWED, metered = true))
    }

    @Test fun `follows the saved setting, wi-fi only until it's read`() = runTest {
        val saved = MutableStateFlow(CloudPolicy.NEVER)
        CloudGate.follow(saved, backgroundScope)
        assertEquals(CloudPolicy.WIFI_ONLY, CloudGate.policy)
        runCurrent()
        assertEquals(CloudPolicy.NEVER, CloudGate.policy)
        saved.value = CloudPolicy.ALLOWED
        runCurrent()
        assertEquals(CloudPolicy.ALLOWED, CloudGate.policy)
    }

    @Test fun `safeCall never calls the model when the setting forbids it`() = runTest {
        CloudGate.policy = CloudPolicy.NEVER
        var called = false
        try {
            safeCall { called = true }
            fail("expected CloudOffException")
        } catch (e: CloudOffException) {
            assertEquals("The cloud is off in Settings.", e.toUiError().message)
            assertTrue(!e.toUiError().retry)
        }
        assertTrue(!called)
    }

    @Test fun `safeStream never opens the stream when the setting forbids it`() = runTest {
        CloudGate.policy = CloudPolicy.NEVER
        var opened = false
        try {
            safeStream { opened = true; MutableStateFlow("x") }.toList()
            fail("expected CloudOffException")
        } catch (_: CloudOffException) {
        }
        assertTrue(!opened)
    }

    @Test fun `wi-fi only lets an unmetered call through`() {
        CloudGate.policy = CloudPolicy.WIFI_ONLY
        CloudGate.ensureAllowed(metered = false)
        try {
            CloudGate.ensureAllowed(metered = true)
            fail("expected CloudOffException")
        } catch (_: CloudOffException) {
        }
    }
}
