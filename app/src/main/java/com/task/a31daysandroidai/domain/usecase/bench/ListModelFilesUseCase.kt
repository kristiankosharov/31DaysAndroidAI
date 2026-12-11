package com.task.a31daysandroidai.domain.usecase.bench

import com.task.a31daysandroidai.data.models.ModelFiles
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/** The .litertlm files pushed to the phone, smallest first, and the folder they go in. */
class ListModelFilesUseCase(private val repository: LocalLlmRepository) {
    suspend operator fun invoke(): ModelFiles = repository.modelFiles()
}
