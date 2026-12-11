package com.task.a31daysandroidai.ui.bench

import com.task.a31daysandroidai.data.models.Bench
import com.task.a31daysandroidai.data.models.ModelFile
import java.util.Locale
import kotlin.math.roundToInt

data class ModelBenchUiState(
    /** Where adb push puts the files. */
    val folder: String = "",
    val files: List<ModelFile> = emptyList(),
    val checked: Set<String> = emptySet(),
    val running: Boolean = false,
    /** E.g. "Benching gemma3-1b-it-int4.litertlm… probe 3 of 8". */
    val progress: String? = null,
    /** One per benched model, in the order they ran (smallest first). */
    val columns: List<BenchColumn> = emptyList(),
) {
    val canRun: Boolean get() = !running && files.any { it.name in checked }

    /** Fewer than two files: show how to push them. */
    val adbCommands: List<String>
        get() = if (files.size >= 2) emptyList() else listOf(
            "adb push model-a.litertlm $folder/",
            "adb push model-b.litertlm $folder/",
        )

    val table: List<BenchRow> get() = benchTable(columns)

    /** "Smaller model passes N of M probes at X% of the size.", once two models have finished. */
    val verdict: String?
        get() {
            val done = columns.filterIsInstance<BenchColumn.Done>().map { it.bench }.sortedBy { it.fileMb }
            if (done.size < 2) return null
            val smaller = done.first()
            val larger = done.last()
            val percent = (smaller.fileMb * 100.0 / larger.fileMb.coerceAtLeast(1)).roundToInt()
            return "Smaller model passes ${smaller.passed} of ${smaller.total} probes at $percent% of the size."
        }

    /** The table and the verdict as plain text, columns padded so it lines up in a monospace font. */
    val copyText: String
        get() {
            val header = listOf("") + columns.map { it.name }
            val rows = listOf(header) + table.map { listOf(it.label) + it.cells }
            val widths = header.indices.map { col -> rows.maxOf { it[col].length } }
            val lines = rows.map { row ->
                row.mapIndexed { col, cell -> cell.padEnd(widths[col]) }.joinToString("  ").trimEnd()
            }
            return (lines + listOfNotNull(verdict)).joinToString("\n")
        }
}

sealed interface BenchColumn {
    val name: String
    val fileMb: Long

    data class Done(val bench: Bench) : BenchColumn {
        override val name get() = bench.name
        override val fileMb get() = bench.fileMb
    }

    /** It didn't load or stopped halfway; the bench moved on to the next model. */
    data class Failed(override val name: String, override val fileMb: Long, val reason: String) : BenchColumn
}

/** One table row: a cell per column, and the columns holding the best value. */
data class BenchRow(val label: String, val cells: List<String>, val best: Set<Int> = emptySet())

private fun benchTable(columns: List<BenchColumn>): List<BenchRow> {
    if (columns.isEmpty()) return emptyList()
    val benches = columns.map { (it as? BenchColumn.Done)?.bench }

    /** The finished columns whose value is best; nothing to highlight with fewer than two. */
    fun <T : Comparable<T>> best(lowerIsBetter: Boolean, value: (Bench) -> T): Set<Int> {
        val scored = benches.withIndex().mapNotNull { (i, b) -> b?.let { i to value(it) } }
        if (scored.size < 2) return emptySet()
        val target = if (lowerIsBetter) scored.minOf { it.second } else scored.maxOf { it.second }
        return scored.filter { it.second == target }.map { it.first }.toSet()
    }

    fun cells(value: (Bench) -> String) = benches.map { it?.let(value) ?: "—" }

    return listOf(
        BenchRow("File", columns.map { "${it.fileMb} MB" }, best(lowerIsBetter = true) { it.fileMb }),
        BenchRow("Backend", columns.map { col ->
            when (col) {
                is BenchColumn.Done -> col.bench.backend
                is BenchColumn.Failed -> col.reason
            }
        }),
        BenchRow("Load time", cells { String.format(Locale.US, "%.1f s", it.loadMs / 1000.0) }, best(true) { it.loadMs }),
        BenchRow("Memory", cells { "${it.ramMb} MB" }, best(true) { it.ramMb }),
        BenchRow("Probes passed", cells { "${it.passed}/${it.total}" }, best(false) { it.passed }),
        BenchRow(
            "Speed (tokens/s)",
            cells { String.format(Locale.US, "%.1f", it.tokensPerSecond) },
            best(false) { it.tokensPerSecond },
        ),
    )
}
