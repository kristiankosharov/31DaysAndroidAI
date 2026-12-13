package com.task.a31daysandroidai.data.repository.harness

import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.task.a31daysandroidai.data.error.MODEL_NAME
import com.task.a31daysandroidai.data.error.safeModel
import com.task.a31daysandroidai.data.error.safeStream
import com.task.a31daysandroidai.data.models.HARNESS_INSTRUCTION
import com.task.a31daysandroidai.data.models.MAX_REPLY_TOKENS
import com.task.a31daysandroidai.data.models.Where
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

/**
 * Gemini through Firebase AI Logic (Day 9), with a low temperature and the device's reply limit so the comparison
 * is fair. No retries: the harness should see every failure, and offline fails at once instead of crashing.
 */
class CloudEngine(private val modelName: String = MODEL_NAME) : InferenceEngine {

    private val model: GenerativeModel by lazy {
        safeModel(
            systemInstruction = content { text(HARNESS_INSTRUCTION) },
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = MAX_REPLY_TOKENS
            },
            modelName = modelName,
        )
    }

    override val name get() = "Cloud · $modelName"
    override val where = Where.CLOUD

    override suspend fun prepare() {
        model // builds the client; the first request still pays for the connection
    }

    override fun generate(prompt: String): Flow<String> =
        safeStream(times = 1) { model.generateContentStream(prompt).mapNotNull { it.text?.takeIf(String::isNotEmpty) } }

    override fun close() = Unit
}
