package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.NanoException
import com.task.a31daysandroidai.data.models.SummaryPart
import com.task.a31daysandroidai.data.repository.summary.OnDeviceSummaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Starts on the phone. If Nano fails with a reason the cloud may cover, and the user allows it,
 * it clears the half-written text (Reset) and lets the cloud finish. Otherwise the error is thrown.
 * For BUSY a production app would first retry with a growing wait; here we fall back so nobody waits.
 */
class SummarizeOnDeviceUseCase(
    private val repository: OnDeviceSummaryRepository,
    private val inCloud: SummarizeInCloudUseCase,
) {
    operator fun invoke(text: String, cloudAllowed: Boolean): Flow<SummaryPart> = flow {
        emit(SummaryPart.Source("On this phone · Gemini Nano", onDevice = true))
        try {
            repository.summarize(text.trim()).collect { emit(SummaryPart.Piece(it)) }
        } catch (e: NanoException) {
            val why = e.fallbackReason
            if (why == null || !cloudAllowed) throw e
            emit(SummaryPart.Reset)
            emitAll(inCloud(text, why))
        }
    }
}
