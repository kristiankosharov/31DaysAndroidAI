package com.task.a31daysandroidai.domain.usecase.settings

import com.task.a31daysandroidai.data.repository.settings.SettingsRepository
import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.flow.Flow

/** The "Use the cloud" setting, updated as it changes. */
class ObserveCloudPolicyUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<CloudPolicy> = settings.cloudPolicy
}
