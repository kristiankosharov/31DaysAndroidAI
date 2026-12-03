package com.task.a31daysandroidai.ui.sampling

import com.task.a31daysandroidai.data.models.RankedWord
import com.task.a31daysandroidai.data.models.SamplingSettings

data class SamplingUiState(
    val temperature: Double = 1.0,
    val topK: Int = 6,
    val topP: Double = 1.0,
    val words: List<RankedWord> = emptyList(),
    /** Words drawn by the last "Pick 20 words" run, in order; empty until one runs. */
    val pickedWords: List<String> = emptyList(),
) {
    val settings: SamplingSettings
        get() = SamplingSettings(temperature, topK, topP)

    /** How often each word came up, most picked first. */
    val pickCounts: List<Pair<String, Int>>
        get() = pickedWords.countPicks()
}

/** How often each word appears, most frequent first. */
fun List<String>.countPicks(): List<Pair<String, Int>> =
    groupingBy { it }.eachCount().toList().sortedByDescending { it.second }
