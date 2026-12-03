package com.task.a31daysandroidai.data.models

data class RankedWord(
    val word: String,
    /** Probability after temperature, before Top-K / Top-P. */
    val probability: Double,
    /** False when Top-K or Top-P removed the word. */
    val kept: Boolean,
)