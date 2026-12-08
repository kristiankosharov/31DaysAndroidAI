package com.task.a31daysandroidai.domain.usecase.chat

import com.task.a31daysandroidai.data.repository.chat.ChatRepository
import kotlinx.coroutines.flow.Flow

class SendPromptUseCase(
    private val repository: ChatRepository,
) {
    operator fun invoke(prompt: String): Flow<String> = repository.stream(prompt.trim())

    suspend fun countTokens(prompt: String): Int = repository.countTokens(prompt.trim())
}
