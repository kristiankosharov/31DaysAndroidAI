package com.task.a31daysandroidai.data.repository.localchat

import android.content.Context
import android.os.SystemClock
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.task.a31daysandroidai.data.logging.logged
import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.ContextFullException
import com.task.a31daysandroidai.data.models.LOCAL_MODEL_FILE_NAME
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ModelLoadException
import com.task.a31daysandroidai.data.models.ModelMissingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Gemma through LiteRT-LM. The engine is built once, GPU first and CPU if that fails;
 * a new chat only swaps the conversation, so it's instant.
 */
class LiteRtLlmRepository(private val context: Context) : LocalLlmRepository {

    private val modelFile = File(context.getExternalFilesDir(null), LOCAL_MODEL_FILE_NAME)
    private val loadLock = Mutex()

    @Volatile private var engine: Engine? = null
    @Volatile private var chat: Conversation? = null
    private var loaded: LoadedModel? = null

    override suspend fun load(): LoadedModel = loadLock.withLock {
        loaded?.let { return it }
        withContext(Dispatchers.IO) {
            if (!modelFile.exists()) throw ModelMissingException(modelFile)
            val start = SystemClock.elapsedRealtime()
            var lastError: Throwable? = null
            var backendName: String? = null
            for ((name, backend) in listOf("GPU" to Backend.GPU(), "CPU" to Backend.CPU())) {
                val candidate = Engine(
                    EngineConfig(modelPath = modelFile.path, backend = backend, cacheDir = context.cacheDir.path),
                )
                try {
                    candidate.initialize()
                    engine = candidate
                    backendName = name
                    break
                } catch (e: Exception) {
                    lastError = e
                    runCatching { candidate.close() }
                } catch (e: OutOfMemoryError) {
                    lastError = e
                    runCatching { candidate.close() }
                }
            }
            if (backendName == null) throw ModelLoadException(lastError)
            newChat()
            LoadedModel(
                name = modelFile.nameWithoutExtension.replaceFirstChar { it.uppercase() },
                backend = backendName,
                loadMs = SystemClock.elapsedRealtime() - start,
            ).also { loaded = it }
        }
    }

    override fun newChat(history: List<ChatTurn>) = synchronized(this) {
        chat?.close()
        chat = checkNotNull(engine) { "Load the model first" }.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(
                    "You are a helpful assistant for Android developers. Answer in at most five sentences.",
                ),
                initialMessages = history.map { if (it.fromUser) Message.user(it.text) else Message.model(it.text) },
                samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7),
            ),
        )
    }

    override fun send(text: String): Flow<String> =
        checkNotNull(chat) { "Load the model first" }.sendMessageAsync(text)
            .map { it.toString() }
            .flowOn(Dispatchers.IO)
            .catch { e -> throw e.asContextFull() ?: e }
            .logged(source = "LiteRT-LM", prompt = text)

    override suspend fun summarize(transcript: String): String = withContext(Dispatchers.IO) {
        val engine = checkNotNull(engine) { "Load the model first" }
        synchronized(this@LiteRtLlmRepository) {
            chat?.close()
            chat = null
        }
        // Low temperature: a summary should stick to what was said.
        engine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of("You summarise conversations briefly and accurately."),
                samplerConfig = SamplerConfig(topK = 10, topP = 0.9, temperature = 0.2),
            ),
        ).use { scratch ->
            scratch.sendMessage(
                "Summarise this conversation between a user and an assistant in at most five short sentences. " +
                    "Keep names, facts, code identifiers and decisions.\n\n$transcript",
            ).toString()
        }
    }

    override fun close() = synchronized(this) {
        // Stop a reply that's still generating before freeing what it runs on.
        chat?.let { runCatching { it.cancelProcess() } }
        chat?.close()
        engine?.close()
        chat = null
        engine = null
        loaded = null
    }
}

// LiteRT-LM reports a full context window only as text, e.g.
// "… 2752 tokens in the context + 1401 input tokens >= 4096 max number of tokens."
private val CONTEXT_FULL = Regex("""(\d+) tokens in the context \+ (\d+) input tokens >= (\d+) max number of tokens""")

private fun Throwable.asContextFull(): ContextFullException? =
    generateSequence(this) { it.cause }.firstNotNullOfOrNull { e ->
        CONTEXT_FULL.find(e.message.orEmpty())?.destructured?.let { (used, input, max) ->
            ContextFullException(used.toInt(), input.toInt(), max.toInt(), cause = e)
        }
    }
