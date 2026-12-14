package com.task.a31daysandroidai.domain.usecase.router

import android.os.SystemClock
import com.task.a31daysandroidai.data.repository.router.ConditionsRepository
import com.task.a31daysandroidai.data.repository.router.RouteLogRepository
import com.task.a31daysandroidai.data.repository.router.RouterEngineRepository
import com.task.a31daysandroidai.data.repository.settings.SettingsRepository
import com.task.a31daysandroidai.data.router.AiRequest
import com.task.a31daysandroidai.data.router.Event
import com.task.a31daysandroidai.data.router.RoutingRules
import com.task.a31daysandroidai.data.router.answer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/** Reads the setting and the conditions fresh for each request, routes it, and logs the decision. */
class AskRouterUseCase(
    private val engines: RouterEngineRepository,
    private val conditions: ConditionsRepository,
    private val settings: SettingsRepository,
    private val log: RouteLogRepository,
    private val rules: RoutingRules = RoutingRules(),
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    operator fun invoke(req: AiRequest): Flow<Event> = flow {
        val c = conditions.read(deviceReady = engines.deviceReady, policy = settings.cloudPolicy.first())
        emitAll(answer(req, c, rules, engines.device, engines.cloud, onDecision = log::add, now = now))
    }
}
