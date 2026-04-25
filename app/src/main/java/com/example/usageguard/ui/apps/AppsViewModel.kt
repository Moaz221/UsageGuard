package com.example.usageguard.ui.apps

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = DataUsageRepository(appContext)
    private val blockListDataStore = BlockListDataStore(appContext)

    private val _allApps = MutableStateFlow<List<AppItem>>(emptyList())

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    init {
        refreshPermissionAndData()
    }

    fun refreshPermissionAndData() {
        _hasPermission.value = PermissionUtils.hasUsageAccessPermission(appContext)

        if (_hasPermission.value) {
            loadRealData()
        } else {
            loadDummyApps()
        }
    }

    private fun loadRealData() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            loadDummyApps()
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            try {
                // جلب قائمة الحظر أولاً
                val blockedPackages = blockListDataStore.blockedPackages.first()
                
                val realApps = repository.getAppsDataUsage().first().map { app ->
                    app.copy(isBlocked = blockedPackages.contains(app.packageName))
                }

                _allApps.value = realApps
                applySearchFilter()

            } catch (e: Exception) {
                loadDummyApps()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onSearch(query: String) {
        _searchQuery.value = query
        applySearchFilter()
    }

    private fun applySearchFilter() {
        val query = _searchQuery.value.trim().lowercase()

        _apps.value = if (query.isEmpty()) {
            _allApps.value
        } else {
            _allApps.value.filter { app ->
                app.name.lowercase().contains(query) ||
                        app.packageName.lowercase().contains(query)
            }
        }
    }

    fun toggleBlock(packageName: String) {
        // أولاً: نحدث الـ UI State
        _allApps.update { currentApps ->
            currentApps.map { app ->
                if (app.packageName == packageName) {
                    app.copy(isBlocked = !app.isBlocked)
                } else {
                    app
                }
            }
        }
        applySearchFilter()

        // ثانياً: نحفظ في DataStore ونرسل Broadcast للـ VPN
        val app = _allApps.value.find { it.packageName == packageName }
        app?.let { updatedApp ->
            viewModelScope.launch {
                blockListDataStore.toggleBlockList(packageName, updatedApp.isBlocked)
                
                // ⭐ إرسال Broadcast للـ VPN ليحدث قائمة الحظر فوراً
                if (isVpnRunning(appContext)) {
                    appContext.sendBroadcast(Intent("com.example.usageguard.UPDATE_BLOCK_LIST"))
                }
            }
        }
    }

    // ⭐ دالة مساعدة نتحقق هل الـ VPN شغال
    private fun isVpnRunning(context: Context): Boolean {
        return context.getSharedPreferences("vpn_state", Context.MODE_PRIVATE)
            .getBoolean("is_running", false)
    }

    private fun loadDummyApps() {
        val dummy = listOf(
            AppItem(
                name = "YouTube",
                packageName = "com.google.android.youtube",
                usageBytes = (0.9 * 1024 * 1024 * 1024).toLong(),
                lastUsed = "10 mins ago",
                isVideoApp = true,
                isBlocked = true
            ),
            AppItem(
                name = "TikTok",
                packageName = "com.zhiliaoapp.musically",
                usageBytes = (450 * 1024 * 1024).toLong(),
                lastUsed = "2 hours ago",
                isVideoApp = true,
                isBlocked = false
            ),
            AppItem(
                name = "Instagram",
                packageName = "com.instagram.android",
                usageBytes = (120 * 1024 * 1024).toLong(),
                lastUsed = "30 mins ago",
                isVideoApp = true,
                isBlocked = false
            ),
            AppItem(
                name = "Facebook",
                packageName = "com.facebook.katana",
                usageBytes = (80 * 1024 * 1024).toLong(),
                lastUsed = "1 hour ago",
                isVideoApp = false,
                isBlocked = false
            ),
            AppItem(
                name = "Chrome",
                packageName = "com.android.chrome",
                usageBytes = (50 * 1024 * 1024).toLong(),
                lastUsed = "Just now",
                isVideoApp = false,
                isBlocked = false
            )
        ).sortedByDescending { it.usageBytes }

        _allApps.value = dummy
        applySearchFilter()
    }
}
