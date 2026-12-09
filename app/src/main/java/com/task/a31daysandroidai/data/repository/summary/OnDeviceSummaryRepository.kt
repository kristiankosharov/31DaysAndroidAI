package com.task.a31daysandroidai.data.repository.summary

import kotlinx.coroutines.flow.Flow

/** Summarises text on the phone. Holds the engine, so call [close] when done with it. */
interface OnDeviceSummaryRepository {
    /** true when the engine is ready; false when this phone can't run it. Downloads first if needed. */
    suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean

    /** Up to three "* " bullets as they stream. Fails with NanoException. Cancelled when collection stops. */
    fun summarize(text: String): Flow<String>

    fun close()
}
