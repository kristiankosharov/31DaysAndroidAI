package com.task.a31daysandroidai.data.repository.sampling

interface SamplerRepository {
    /** Model scores (logits) for each candidate next word. */
    val scores: Map<String, Double>

    /** Softmax with temperature, most likely word first. */
    fun probabilities(scores: Map<String, Double>, temperature: Double): List<Pair<String, Double>>

    /** Keeps the top K words, then the smallest prefix reaching Top-P, renormalized to sum to 1. */
    fun shortlist(words: List<Pair<String, Double>>, topK: Int, topP: Double): List<Pair<String, Double>>

    /** Draws one word at random, weighted by its probability. */
    fun pick(words: List<Pair<String, Double>>): String
}
