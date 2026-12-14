package com.task.a31daysandroidai.data.repository.settings

import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.flow.Flow

/** The user's settings, kept across app restarts. */
interface SettingsRepository {
    /** "Use the cloud": Wi-Fi only until the user picks something else. */
    val cloudPolicy: Flow<CloudPolicy>

    suspend fun setCloudPolicy(policy: CloudPolicy)

    /** Download models only on an unmetered network. On until the user turns it off. */
    val downloadWifiOnly: Flow<Boolean>

    suspend fun setDownloadWifiOnly(wifiOnly: Boolean)
}
