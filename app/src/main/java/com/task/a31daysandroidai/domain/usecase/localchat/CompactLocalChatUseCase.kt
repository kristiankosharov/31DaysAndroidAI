package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.models.ChatTurn
import com.task.a31daysandroidai.data.models.CompactedChat
import com.task.a31daysandroidai.data.models.SUMMARY_PREFIX
import com.task.a31daysandroidai.data.models.estimateTokens
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/**
 * Frees the context window: the model summarises the older turns, and a new conversation
 * starts from that summary plus the last exchange, word for word when it's small enough.
 */
class CompactLocalChatUseCase(private val repository: LocalLlmRepository) {

    suspend operator fun invoke(turns: List<ChatTurn>, maxTokens: Int): CompactedChat {
        val lastExchange = turns.takeLast(2)
        val keep = if (turns.size > 2 && lastExchange.sumOf { estimateTokens(it.text) } <= maxTokens / 4) {
            lastExchange
        } else {
            emptyList()
        }
        // About half the window, newest part first, so the summary request itself always fits.
        val transcript = turns.dropLast(keep.size)
            .joinToString("\n") { (if (it.fromUser) "User: " else "Assistant: ") + it.text }
            .takeLast(maxTokens * 2)

        val summary = try {
            repository.summarize(transcript).trim()
        } catch (e: Exception) {
            repository.newChat() // summarize ended the chat; leave a usable, empty one behind
            throw e
        }
        repository.newChat(
            listOf(ChatTurn(fromUser = true, text = SUMMARY_PREFIX + summary), ChatTurn(fromUser = false, text = "Got it. Let's continue.")) + keep,
        )
        return CompactedChat(summary, keep.size)
    }
}
