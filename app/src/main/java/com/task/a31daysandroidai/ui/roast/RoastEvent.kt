package com.task.a31daysandroidai.ui.roast

import com.task.a31daysandroidai.data.models.Style

/** Everything the user can do on the Roast screen, sent from the UI to [RoastViewModel]. */
sealed interface RoastEvent {
    data class CodeChanged(val code: String) : RoastEvent
    data class StyleSelected(val style: Style) : RoastEvent
    data object RoastClicked : RoastEvent
    data object RetryClicked : RoastEvent
}
