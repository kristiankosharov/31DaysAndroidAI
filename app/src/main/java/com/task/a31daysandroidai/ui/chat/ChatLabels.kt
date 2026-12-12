package com.task.a31daysandroidai.ui.chat

import java.util.Locale
import kotlin.time.Duration
import kotlin.time.DurationUnit

internal fun timingLabel(message: ChatMessage.Model): String {
    val ttft = message.timeToFirstToken?.let { "${it.inWholeMilliseconds} ms" } ?: "–"
    val total = message.totalTime?.let(::formatSeconds) ?: "…"
    val suffix = if (message.cancelled) " (stopped)" else ""
    return "TTFT: $ttft · Total: $total$suffix"
}

private fun formatSeconds(duration: Duration): String =
    String.format(Locale.US, "%.2f s", duration.toDouble(DurationUnit.SECONDS))
