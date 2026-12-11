package com.task.a31daysandroidai.ui.bench

/** Everything the user can do on the model bench screen, sent to [ModelBenchViewModel]. */
sealed interface ModelBenchEvent {
    /** Look for .litertlm files again, e.g. after an adb push. */
    data object RefreshClicked : ModelBenchEvent
    data class FileToggled(val name: String) : ModelBenchEvent
    data object RunClicked : ModelBenchEvent
}
