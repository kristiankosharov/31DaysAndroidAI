package com.task.a31daysandroidai.data.repository

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.task.a31daysandroidai.data.logging.logged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

class GeminiChatRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    private val model: GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.5-flash-lite"),
) : ChatRepository {

    override suspend fun countTokens(prompt: String): Int =
        model.countTokens(prompt).totalTokens

    override fun stream(prompt: String): Flow<String> =
        model.generateContentStream(prompt)
            .mapNotNull { chunk -> chunk.text?.takeIf { it.isNotEmpty() } }
            .logged(source = "Chat", prompt = prompt)
}
