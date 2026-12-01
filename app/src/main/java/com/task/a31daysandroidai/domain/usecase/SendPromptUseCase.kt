package com.task.a31daysandroidai.domain.usecase

import com.task.a31daysandroidai.data.repository.ChatReply
import com.task.a31daysandroidai.data.repository.ChatRepository

class SendPromptUseCase(
    private val repository: ChatRepository,
) {
    suspend operator fun invoke(prompt: String): ChatReply = repository.send(prompt.trim())
}
