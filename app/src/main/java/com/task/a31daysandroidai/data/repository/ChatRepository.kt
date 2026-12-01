package com.task.a31daysandroidai.data.repository

interface ChatRepository {
    suspend fun send(prompt: String): ChatReply
}
