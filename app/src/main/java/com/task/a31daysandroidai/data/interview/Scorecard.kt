package com.task.a31daysandroidai.data.interview

/** One of the two final requests: its reply, the parsed scorecard (null = show [reply]) and its cost. */
data class InterviewResult(
    val reply: String,
    val scorecard: Scorecard?,
    val usage: Usage,
)

data class Scorecard(
    val score: Int,
    val strongest: String,
    val weakest: String,
    val studyNext: String,
)

private val labelLine = Regex("""^[\s*_#>\-]*(Score|Strongest|Weakest|Study next)[*_]*\s*:[*_]*\s*(.*)$""", RegexOption.IGNORE_CASE)

/**
 * Reads the "Score:", "Strongest:", "Weakest:" and "Study next:" lines.
 * Returns null if any is missing, so the caller can show the plain reply instead.
 */
fun parseScorecard(reply: String): Scorecard? {
    val fields = mutableMapOf<String, String>()
    reply.lineSequence().forEach { line ->
        val match = labelLine.find(line) ?: return@forEach
        val label = match.groupValues[1].lowercase()
        val value = match.groupValues[2].trim().trim('*', '_').trim()
        if (value.isNotEmpty()) fields.putIfAbsent(label, value)
    }
    val score = fields["score"]
        ?.let { Regex("""\d+""").find(it)?.value?.toIntOrNull() }
        ?.coerceIn(0, 10)
        ?: return null
    return Scorecard(
        score = score,
        strongest = fields["strongest"] ?: return null,
        weakest = fields["weakest"] ?: return null,
        studyNext = fields["study next"] ?: return null,
    )
}
