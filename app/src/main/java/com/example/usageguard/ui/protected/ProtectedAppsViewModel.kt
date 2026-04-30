package com.example.usageguard.ui.protected

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.ProtectedAppsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProtectedAppItem(
    val name: String,
    val packageName: String,
    val isProtected: Boolean
)

data class ProtectedAppsState(
    val allApps: List<ProtectedAppItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true
) {
    val filteredApps: List<ProtectedAppItem>
        get() = if (searchQuery.isBlank()) allApps
        else allApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
    
    val protectedCount: Int
        get() = allApps.count { it.isProtected }
}

class ProtectedAppsViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val protectedStore = ProtectedAppsDataStore(context)

    private val _state = MutableStateFlow(ProtectedAppsState())
    val state: StateFlow<ProtectedAppsState> = _state.asStateFlow()

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            val protectedSet = protectedStore.protectedPackages.first()
            
            val apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { 
                        // فقط التطبيقات اللي ليها launch intent
                        pm.getLaunchIntentForPackage(it.packageName) != null &&
                        it.packageName != context.packageName // استبعاد تطبيقنا
                    }
                    .map { appInfo ->
                        ProtectedAppItem(
                            name = pm.getApplicationLabel(appInfo).toString(),
                            packageName = appInfo.packageName,
                            isProtected = protectedSet.contains(appInfo.packageName)
                        )
                    }
                    .sortedWith(
                        compareByDescending<ProtectedAppItem> { it.isProtected }
                            .thenBy { it.name.lowercase() }
                    )
            }
            
            _state.update {
                it.copy(allApps = apps, isLoading = false)
            }
        }
    }

    fun toggleProtection(packageName: String, isProtected: Boolean) {
        viewModelScope.launch {
            protectedStore.toggleProtection(packageName, isProtected)
            
            // تحديث الـ state فوراً
            _state.update { current ->
                current.copy(
                    allApps = current.allApps.map { app ->
                        if (app.packageName == packageName) 
                            app.copy(isProtected = isProtected)
                        else app
                    }
                )
            }
            
            // إعادة تشغيل VPN عشان يطبق التغيير
            notifyVpnService()
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun clearAll() {
        viewModelScope.launch {
            protectedStore.clearAll()
            loadApps()
            notifyVpnService()
        }
    }

    private fun notifyVpnService() {
        val intent = android.content.Intent("com.example.usageguard.UPDATE_BLOCK_LIST")
        context.sendBroadcast(intent)
    }
}
