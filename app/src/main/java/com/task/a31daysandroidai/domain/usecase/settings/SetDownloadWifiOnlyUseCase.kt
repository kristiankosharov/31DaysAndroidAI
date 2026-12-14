package com.task.a31daysandroidai.domain.usecase.settings

import com.task.a31daysandroidai.data.repository.settings.SettingsRepository

/** Saves the "Download on Wi-Fi only" setting. */
class SetDownloadWifiOnlyUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(wifiOnly: Boolean) = settings.setDownloadWifiOnly(wifiOnly)
}
