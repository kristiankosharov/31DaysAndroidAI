package com.task.a31daysandroidai.data.repository.sampling

import kotlin.math.exp
import kotlin.random.Random

/** Pure local math with made-up scores: no AI model is called. */
class LocalSamplerRepository(
    private val random: Random = Random.Default,
) : SamplerRepository {

    override val scores = mapOf(
        "flexible" to 3.0, "open" to 2.6, "fun" to 2.0,
        "everywhere" to 1.4, "chaotic" to 0.6, "purple" to -1.0,
    )

    override fun probabilities(
        scores: Map<String, Double>,
        temperature: Double,
    ): List<Pair<String, Double>> {
        val weights = scores.mapValues { exp(it.value / temperature) }
        val total = weights.values.sum()
        return weights.map { (word, w) -> word to w / total }
            .sortedByDescending { it.second }
    }

    override fun shortlist(
        words: List<Pair<String, Double>>,
        topK: Int,
        topP: Double,
    ): List<Pair<String, Double>> {
        var sum = 0.0
        val kept = words.take(topK).takeWhile { (_, p) ->
            (sum < topP).also { sum += p }
        }
        val total = kept.sumOf { it.second }
        return kept.map { (word, p) -> word to p / total }
    }

    override fun pick(words: List<Pair<String, Double>>): String {
        var r = random.nextDouble()
        for ((word, p) in words) {
            r -= p
            if (r < 0) return word
        }
        return words.last().first
    }
}
