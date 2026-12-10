package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/** Frees the model's memory when the screen goes away. */
class ReleaseLocalModelUseCase(private val repository: LocalLlmRepository) {
    operator fun invoke() = repository.close()
}
