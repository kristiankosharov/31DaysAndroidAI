package com.task.a31daysandroidai.domain.usecase.router

import com.task.a31daysandroidai.data.repository.router.RouteLogRepository
import com.task.a31daysandroidai.data.router.Decision
import kotlinx.coroutines.flow.Flow

/** The last 50 routing decisions, oldest first. */
class ObserveRouteLogUseCase(private val log: RouteLogRepository) {
    operator fun invoke(): Flow<List<Decision>> = log.decisions
}
