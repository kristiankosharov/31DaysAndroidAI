package com.task.a31daysandroidai.ui.settings

import com.task.a31daysandroidai.data.models.CloudPolicy

sealed interface SettingsEvent {
    data class PolicySelected(val policy: CloudPolicy) : SettingsEvent
    data class DownloadWifiOnlyChanged(val wifiOnly: Boolean) : SettingsEvent
}
