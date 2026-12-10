package com.task.a31daysandroidai.domain.usecase.localchat

import android.os.SystemClock
import com.task.a31daysandroidai.data.models.ReplyStats
import com.task.a31daysandroidai.data.repository.localchat.LocalLlmRepository

/**
 * Sends [text] to the local model, hands each piece to onPiece, and measures the reply:
 * time to first token, then ≈ tokens per second (characters ÷ 4) for the rest.
 */
class SendLocalMessageUseCase(
    private val repository: LocalLlmRepository,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    suspend operator fun invoke(text: String, onPiece: (String) -> Unit): ReplyStats {
        val sent = now()
        var first = 0L
        var chars = 0
        repository.send(text).collect { piece ->
            if (first == 0L) first = now()
            chars += piece.length
            onPiece(piece)
        }
        if (first == 0L) return ReplyStats(firstTokenMs = now() - sent, tokensPerSecond = 0.0)
        val decodeSeconds = (now() - first).coerceAtLeast(1) / 1000.0
        return ReplyStats(firstTokenMs = first - sent, tokensPerSecond = (chars / 4.0) / decodeSeconds)
    }
}
