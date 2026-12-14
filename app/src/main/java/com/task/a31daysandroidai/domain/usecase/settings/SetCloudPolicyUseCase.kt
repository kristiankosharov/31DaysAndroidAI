package com.task.a31daysandroidai.domain.usecase.settings

import com.task.a31daysandroidai.data.repository.settings.SettingsRepository
import com.task.a31daysandroidai.data.models.CloudPolicy

/** Saves the "Use the cloud" setting. */
class SetCloudPolicyUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(policy: CloudPolicy) = settings.setCloudPolicy(policy)
}
