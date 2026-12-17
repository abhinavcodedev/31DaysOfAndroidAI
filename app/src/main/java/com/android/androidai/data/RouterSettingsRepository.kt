package com.android.androidai.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.androidai.CloudPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "router_settings")

class RouterSettingsRepository(private val context: Context) {

    private val cloudPolicyKey = stringPreferencesKey("cloud_policy")

    val cloudPolicyFlow: Flow<CloudPolicy> = context.dataStore.data.map { prefs ->
        val savedName = prefs[cloudPolicyKey]
        when (savedName) {
            CloudPolicy.NEVER.name -> CloudPolicy.NEVER
            CloudPolicy.ALLOWED.name -> CloudPolicy.ALLOWED
            else -> CloudPolicy.WIFI_ONLY // Default: Wi-Fi only
        }
    }

    suspend fun updateCloudPolicy(policy: CloudPolicy) {
        context.dataStore.edit { prefs ->
            prefs[cloudPolicyKey] = policy.name
        }
    }
}
