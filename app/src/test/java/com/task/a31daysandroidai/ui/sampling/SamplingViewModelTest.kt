package com.task.a31daysandroidai.ui.sampling

import com.task.a31daysandroidai.data.repository.sampling.LocalSamplerRepository
import com.task.a31daysandroidai.domain.usecase.sampling.SampleWordsUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplingViewModelTest {

    private val viewModel = SamplingViewModel(SampleWordsUseCase(LocalSamplerRepository()))
    private val state get() = viewModel.uiState.value

    @Test
    fun initialState_showsAllWordsKept_andNoPicks() {
        assertEquals(6, state.words.size)
        assertTrue(state.words.all { it.kept })
        assertTrue(state.pickedWords.isEmpty())
    }

    @Test
    fun temperatureChanged_updatesValueAndBars() {
        val before = state.words.first().probability
        viewModel.onEvent(SamplingEvent.TemperatureChanged(0.1))
        assertEquals(0.1, state.temperature, 0.0)
        assertTrue(state.words.first().probability > before)
    }

    @Test
    fun topKChanged_greysOutRemovedWords() {
        viewModel.onEvent(SamplingEvent.TopKChanged(2))
        assertEquals(2, state.topK)
        assertEquals(listOf("flexible", "open"), state.words.filter { it.kept }.map { it.word })
    }

    @Test
    fun topPChanged_greysOutRemovedWords() {
        viewModel.onEvent(SamplingEvent.TopPChanged(0.1))
        assertEquals(0.1, state.topP, 0.0)
        assertEquals(listOf("flexible"), state.words.filter { it.kept }.map { it.word })
    }

    @Test
    fun pickWordsClicked_fillsResults() {
        viewModel.onEvent(SamplingEvent.PickWordsClicked())
        assertEquals(20, state.pickedWords.size)
        assertEquals(20, state.pickCounts.sumOf { it.second })
    }

    @Test
    fun pickCounts_areSortedMostPickedFirst() {
        viewModel.onEvent(SamplingEvent.PickWordsClicked(count = 200))
        val counts = state.pickCounts.map { it.second }
        assertEquals(counts.sortedDescending(), counts)
    }

    @Test
    fun changingASetting_clearsOldPicks() {
        viewModel.onEvent(SamplingEvent.PickWordsClicked())
        viewModel.onEvent(SamplingEvent.TopKChanged(3))
        assertTrue(state.pickedWords.isEmpty())
    }
}
