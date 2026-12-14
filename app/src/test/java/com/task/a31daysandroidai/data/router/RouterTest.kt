package com.task.a31daysandroidai.data.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterTest {
    private val rules = RoutingRules()
    private val good = Conditions(
        deviceReady = true, online = true, metered = false,
        powerSave = false, thermal = 0, cloudPolicy = CloudPolicy.ALLOWED,
    )
    private val hello = AiRequest(Kind.SUMMARY, "hello")
    private val tooLong = "x".repeat((rules.deviceMaxInputTokens + 1) * 4)

    @Test fun privateNeverGoesToCloud() {
        val r = route(AiRequest(Kind.SUMMARY, tooLong, private = true), good, rules)
        assertTrue(r is Route.Blocked)
    }

    @Test fun privateNeverGoesToCloudWhateverTheConditions() {
        for (policy in CloudPolicy.entries) for (ready in listOf(true, false)) for (hot in listOf(0, 6))
            for (saver in listOf(true, false)) for (prompt in listOf("hello", tooLong)) {
                val c = good.copy(cloudPolicy = policy, deviceReady = ready, thermal = hot, powerSave = saver)
                val r = route(AiRequest(Kind.SUMMARY, prompt, private = true), c, rules)
                assertFalse("$c $r", r is Route.Cloud)
            }
    }

    @Test fun privateStaysOnThePhone() {
        assertEquals(Route.Device("private, stays on this phone"), route(hello.copy(private = true), good, rules))
    }

    @Test fun offlineUsesDevice() {
        assertEquals(Route.Device("offline"), route(hello, good.copy(online = false), rules))
    }

    @Test fun notDownloadedUsesCloud() {
        val r = route(AiRequest(Kind.SHORT, "hello"), good.copy(deviceReady = false), rules)
        assertEquals(Route.Cloud("on-device model not ready"), r)
    }

    @Test fun wifiOnlyOnMobileDataUsesDevice() {
        val c = good.copy(metered = true, cloudPolicy = CloudPolicy.WIFI_ONLY)
        assertEquals(Route.Device("cloud is off in settings"), route(hello, c, rules))
    }

    @Test fun wifiOnlyOnWifiMayUseCloud() {
        assertTrue(route(hello, good.copy(cloudPolicy = CloudPolicy.WIFI_ONLY), rules) is Route.Cloud)
    }

    @Test fun neverUsesDevice() {
        assertEquals(Route.Device("cloud is off in settings"), route(hello, good.copy(cloudPolicy = CloudPolicy.NEVER), rules))
    }

    @Test fun tooLongUsesCloud() {
        assertEquals(Route.Cloud("too long for on-device"), route(hello.copy(prompt = tooLong), good, rules))
    }

    @Test fun exactlyAtTheLimitFitsOnTheDevice() {
        val atLimit = "x".repeat(rules.deviceMaxInputTokens * 4)
        assertTrue(deviceOk(hello.copy(prompt = atLimit), good, rules))
    }

    @Test fun notDownloadedAndOfflineIsBlocked() {
        val r = route(hello, good.copy(deviceReady = false, online = false), rules)
        assertEquals(Route.Blocked("The on-device model isn't downloaded yet, and the cloud isn't available."), r)
    }

    @Test fun tooLongAndOfflineIsBlocked() {
        val r = route(hello.copy(prompt = tooLong), good.copy(online = false), rules)
        assertEquals(Route.Blocked("Too long for the on-device model, and the cloud isn't available."), r)
    }

    @Test fun hotPhoneUsesCloud() {
        val c = good.copy(thermal = PowerManager.THERMAL_STATUS_SEVERE)
        assertEquals(Route.Cloud("phone is hot"), route(hello.copy(kind = Kind.SHORT), c, rules.copy(deviceWins = setOf(Kind.SHORT))))
    }

    @Test fun moderateHeatDoesNotMatter() {
        val c = good.copy(thermal = PowerManager.THERMAL_STATUS_MODERATE)
        assertTrue(route(hello.copy(kind = Kind.SHORT), c, rules.copy(deviceWins = setOf(Kind.SHORT))) is Route.Device)
    }

    @Test fun hotPhoneOfflineStillUsesDevice() {
        val c = good.copy(thermal = PowerManager.THERMAL_STATUS_CRITICAL, online = false)
        assertTrue(route(hello, c, rules) is Route.Device)
    }

    @Test fun batterySaverUsesCloud() {
        val r = route(hello.copy(kind = Kind.SHORT), good.copy(powerSave = true), rules.copy(deviceWins = setOf(Kind.SHORT)))
        assertEquals(Route.Cloud("battery saver is on"), r)
    }

    @Test fun deviceWinsUsesDevice() {
        val r = route(hello.copy(kind = Kind.JSON), good, rules.copy(deviceWins = setOf(Kind.JSON)))
        assertEquals(Route.Device("faster here for this task"), r)
    }

    @Test fun otherwiseCloud() {
        assertEquals(Route.Cloud("better in the cloud for this task"), route(hello, good, rules))
    }

    @Test fun cloudNeedsAValidatedNetwork() {
        assertFalse(cloudOk(hello, good.copy(online = false)))
        assertTrue(cloudOk(hello, good.copy(metered = true)))
        assertFalse(cloudOk(hello, good.copy(metered = true, cloudPolicy = CloudPolicy.WIFI_ONLY)))
    }

    @Test fun promptsSayWhatShapeTheAnswerTakes() {
        assertEquals("hi", promptFor(Kind.SHORT, "hi"))
        assertTrue(promptFor(Kind.SUMMARY, "hi").endsWith("\n\nhi"))
        assertTrue(promptFor(Kind.JSON, "hi").startsWith("Reply with valid JSON only"))
    }
}
