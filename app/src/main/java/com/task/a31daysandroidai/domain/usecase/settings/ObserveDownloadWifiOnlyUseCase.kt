package com.task.a31daysandroidai.domain.usecase.settings

import com.task.a31daysandroidai.data.repository.settings.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** The "Download on Wi-Fi only" setting, updated as it changes. */
class ObserveDownloadWifiOnlyUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<Boolean> = settings.downloadWifiOnly
}
