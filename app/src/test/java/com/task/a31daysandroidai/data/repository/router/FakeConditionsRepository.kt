package com.task.a31daysandroidai.data.repository.router

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.router.Conditions
import com.task.a31daysandroidai.data.router.NetworkState
import kotlinx.coroutines.flow.MutableStateFlow

/** [network] drives both the live status and what each request reads; every read is recorded. */
class FakeConditionsRepository : ConditionsRepository {
    val network = MutableStateFlow(NetworkState(online = true, metered = false))
    val reads = mutableListOf<Conditions>()

    override fun read(deviceReady: Boolean, policy: CloudPolicy) = Conditions(
        deviceReady = deviceReady,
        online = network.value.online,
        metered = network.value.metered,
        powerSave = false,
        thermal = 0,
        cloudPolicy = policy,
    ).also { reads += it }

    override fun network() = network
}
