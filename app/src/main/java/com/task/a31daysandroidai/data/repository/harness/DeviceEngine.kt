package com.task.a31daysandroidai.data.repository.harness

import com.task.a31daysandroidai.data.models.GREEDY_SAMPLING
import com.task.a31daysandroidai.data.models.HARNESS_INSTRUCTION
import com.task.a31daysandroidai.data.models.MAX_REPLY_TOKENS
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import java.io.File

/**
 * Gemma on the phone through Day 10's LiteRT-LM repository (the app-wide one, so it never shares memory with
 * the chat's model). Every prompt gets a fresh greedy chat, so one run can't leak into the next.
 */
class DeviceEngine(private val llm: LocalLlmRepository, private val file: File) : InferenceEngine {

    private var backend: String? = null

    override val name: String
        get() = "Device · ${file.nameWithoutExtension}" + backend?.let { " ($it)" }.orEmpty()

    override val where = Where.DEVICE

    override suspend fun prepare() {
        backend = llm.load(file).backend
    }

    override fun generate(prompt: String): Flow<String> {
        llm.newChat(sampling = GREEDY_SAMPLING, instruction = HARNESS_INSTRUCTION)
        return llm.send(prompt).limitChars(MAX_REPLY_TOKENS * 4)
    }

    override fun close() = llm.close()
}

/** Stops after [max] characters, like the cloud's maxOutputTokens; ending collection stops the generation. */
internal fun Flow<String>.limitChars(max: Int): Flow<String> = flow {
    var total = 0
    emitAll(
        this@limitChars.transformWhile { piece ->
            emit(piece.take(max - total))
            total += piece.length
            total < max
        },
    )
}
