package com.task.a31daysandroidai.data.repository.summary

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Emits [pieces], then fails with [failWith] if set. */
class FakeOnDeviceSummaryRepository(
    var ready: Boolean = true,
    var progress: List<Float> = emptyList(),
    var pieces: List<String> = listOf("* On", "-device"),
    var failWith: Exception? = null,
) : OnDeviceSummaryRepository {
    var closes = 0
    val texts = mutableListOf<String>()

    override suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean {
        progress.forEach(onProgress)
        return ready
    }

    override fun summarize(text: String): Flow<String> = flow {
        texts += text
        pieces.forEach { emit(it) }
        failWith?.let { throw it }
    }

    override fun close() { closes++ }
}

class FakeCloudSummaryRepository(
    var pieces: List<String> = listOf("* Cloud"),
    var failWith: Exception? = null,
) : CloudSummaryRepository {
    val texts = mutableListOf<String>()

    override fun summarize(text: String): Flow<String> = flow {
        texts += text
        pieces.forEach { emit(it) }
        failWith?.let { throw it }
    }
}
