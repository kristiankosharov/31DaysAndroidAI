package com.task.a31daysandroidai.domain.usecase.download

import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.repository.download.ModelDownloadRepository

/** Starts a model's download; [replace] restarts a running one with a new network rule, resuming its bytes. */
class StartModelDownloadUseCase(private val repository: ModelDownloadRepository) {
    operator fun invoke(model: ModelSpec, wifiOnly: Boolean, replace: Boolean = false) =
        repository.start(model, wifiOnly, replace)
}
