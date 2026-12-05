package com.task.a31daysandroidai.data.models

/** How much prompt the roast model gets: none, the persona, or the persona plus few-shot examples. */
enum class Style { PLAIN, PERSONA, EXAMPLES }

/** A reply split into its labelled parts. */
data class Roast(
    val roast: String,
    val fix: String,
    /** 0..10 */
    val score: Int,
)

// Tolerates markdown the model likes to add, e.g. "**Roast:**", "- Fix:", "## Score:".
private val labelLine = Regex("""^[\s*_#>\-]*(Roast|Fix|Score)[*_]*\s*:[*_]*\s?(.*)$""", RegexOption.IGNORE_CASE)
private val stopLine = Regex("""^[\s*_#>\-]*Code[*_]*\s*:""", RegexOption.IGNORE_CASE)
private val scoreNumber = Regex("""\d+""")

/**
 * Reads the "Roast:", "Fix:" and "Score:" lines. The fix may span several lines (it runs until
 * the next label) and may be wrapped in ``` fences. Returns null when any part is missing, so
 * the caller can fall back to the plain reply.
 */
fun parseRoast(reply: String): Roast? {
    val parts = mutableMapOf<String, MutableList<String>>()
    var current: MutableList<String>? = null
    for (line in reply.lines()) {
        val match = labelLine.find(line)
        when {
            match != null -> {
                val label = match.groupValues[1].lowercase()
                // First occurrence wins; a repeated label ends the block we're in.
                current = if (label in parts) null else mutableListOf<String>().also { parts[label] = it }
                current?.add(match.groupValues[2])
            }
            stopLine.containsMatchIn(line) -> current = null
            else -> current?.add(line)
        }
    }

    val roast = parts["roast"]?.joinToString(" ") { it.trim() }?.trim().orEmpty()
    val fix = parts["fix"]?.let(::cleanFix).orEmpty()
    val score = parts["score"]?.firstOrNull()?.let { scoreNumber.find(it)?.value?.toIntOrNull() }
    if (roast.isEmpty() || fix.isEmpty() || score == null) return null
    return Roast(roast = roast, fix = fix, score = score.coerceIn(0, 10))
}

private fun cleanFix(lines: List<String>): String =
    lines.filterNot { it.trim().startsWith("```") }
        .joinToString("\n")
        .trimIndent()
        .trim()
        .removeSurrounding("`")
