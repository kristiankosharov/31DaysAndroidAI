package com.task.a31daysandroidai.data.repository.sampling

import com.task.a31daysandroidai.testing.FixedRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSamplerRepositoryTest {

    private val repository = LocalSamplerRepository()

    private fun probabilities(temperature: Double = 1.0) =
        repository.probabilities(repository.scores, temperature)

    // probabilities

    @Test
    fun probabilities_addUpToOne() {
        for (temperature in listOf(0.1, 0.5, 1.0, 1.5, 2.0)) {
            assertEquals("temperature $temperature", 1.0, probabilities(temperature).sumOf { it.second }, 1e-9)
        }
    }

    @Test
    fun probabilities_areSortedMostLikelyFirst() {
        assertEquals(
            listOf("flexible", "open", "fun", "everywhere", "chaotic", "purple"),
            probabilities().map { it.first },
        )
    }

    @Test
    fun lowTemperature_concentratesOnTopWord_highTemperature_spreadsOut() {
        val cold = probabilities(0.1).first().second
        val normal = probabilities(1.0).first().second
        val hot = probabilities(2.0).first().second
        assertTrue("cold $cold should beat normal $normal", cold > normal)
        assertTrue("normal $normal should beat hot $hot", normal > hot)
        assertTrue(cold > 0.98)
    }

    // shortlist

    @Test
    fun shortlist_topK_keepsThatManyWords() {
        for (k in 1..6) {
            assertEquals(k, repository.shortlist(probabilities(), topK = k, topP = 1.0).size)
        }
    }

    @Test
    fun shortlist_topP_keepsWordsUntilThresholdIsReached() {
        // At temperature 1: flexible ≈ 0.45, open ≈ 0.30, fun ≈ 0.17, …
        assertEquals(listOf("flexible"), repository.shortlist(probabilities(), 6, topP = 0.1).map { it.first })
        // flexible alone is below 0.6, so the word that crosses the threshold is kept too.
        assertEquals(listOf("flexible", "open"), repository.shortlist(probabilities(), 6, topP = 0.6).map { it.first })
    }

    @Test
    fun shortlist_topKAndTopP_theStricterOneWins() {
        assertEquals(2, repository.shortlist(probabilities(), topK = 2, topP = 1.0).size)
        assertEquals(1, repository.shortlist(probabilities(), topK = 6, topP = 0.1).size)
    }

    @Test
    fun shortlist_isRenormalizedToOne() {
        val words = repository.shortlist(probabilities(), topK = 4, topP = 0.8)
        assertEquals(1.0, words.sumOf { it.second }, 1e-9)
    }

    // pick

    @Test
    fun pick_usesCumulativeProbability() {
        val words = listOf("a" to 0.5, "b" to 0.3, "c" to 0.2)
        val repository = LocalSamplerRepository(FixedRandom(0.0, 0.49, 0.5, 0.79, 0.8, 0.99))
        assertEquals(listOf("a", "a", "b", "b", "c", "c"), List(6) { repository.pick(words) })
    }

    @Test
    fun pick_fallsBackToLastWordOnRoundingError() {
        // Probabilities that sum to slightly less than 1 must never fall off the end.
        val words = listOf("a" to 0.5, "b" to 0.4999999)
        assertEquals("b", LocalSamplerRepository(FixedRandom(0.99999999)).pick(words))
    }

    @Test
    fun topK1_alwaysPicksFlexible() {
        for (temperature in listOf(0.1, 1.0, 2.0)) {
            val words = repository.shortlist(probabilities(temperature), topK = 1, topP = 1.0)
            repeat(1_000) { assertEquals("flexible", repository.pick(words)) }
        }
    }
}
