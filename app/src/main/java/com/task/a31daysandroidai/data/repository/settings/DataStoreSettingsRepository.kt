package com.task.a31daysandroidai.data.repository.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.task.a31daysandroidai.data.models.CloudPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// One DataStore per file per process: the delegate makes sure of that.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val CLOUD_POLICY = stringPreferencesKey("cloud_policy")
private val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    override val cloudPolicy: Flow<CloudPolicy> =
        context.settingsDataStore.data.map { prefs -> cloudPolicyOf(prefs[CLOUD_POLICY]) }

    override suspend fun setCloudPolicy(policy: CloudPolicy) {
        context.settingsDataStore.edit { it[CLOUD_POLICY] = policy.name }
    }

    override val downloadWifiOnly: Flow<Boolean> =
        context.settingsDataStore.data.map { prefs -> prefs[DOWNLOAD_WIFI_ONLY] ?: true }

    override suspend fun setDownloadWifiOnly(wifiOnly: Boolean) {
        context.settingsDataStore.edit { it[DOWNLOAD_WIFI_ONLY] = wifiOnly }
    }
}

/** The saved name, or Wi-Fi only when nothing (or an unknown name) is saved. */
internal fun cloudPolicyOf(saved: String?): CloudPolicy =
    CloudPolicy.entries.firstOrNull { it.name == saved } ?: CloudPolicy.WIFI_ONLY
