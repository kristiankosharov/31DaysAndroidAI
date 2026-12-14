package com.task.a31daysandroidai.data.repository.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.router.Conditions
import com.task.a31daysandroidai.data.router.NetworkState
import kotlinx.coroutines.flow.Flow

/** What's true on the phone: network, battery saver, heat. */
interface ConditionsRepository {
    /** Everything, right now: the router reads it fresh for each request. */
    fun read(deviceReady: Boolean, policy: CloudPolicy): Conditions

    /** The network, updated as it changes: for the status line, not for routing. */
    fun network(): Flow<NetworkState>
}
