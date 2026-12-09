package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.models.SummaryPart
import com.task.a31daysandroidai.data.repository.summary.CloudSummaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Summarises in the cloud, labelled with [why] it went there. */
class SummarizeInCloudUseCase(
    private val repository: CloudSummaryRepository,
) {
    operator fun invoke(text: String, why: String): Flow<SummaryPart> = flow {
        emit(SummaryPart.Source("Cloud · $why", onDevice = false))
        repository.summarize(text.trim()).collect { emit(SummaryPart.Piece(it)) }
    }
}
