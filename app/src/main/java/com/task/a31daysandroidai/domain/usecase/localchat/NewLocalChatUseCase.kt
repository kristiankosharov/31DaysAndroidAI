package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/** Starts a fresh, empty conversation without reloading the model. */
class NewLocalChatUseCase(private val repository: LocalLlmRepository) {
    operator fun invoke() = repository.newChat()
}
