package com.task.a31daysandroidai.domain.usecase.download

import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.repository.download.ModelDownloadRepository

/** Stops a model's download; the next start resumes from where it stopped. */
class CancelModelDownloadUseCase(private val repository: ModelDownloadRepository) {
    operator fun invoke(model: ModelSpec) = repository.cancel(model)
}
