package com.task.a31daysandroidai.ui.localchat

import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ReplyStats

data class LocalChatUiState(
    val model: ModelStatus = ModelStatus.NotLoaded,
    val messages: List<LocalMessage> = emptyList(),
    /** The last reply failed with this friendly message; Retry sends it again. */
    val error: String? = null,
    /** The last message didn't fit in the context window: offer a new chat or compaction. */
    val contextFull: ContextFull? = null,
    val compacting: Boolean = false,
) {
    val isStreaming: Boolean
        get() = (messages.lastOrNull() as? LocalMessage.Model)?.isStreaming == true

    val canSend: Boolean
        get() = model is ModelStatus.Loaded && !isStreaming && contextFull == null && !compacting
}

/** Token counts from LiteRT-LM: [used] in the chat + [input] in the new message ≥ [max]. */
data class ContextFull(
    val used: Int,
    val input: Int,
    val max: Int,
    /** Only a shorter message helps: even an empty chat can't fit this one. */
    val messageTooLong: Boolean = false,
    /** Compaction was tried and failed, so only a new chat is offered. */
    val compactFailed: Boolean = false,
)

/** What the top card shows. */
sealed interface ModelStatus {
    data object NotLoaded : ModelStatus
    data object Loading : ModelStatus
    data class Loaded(val model: LoadedModel) : ModelStatus
    /** No file on the phone yet: show how to copy it over. */
    data class Missing(val adbCommand: String) : ModelStatus
    data class Failed(val message: String) : ModelStatus
}

sealed interface LocalMessage {
    val id: Long

    data class User(override val id: Long, val text: String) : LocalMessage

    data class Model(
        override val id: Long,
        val text: String = "",
        val stats: ReplyStats? = null,
        val isStreaming: Boolean = true,
        val cancelled: Boolean = false,
        val failed: Boolean = false,
    ) : LocalMessage

    /** What compaction left of the older messages. */
    data class Summary(override val id: Long, val text: String) : LocalMessage
}
