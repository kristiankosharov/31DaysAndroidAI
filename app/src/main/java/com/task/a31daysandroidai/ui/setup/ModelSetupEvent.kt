package com.task.a31daysandroidai.ui.setup

import com.task.a31daysandroidai.data.models.ModelSpec

/** Everything the user can do on the model setup screen, sent to [ModelSetupViewModel]. */
sealed interface ModelSetupEvent {
    /** One switch for every download. */
    data class WifiOnlyChanged(val wifiOnly: Boolean) : ModelSetupEvent
    /** Download, or Try again after a failure. The screen asks for the notification permission first. */
    data class DownloadClicked(val model: ModelSpec) : ModelSetupEvent
    data class CancelClicked(val model: ModelSpec) : ModelSetupEvent
    data class StartChattingClicked(val model: ModelSpec) : ModelSetupEvent
    /** The screen has navigated to the chat. */
    data object ChatOpened : ModelSetupEvent
}
