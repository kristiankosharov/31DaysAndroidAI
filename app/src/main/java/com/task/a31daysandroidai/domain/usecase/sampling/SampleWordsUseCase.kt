package com.task.a31daysandroidai.domain.usecase.sampling

import com.task.a31daysandroidai.data.models.RankedWord
import com.task.a31daysandroidai.data.models.SamplingSettings
import com.task.a31daysandroidai.data.repository.sampling.SamplerRepository

class SampleWordsUseCase(
    private val repository: SamplerRepository,
) {
    /** Every candidate word with its probability, most likely first. */
    fun rank(settings: SamplingSettings): List<RankedWord> {
        val all = repository.probabilities(repository.scores, settings.temperature)
        val kept = shortlist(settings).map { it.first }.toSet()
        return all.map { (word, p) -> RankedWord(word, p, kept = word in kept) }
    }

    /** Draws [count] words from the words Top-K and Top-P keep. */
    fun pick(settings: SamplingSettings, count: Int): List<String> {
        val candidates = shortlist(settings)
        return List(count) { repository.pick(candidates) }
    }

    private fun shortlist(settings: SamplingSettings) = repository.shortlist(
        words = repository.probabilities(repository.scores, settings.temperature),
        topK = settings.topK,
        topP = settings.topP,
    )
}
