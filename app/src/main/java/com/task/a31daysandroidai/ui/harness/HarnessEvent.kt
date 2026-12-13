package com.task.a31daysandroidai.ui.harness

/** Everything the user can do on the harness screen, sent to [HarnessViewModel]. */
sealed interface HarnessEvent {
    /** Look for downloaded models again. */
    data object RefreshClicked : HarnessEvent
    data class EngineToggled(val id: String) : HarnessEvent
    /** +1 or -1; kept within [MIN_RUNS]..[MAX_RUNS]. */
    data class RunsChanged(val delta: Int) : HarnessEvent
    data object RunClicked : HarnessEvent
    data object StopClicked : HarnessEvent
}
