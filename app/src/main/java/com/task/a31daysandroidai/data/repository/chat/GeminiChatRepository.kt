package com.task.a31daysandroidai.data.repository.chat

import com.google.firebase.ai.GenerativeModel
import com.task.a31daysandroidai.data.error.safeModel
import com.task.a31daysandroidai.data.error.safeStream
import com.task.a31daysandroidai.data.logging.logged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

class GeminiChatRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    private val model: GenerativeModel = safeModel(),
) : ChatRepository {

    override suspend fun countTokens(prompt: String): Int =
        model.countTokens(prompt).totalTokens

    override fun stream(prompt: String): Flow<String> =
        safeStream {
            model.generateContentStream(prompt)
                .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
        }
            .logged(source = "Chat", prompt = prompt)
}
