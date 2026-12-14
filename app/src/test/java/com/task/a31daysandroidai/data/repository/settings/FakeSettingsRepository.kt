package com.task.a31daysandroidai.data.repository.settings

import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(initial: CloudPolicy = CloudPolicy.WIFI_ONLY) : SettingsRepository {
    override val cloudPolicy = MutableStateFlow(initial)
    override suspend fun setCloudPolicy(policy: CloudPolicy) { cloudPolicy.value = policy }

    override val downloadWifiOnly = MutableStateFlow(true)
    override suspend fun setDownloadWifiOnly(wifiOnly: Boolean) { downloadWifiOnly.value = wifiOnly }
}
