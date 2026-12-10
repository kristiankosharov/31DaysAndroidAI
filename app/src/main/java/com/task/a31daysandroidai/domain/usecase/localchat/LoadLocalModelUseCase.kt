package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/** Loads the model into memory (GPU first, then CPU). Safe to call again: it loads only once. */
class LoadLocalModelUseCase(private val repository: LocalLlmRepository) {
    suspend operator fun invoke(): LoadedModel = repository.load()
}
