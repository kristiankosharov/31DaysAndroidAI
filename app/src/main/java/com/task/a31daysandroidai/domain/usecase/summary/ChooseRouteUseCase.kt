package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.MIN_SUMMARY_CHARS
import com.task.a31daysandroidai.data.models.ON_DEVICE_TOKEN_LIMIT
import com.task.a31daysandroidai.data.models.Route
import com.task.a31daysandroidai.data.models.estimateTokens

/** Decides before the call: on the phone when possible, the cloud only if allowed, otherwise say why not. */
class ChooseRouteUseCase {
    operator fun invoke(text: String, nanoReady: Boolean, cloudAllowed: Boolean): Route {
        if (text.trim().length < MIN_SUMMARY_CHARS) return Route.Blocked("Too short. Paste at least a few paragraphs.")
        val why = when {
            !nanoReady -> "Gemini Nano isn't available on this phone"
            estimateTokens(text) > ON_DEVICE_TOKEN_LIMIT -> "Too long for on-device (limit about 4,000 tokens)"
            else -> return Route.OnDevice
        }
        return if (cloudAllowed) Route.Cloud(why) else Route.Blocked("$why, and the cloud is off.")
    }
}
