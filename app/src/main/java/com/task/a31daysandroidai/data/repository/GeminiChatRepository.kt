package com.task.a31daysandroidai.data.repository

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

class GeminiChatRepository(
    // No API key here: Firebase AI Logic proxies the call, and App Check guards it.
    private val model: GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.8-flash"),
) : ChatRepository {

    override suspend fun send(prompt: String): ChatReply {
        val tokens = model.countTokens(prompt).totalTokens
        val reply = model.generateContent(prompt).text.orEmpty()
        return ChatReply(text = reply, promptTokens = tokens)
    }
}
