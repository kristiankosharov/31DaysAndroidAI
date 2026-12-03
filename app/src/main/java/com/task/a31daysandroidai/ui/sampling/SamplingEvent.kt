package com.task.a31daysandroidai.ui.sampling

/** Everything the user can do on the Sampling playground, sent from the UI to [SamplingViewModel]. */
sealed interface SamplingEvent {
    data class TemperatureChanged(val value: Double) : SamplingEvent
    data class TopKChanged(val value: Int) : SamplingEvent
    data class TopPChanged(val value: Double) : SamplingEvent
    data class PickWordsClicked(val count: Int = 20) : SamplingEvent
}
