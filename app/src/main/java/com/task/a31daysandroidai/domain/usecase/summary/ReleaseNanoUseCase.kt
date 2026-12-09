package com.task.a31daysandroidai.domain.usecase.summary

import com.task.a31daysandroidai.data.repository.summary.OnDeviceSummaryRepository

/** Frees the on-device engine. Call once, when the screen is gone for good. */
class ReleaseNanoUseCase(
    private val repository: OnDeviceSummaryRepository,
) {
    operator fun invoke() = repository.close()
}
