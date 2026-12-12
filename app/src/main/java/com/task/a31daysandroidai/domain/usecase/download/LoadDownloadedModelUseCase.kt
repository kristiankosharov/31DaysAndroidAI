package com.task.a31daysandroidai.domain.usecase.download

import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.repository.download.ModelDownloadRepository
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/** Loads a downloaded model for the chat. Any other model in memory is freed first. */
class LoadDownloadedModelUseCase(
    private val downloads: ModelDownloadRepository,
    private val llm: LocalLlmRepository,
) {
    suspend operator fun invoke(model: ModelSpec): LoadedModel = llm.load(downloads.file(model))
}
