package com.task.a31daysandroidai.data.repository.chat

import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun countTokens(prompt: String): Int

    /** Emits the reply as it is generated, one text chunk at a time. */
    fun stream(prompt: String): Flow<String>
}
