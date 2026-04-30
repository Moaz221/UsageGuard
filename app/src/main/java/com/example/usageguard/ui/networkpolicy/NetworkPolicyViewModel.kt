package com.example.usageguard.ui.networkpolicy

import android.app.Application
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.NetworkPolicyDataStore
import com.example.usageguard.data.model.NetworkPolicy
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppPolicyItem(
    val name: String,
    val packageName: String,
    val policy: NetworkPolicy
)

data class NetworkPolicyState(
    val apps: List<AppPolicyItem> = emptyList(),
    val searchQuery: String = "",
    val filterPolicy: NetworkPolicy? = null,
    val isLoading: Boolean = true,
    // ⭐ جديد
    val smartModeEnabled: Boolean = false
) {
    val filteredApps: List<AppPolicyItem>
        get() {
            var list = apps
            if (searchQuery.isNotBlank()) {
                list = list.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
            if (filterPolicy != null) {
                list = list.filter { it.policy == filterPolicy }
            }
            return list
        }

    val statsMap: Map<NetworkPolicy, Int>
        get() = NetworkPolicy.entries.associateWith { policy ->
            apps.count { it.policy == policy }
        }
}

class NetworkPolicyViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val policyStore = NetworkPolicyDataStore(context)
    private val settingsStore = SettingsDataStore(context) // ⭐ جديد

    private val _state = MutableStateFlow(NetworkPolicyState())
    val state: StateFlow<NetworkPolicyState> = _state.asStateFlow()

    init {
        loadApps()
        observeSmartMode() // ⭐ جديد
    }

    // ⭐ جديد: مراقبة Smart Mode
    private fun observeSmartMode() {
        viewModelScope.launch {
            settingsStore.smartModeEnabled.collect { enabled ->
                _state.update { it.copy(smartModeEnabled = enabled) }
            }
        }
    }

    // ⭐ جديد: لقفل Smart Mode من الـ Banner
    fun disableSmartMode() {
        viewModelScope.launch {
            settingsStore.saveSmartModeEnabled(false)
            // ابعت broadcast للـ VPN service
            val intent = android.content.Intent("com.example.usageguard.UPDATE_BLOCK_LIST")
            context.sendBroadcast(intent)
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            val apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter {
                        pm.getLaunchIntentForPackage(it.packageName) != null &&
                                it.packageName != context.packageName
                    }
                    .map { appInfo ->
                        val policy = policyStore.getPolicy(appInfo.packageName).first()
                        AppPolicyItem(
                            name = pm.getApplicationLabel(appInfo).toString(),
                            packageName = appInfo.packageName,
                            policy = policy
                        )
                    }
                    .sortedWith(
                        compareByDescending<AppPolicyItem> { it.policy != NetworkPolicy.ALLOW_ALL }
                            .thenBy { it.name.lowercase() }
                    )
            }

            _state.update { it.copy(apps = apps, isLoading = false) }
        }
    }

    fun setPolicy(packageName: String, policy: NetworkPolicy) {
        viewModelScope.launch {
            policyStore.setPolicy(packageName, policy)
            _state.update { current ->
                current.copy(
                    apps = current.apps.map {
                        if (it.packageName == packageName) it.copy(policy = policy) else it
                    }
                )
            }
            notifyVpnService()
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setFilter(policy: NetworkPolicy?) {
        _state.update { it.copy(filterPolicy = policy) }
    }

    private fun notifyVpnService() {
        val intent = android.content.Intent("com.example.usageguard.UPDATE_BLOCK_LIST")
        context.sendBroadcast(intent)
    }
}