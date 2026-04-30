package com.example.usageguard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.usageguard.data.model.NetworkPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.networkPolicyDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "network_policies")

class NetworkPolicyDataStore(private val context: Context) {

    private fun getPolicyKey(packageName: String) =
        stringPreferencesKey("policy_$packageName")

    /**
     * Policy لتطبيق معين (default = ALLOW_ALL)
     */
    fun getPolicy(packageName: String): Flow<NetworkPolicy> {
        return context.networkPolicyDataStore.data.map { prefs ->
            val saved = prefs[getPolicyKey(packageName)]
            if (saved != null) NetworkPolicy.fromName(saved)
            else NetworkPolicy.ALLOW_ALL
        }
    }

    /**
     * كل الـ policies
     */
    val allPolicies: Flow<Map<String, NetworkPolicy>>
        get() = context.networkPolicyDataStore.data.map { prefs ->
            prefs.asMap()
                .filter { it.key.name.startsWith("policy_") }
                .mapKeys { it.key.name.removePrefix("policy_") }
                .mapValues { NetworkPolicy.fromName(it.value as String) }
        }

    suspend fun setPolicy(packageName: String, policy: NetworkPolicy) {
        context.networkPolicyDataStore.edit { prefs ->
            if (policy == NetworkPolicy.ALLOW_ALL) {
                prefs.remove(getPolicyKey(packageName))
            } else {
                prefs[getPolicyKey(packageName)] = policy.name
            }
        }
    }

    suspend fun resetPolicy(packageName: String) {
        context.networkPolicyDataStore.edit { prefs ->
            prefs.remove(getPolicyKey(packageName))
        }
    }
}
