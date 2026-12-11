package com.task.a31daysandroidai.data.models

import java.io.File

/** A question with an answer a program can check: the reply must contain every word of [mustContain]. */
data class Probe(val question: String, val mustContain: List<String>) {
    fun passes(answer: String): Boolean = mustContain.all { answer.contains(it, ignoreCase = true) }
}

/** Easy facts, maths, following a format, and one small models often fail: spelling backwards. */
val PROBES = listOf(
    Probe("What is the capital of Australia? One word.", listOf("canberra")),
    Probe("What is 17 times 23? Only the number.", listOf("391")),
    Probe("How many days are in a leap year? Only the number.", listOf("366")),
    Probe("Translate 'thank you' into French.", listOf("merci")),
    Probe("Is Kotlin statically typed? Answer yes or no.", listOf("yes")),
    Probe("Reply with only this JSON: {\"ok\": true}", listOf("\"ok\"", "true")),
    Probe(
        "Which Android API runs deferrable background work that must survive a reboot? Two words or less.",
        listOf("workmanager"),
    ),
    Probe("Spell the word Android backwards, letters only.", listOf("diordna")),
)

const val SPEED_PROMPT = "Explain in about 120 words how an Android app should handle a slow network."

/** How many times the speed prompt runs; the middle speed is kept. */
const val SPEED_RUNS = 3

const val BENCH_INSTRUCTION = "Answer briefly and exactly as asked."

/** A .litertlm file on the phone. */
data class ModelFile(val file: File, val sizeMb: Long) {
    val name: String get() = file.name
}

/** Where models go (for the adb command) and the ones already there, smallest first. */
data class ModelFiles(val folder: File, val files: List<ModelFile>)

/** What a probe asked, what the model said and whether the keyword check passed. Read the failures yourself. */
data class ProbeResult(val probe: Probe, val answer: String, val passed: Boolean)

/** One model's numbers. [ramMb] is the app's memory (PSS) after loading minus before. */
data class Bench(
    val name: String,
    val fileMb: Long,
    val loadMs: Long,
    val ramMb: Int,
    val probes: List<ProbeResult>,
    val tokensPerSecond: Double,
    val backend: String,
) {
    val passed: Int get() = probes.count { it.passed }
    val total: Int get() = probes.size
}

/** Where a bench is, for the progress line. */
sealed interface BenchStep {
    data object Loading : BenchStep
    data class Probing(val number: Int, val total: Int) : BenchStep
    data class Timing(val run: Int, val total: Int) : BenchStep
}
