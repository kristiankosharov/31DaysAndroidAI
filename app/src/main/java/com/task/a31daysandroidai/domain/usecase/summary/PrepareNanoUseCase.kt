package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.NanoState
import com.task.a31daysandroidai.data.repository.summary.OnDeviceSummaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

/** Gets Gemini Nano ready: Checking, Downloading(progress)…, then Ready or Unavailable. Never throws. */
class PrepareNanoUseCase(
    private val repository: OnDeviceSummaryRepository,
) {
    operator fun invoke(): Flow<NanoState> = channelFlow {
        send(NanoState.Checking)
        val ready = try {
            repository.ensureReady { progress -> trySend(NanoState.Downloading(progress)) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false // a failed check or download: treat as "no Nano", the cloud can still help
        }
        send(if (ready) NanoState.Ready else NanoState.Unavailable)
    }
}
