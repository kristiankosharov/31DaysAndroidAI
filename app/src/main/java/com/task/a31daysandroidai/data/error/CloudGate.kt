package com.task.a31daysandroidai.data.error

import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Thrown before a Gemini request that the "Use the cloud" setting doesn't allow, so nothing leaves the phone. */
class CloudOffException(message: String) : Exception(message)

/**
 * The app-wide "Use the cloud" setting, checked by [safeCall] and [safeStream] before every Gemini request.
 * Until [follow] runs (e.g. in unit tests) the cloud is allowed.
 */
object CloudGate {
    @Volatile var policy: CloudPolicy = CloudPolicy.ALLOWED

    /** Keeps [policy] in step with the saved setting; Wi-Fi only (the default) until it's first read. */
    fun follow(policies: Flow<CloudPolicy>, scope: CoroutineScope) {
        policy = CloudPolicy.WIFI_ONLY
        scope.launch { policies.collect { policy = it } }
    }

    fun ensureAllowed(metered: Boolean = Connectivity.isMetered) {
        cloudOffReason(policy, metered)?.let { throw CloudOffException(it) }
    }
}

/** Why [policy] blocks the cloud on this network, or null when it doesn't. */
fun cloudOffReason(policy: CloudPolicy, metered: Boolean): String? = when (policy) {
    CloudPolicy.NEVER -> "The cloud is off in Settings."
    CloudPolicy.WIFI_ONLY -> if (metered) "The cloud is set to Wi-Fi only in Settings, and this is mobile data." else null
    CloudPolicy.ALLOWED -> null
}
