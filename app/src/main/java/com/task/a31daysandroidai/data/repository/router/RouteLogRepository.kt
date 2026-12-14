package com.task.a31daysandroidai.data.repository.router

import com.task.a31daysandroidai.data.router.Decision
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The router's recent decisions, oldest first. */
interface RouteLogRepository {
    val decisions: StateFlow<List<Decision>>
    fun add(decision: Decision)
}

/** In memory only: the log is for watching the router, not for keeping. */
class InMemoryRouteLogRepository(private val max: Int = MAX_DECISIONS) : RouteLogRepository {
    private val _decisions = MutableStateFlow<List<Decision>>(emptyList())
    override val decisions: StateFlow<List<Decision>> = _decisions.asStateFlow()

    override fun add(decision: Decision) = _decisions.update { (it + decision).takeLast(max) }

    companion object {
        const val MAX_DECISIONS = 50
    }
}
