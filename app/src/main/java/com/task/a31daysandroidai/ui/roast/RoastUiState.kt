package com.task.a31daysandroidai.ui.roast

import com.task.a31daysandroidai.data.models.Roast
import com.task.a31daysandroidai.data.models.parseRoast
import com.task.a31daysandroidai.data.models.Style

data class RoastUiState(
    val code: String = "",
    val style: Style = Style.EXAMPLES,
    /** The code as it was when "Roast me" was pressed; the card shows this, not the live text box. */
    val roastedCode: String = "",
    val reply: String = "",
    val isStreaming: Boolean = false,
    /** The last roast failed with this message; Retry sends the same code and style again. */
    val error: String? = null,
) {
    val canRoast: Boolean get() = code.isNotBlank() && !isStreaming

    /** Parsed once the stream ends; null means show [reply] as plain text. */
    val roast: Roast? get() = if (isStreaming) null else parseRoast(reply)
}
