package com.task.a31daysandroidai.domain.usecase.harness

import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.repository.harness.HarnessRepository

/** The engines to pick from: every downloaded model, then the cloud. */
class ListEnginesUseCase(private val repository: HarnessRepository) {
    suspend operator fun invoke(): List<EngineChoice> = repository.choices()
}
