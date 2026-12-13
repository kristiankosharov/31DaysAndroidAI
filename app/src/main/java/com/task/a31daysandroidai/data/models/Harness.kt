package com.task.a31daysandroidai.data.models

import java.util.Locale
import kotlin.math.roundToInt

/** Where an engine runs: on the phone, or behind a network call. */
enum class Where { DEVICE, CLOUD }

/** One prompt the harness times on every engine. */
data class Task(val name: String, val prompt: String)

/**
 * One timed run. [ttftMs] and [tokensPerSecond] are null when nothing (or only one piece) arrived.
 * Tokens are estimated as characters ÷ 4. [thermal] is PowerManager.currentThermalStatus after the run.
 */
data class RunResult(
    val engine: String,
    val task: String,
    val ttftMs: Long?,
    val totalMs: Long,
    val tokensPerSecond: Double?,
    val outTokens: Int,
    val error: String?,
    val thermal: Int,
)

/** One engine's measured runs and its cold start. [error] is set when prepare() failed and nothing ran. */
data class EngineReport(
    val engine: String,
    val prepareMs: Long,
    val runs: List<RunResult>,
    val error: String? = null,
)

/** A checkbox on the harness screen: [id] is the file name for a device model. */
data class EngineChoice(val id: String, val label: String, val where: Where)

/** Both engines stop after about this many tokens, so a long cloud reply doesn't make the comparison unfair. */
const val MAX_REPLY_TOKENS = 512

/** Both engines get the same instruction. */
const val HARNESS_INSTRUCTION = "Answer briefly and exactly as asked."

const val HARNESS_TIMEOUT_MS = 60_000L

/** Tasks that look like this app: a quick Android answer, a summary of Day 12's notes, and a JSON extraction. */
val TASKS = listOf(
    Task("short", "In one sentence, what does a ViewModel do in Android?"),
    Task(
        "summary",
        "Summarise in three bullets: " +
            "An on-device language model is a single file of one to three gigabytes, far too big to ship inside " +
            "the APK, so the app downloads it on first launch. The download runs in WorkManager rather than in a " +
            "ViewModel, because the user will leave the screen, lock the phone or swipe the app away long before " +
            "two gigabytes arrive. A unique work name per model means tapping Download twice does not start two " +
            "downloads, and the KEEP policy lets a running download carry on when the screen opens again. By " +
            "default the work waits for an unmetered network, because most people do not want a model eating " +
            "their mobile data; a switch lets them allow mobile data, and changing it mid-download replaces the " +
            "work with the new constraint. The worker runs as a foreground service of type dataSync, so Android " +
            "shows a notification with progress and a Cancel button and does not kill it after ten minutes. " +
            "Before it starts it checks the free space, since a half-written file that fills the disk is worse " +
            "than no file at all. Bytes go into a .part file, and if the network drops the next attempt sends an " +
            "HTTP Range header and continues where it stopped instead of starting again. When the last byte " +
            "lands, the worker computes the SHA-256 of the file and compares it with the hash the app expects: " +
            "a truncated or tampered file is deleted and the download fails, and only a matching file is renamed " +
            "to its final name, so the app never loads half a model. The screen observes the work by its unique " +
            "name and maps it to simple states, Waiting, Downloading, Checking, Ready or Failed, so the user " +
            "always knows what is happening and what to do next.",
    ),
    Task(
        "json",
        "Reply with only JSON with keys name, city, date: 'Priya flies to Pune on 14 March.'",
    ),
)

/** The value at percentile [p] (0.5 = median, 0.9 = p90), nearest rank; null for an empty list. */
fun <T : Comparable<T>> List<T>.pct(p: Double): T? =
    if (isEmpty()) null else sorted()[((size - 1) * p).roundToInt()]

/** One engine on one task: medians for the typical case, p90 for the bad case, errors next to them. */
data class Row(
    val engine: String,
    val task: String,
    val ttftMedian: Long?,
    val ttftP90: Long?,
    val tpsMedian: Double?,
    val totalMedian: Long?,
    val errors: Int,
    val runs: Int,
)

/** Failed runs count as errors and are left out of the timings. */
fun EngineReport.rows(): List<Row> = runs.groupBy { it.task }.map { (task, rs) ->
    val ok = rs.filter { it.error == null }
    Row(
        engine = engine,
        task = task,
        ttftMedian = ok.mapNotNull { it.ttftMs }.pct(0.5),
        ttftP90 = ok.mapNotNull { it.ttftMs }.pct(0.9),
        tpsMedian = ok.mapNotNull { it.tokensPerSecond }.pct(0.5),
        totalMedian = ok.map { it.totalMs }.pct(0.5),
        errors = rs.size - ok.size,
        runs = rs.size,
    )
}

/** Every run, one line each, for a spreadsheet. Dots for decimals whatever the phone's language. */
fun List<EngineReport>.toCsv(): String =
    "engine,task,ttft_ms,total_ms,tokens_per_s,out_tokens,error,thermal\n" +
        flatMap { it.runs }.joinToString("\n") {
            listOf(
                it.engine,
                it.task,
                it.ttftMs?.toString().orEmpty(),
                it.totalMs.toString(),
                it.tokensPerSecond?.let { s -> String.format(Locale.US, "%.1f", s) }.orEmpty(),
                it.outTokens.toString(),
                it.error.orEmpty(),
                it.thermal.toString(),
            ).joinToString(",") { field -> field.csvField() }
        }

// A field with a comma, quote or line break goes in quotes, with its quotes doubled.
private fun String.csvField(): String =
    if (any { it == ',' || it == '"' || it == '\n' }) "\"" + replace("\"", "\"\"") + "\"" else this
