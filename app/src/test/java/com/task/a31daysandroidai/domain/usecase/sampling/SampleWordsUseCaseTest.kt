package com.task.a31daysandroidai.domain.usecase.sampling

import com.task.a31daysandroidai.data.models.SamplingSettings
import com.task.a31daysandroidai.data.repository.sampling.LocalSamplerRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleWordsUseCaseTest {

    private val useCase = SampleWordsUseCase(LocalSamplerRepository())

    @Test
    fun rank_returnsEveryWord_withProbabilitiesBeforeFiltering() {
        val words = useCase.rank(SamplingSettings(temperature = 1.0, topK = 2, topP = 1.0))
        assertEquals(6, words.size)
        // Removed words still count, so the full list adds up to 1, not just the kept ones.
        assertEquals(1.0, words.sumOf { it.probability }, 1e-9)
    }

    @Test
    fun rank_marksOnlyShortlistedWordsAsKept() {
        val words = useCase.rank(SamplingSettings(temperature = 1.0, topK = 2, topP = 1.0))
        assertEquals(listOf("flexible", "open"), words.filter { it.kept }.map { it.word })
    }

    @Test
    fun pick_returnsRequestedCount_onlyFromKeptWords() {
        val settings = SamplingSettings(temperature = 2.0, topK = 3, topP = 1.0)
        val kept = useCase.rank(settings).filter { it.kept }.map { it.word }.toSet()
        val picked = useCase.pick(settings, count = 200)
        assertEquals(200, picked.size)
        assertTrue("picked $picked outside $kept", picked.all { it in kept })
    }

    @Test
    fun pick_topK1_alwaysPicksFlexible() {
        val picked = useCase.pick(SamplingSettings(temperature = 2.0, topK = 1, topP = 1.0), count = 20)
        assertEquals(List(20) { "flexible" }, picked)
    }
}
