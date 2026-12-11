package com.task.a31daysandroidai.domain.usecase.localchat

import com.task.a31daysandroidai.data.models.ReplyStats
import kotlinx.coroutines.flow.Flow

/**
 * Collects a streamed reply, hands each piece to [onPiece], and measures it:
 * time to first token, then ≈ tokens per second (characters ÷ 4) for the rest.
 * A plain function, not a use case, so the chat and the bench can share it.
 */
internal suspend fun Flow<String>.measure(now: () -> Long, onPiece: (String) -> Unit): ReplyStats {
    val sent = now()
    var first = 0L
    var chars = 0
    collect { piece ->
        if (first == 0L) first = now()
        chars += piece.length
        onPiece(piece)
    }
    if (first == 0L) return ReplyStats(firstTokenMs = now() - sent, tokensPerSecond = 0.0)
    val decodeSeconds = (now() - first).coerceAtLeast(1) / 1000.0
    return ReplyStats(firstTokenMs = first - sent, tokensPerSecond = (chars / 4.0) / decodeSeconds)
}
