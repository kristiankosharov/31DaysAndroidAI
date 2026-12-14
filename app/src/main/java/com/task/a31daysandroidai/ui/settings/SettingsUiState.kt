package com.task.a31daysandroidai.ui.settings

import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.data.router.Decision
import java.util.Locale

data class SettingsUiState(
    val policy: CloudPolicy = CloudPolicy.WIFI_ONLY,
    val downloadWifiOnly: Boolean = true,
    /** Shown next to the Route log item. */
    val decisionCount: Int = 0,
)

data class RouteLogUiState(
    /** Newest first. */
    val decisions: List<Decision> = emptyList(),
)

fun Decision.routeText(): String {
    val first = if (route == "DEVICE") "Phone" else "Cloud"
    val other = if (route == "DEVICE") "Cloud" else "Phone"
    return if (fellBack) "$first → $other" else first
}

fun Decision.timeText(): String = String.format(Locale.US, "%.1f s", totalMs / 1000.0)
