package com.task.a31daysandroidai.domain.usecase.roast

import com.task.a31daysandroidai.data.models.Style
import com.task.a31daysandroidai.data.repository.roast.RoastRepository
import kotlinx.coroutines.flow.Flow

class RoastCodeUseCase(
    private val repository: RoastRepository,
) {
    /** Streams the roast of [code]; trailing blank lines are dropped first. */
    operator fun invoke(code: String, style: Style): Flow<String> = repository.roast(code.trimEnd(), style)
}
