package com.task.a31daysandroidai.data.repository.roast

import com.task.a31daysandroidai.data.models.Style
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Emits [pieces], waits for [gate] if set, then fails with [failWith] if set. Records every request. */
class FakeRoastRepository(
    var pieces: List<String> = listOf("Roast: Nice try.\n", "Fix: val x = 1\n", "Score: 6/10"),
    var failWith: Exception? = null,
) : RoastRepository {
    var gate: CompletableDeferred<Unit>? = null
    val requests = mutableListOf<Pair<String, Style>>()

    override fun roast(code: String, style: Style): Flow<String> = flow {
        requests += code to style
        pieces.forEach { emit(it) }
        gate?.await()
        failWith?.let { throw it }
    }
}
