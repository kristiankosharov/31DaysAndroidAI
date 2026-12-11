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
    suspend operator fun invoke(text: String, onPiece: (String) -> Unit): ReplyStats =
        repository.send(text).measure(now, onPiece)
}
