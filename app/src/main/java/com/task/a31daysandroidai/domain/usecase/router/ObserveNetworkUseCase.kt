package com.task.a31daysandroidai.domain.usecase.router

import com.task.a31daysandroidai.data.repository.router.ConditionsRepository
import com.task.a31daysandroidai.data.router.NetworkState
import kotlinx.coroutines.flow.Flow

/** Online or offline, metered or not, updated as the network changes. */
class ObserveNetworkUseCase(private val conditions: ConditionsRepository) {
    operator fun invoke(): Flow<NetworkState> = conditions.network()
}
