package com.task.a31daysandroidai.ui.summary

import java.util.Locale

internal fun timingLabel(answer: SummaryAnswer): String {
    val first = answer.firstWordsMs?.let { "${String.format(Locale.US, "%,d", it)} ms" } ?: "–"
    val done = answer.doneMs?.let { "${String.format(Locale.US, "%,d", it)} ms" } ?: "…"
    val suffix = if (answer.cancelled) " (cancelled)" else ""
    return "First words in $first · done in $done$suffix"
}
