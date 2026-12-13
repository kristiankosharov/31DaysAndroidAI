package com.task.a31daysandroidai.ui.harness

import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.EngineReport
import com.task.a31daysandroidai.data.models.Row
import com.task.a31daysandroidai.data.models.rows
import com.task.a31daysandroidai.data.models.toCsv
import java.util.Locale

const val MIN_RUNS = 3
const val MAX_RUNS = 10
const val DEFAULT_RUNS = 5

data class HarnessUiState(
    val choices: List<EngineChoice> = emptyList(),
    val checked: Set<String> = emptySet(),
    val runs: Int = DEFAULT_RUNS,
    val running: Boolean = false,
    /** E.g. "Cloud · gemini-3.5-flash-lite · summary · run 3 of 5". */
    val progress: String? = null,
    val reports: List<EngineReport> = emptyList(),
    /** The user tapped Stop: nothing from that run is shown. */
    val stopped: Boolean = false,
    val error: String? = null,
) {
    val canRun: Boolean get() = !running && choices.any { it.id in checked }

    /** "Device · gemma3-1b-it-int4 (GPU): 3.4 s", or why it didn't start. */
    val coldStarts: List<String>
        get() = reports.map { r ->
            r.error?.let { "${r.engine}: didn't start ($it)" }
                ?: "${r.engine}: ${String.format(Locale.US, "%.1f s", r.prepareMs / 1000.0)}"
        }

    /** One table per task, in the order the tasks ran, one row per engine. */
    val tables: List<TaskTable>
        get() = reports.flatMap { it.rows() }.groupBy { it.task }.map { (task, rows) -> TaskTable(task, rows) }

    val csv: String get() = reports.toCsv()
}

/** One task's rows, with the rows holding the best median in each column. */
data class TaskTable(val task: String, val rows: List<Row>) {
    val bestFirstToken: Set<Int> get() = best(lowerIsBetter = true) { it.ttftMedian }
    val bestSpeed: Set<Int> get() = best(lowerIsBetter = false) { it.tpsMedian }
    val bestTotal: Set<Int> get() = best(lowerIsBetter = true) { it.totalMedian }

    // Nothing to highlight with fewer than two values to compare.
    private fun <T : Comparable<T>> best(lowerIsBetter: Boolean, value: (Row) -> T?): Set<Int> {
        val scored = rows.withIndex().mapNotNull { (i, row) -> value(row)?.let { i to it } }
        if (scored.size < 2) return emptySet()
        val target = if (lowerIsBetter) scored.minOf { it.second } else scored.maxOf { it.second }
        return scored.filter { it.second == target }.map { it.first }.toSet()
    }
}

/** "412 / 980 ms": median / p90. */
val Row.firstTokenText: String
    get() = if (ttftMedian == null) "—" else "$ttftMedian / $ttftP90 ms"

val Row.speedText: String
    get() = tpsMedian?.let { String.format(Locale.US, "%.1f", it) } ?: "—"

val Row.totalText: String
    get() = totalMedian?.let { "$it ms" } ?: "—"

val Row.errorsText: String get() = "$errors/$runs"
