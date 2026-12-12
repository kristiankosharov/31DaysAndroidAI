package com.task.a31daysandroidai.domain.usecase.download

import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.repository.download.ModelDownloadRepository
import kotlinx.coroutines.flow.Flow

/** A model's download state: not downloaded, waiting, downloading, checking, ready or failed. */
class ObserveModelStateUseCase(private val repository: ModelDownloadRepository) {
    operator fun invoke(model: ModelSpec): Flow<ModelState> = repository.state(model)
}
