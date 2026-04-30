package com.example.usageguard.ui.apps

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.AppLimitsDataStore
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = DataUsageRepository(appContext)
    private val blockListDataStore = BlockListDataStore(appContext)
    private val appLimitsDataStore = AppLimitsDataStore(appContext)

    private val _allApps = MutableStateFlow<List<AppItem>>(emptyList())

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppsTab.ALL)
    val selectedTab: StateFlow<AppsTab> = _selectedTab.asStateFlow()

    private val _saveMessage = MutableStateFlow<String?>(null)
    val saveMessage: StateFlow<String?> = _saveMessage.asStateFlow()

    // ⭐ جديد: Counters حقيقية من كل التطبيقات وليس من القائمة المتفلترة
    private val _totalAppsCount = MutableStateFlow(0)
    val totalAppsCount: StateFlow<Int> = _totalAppsCount.asStateFlow()

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

    private val _videoAppsCount = MutableStateFlow(0)
    val videoAppsCount: StateFlow<Int> = _videoAppsCount.asStateFlow()

    init {
        /*
         * ⭐ مهم جداً:
         * أي تغيير في BlockListDataStore سواء:
         * - Manual Block من المستخدم
         * - Auto Block من SmartVpnService
         * هيحدث الـ UI تلقائياً.
         */
        viewModelScope.launch {
            blockListDataStore.blockedPackages.collect { blockedPackages ->

                _allApps.update { currentApps ->
                    currentApps.map { app ->
                        app.copy(
                            isBlocked = blockedPackages.contains(app.packageName)
                        )
                    }
                }

                updateCounters()
                applyFilters()
            }
        }

        /*
         * ⭐ اختياري لكن مهم:
         * لو الليميت اتغير من أي مكان، الشاشة تحدث نفسها.
         */
        viewModelScope.launch {
            appLimitsDataStore.allAppLimits.collect { allLimits ->

                _allApps.update { currentApps ->
                    currentApps.map { app ->
                        val limit = allLimits[app.packageName] ?: 0.0
                        app.copy(
                            hasCustomLimit = limit > 0.0,
                            customLimitGB = limit
                        )
                    }
                }

                updateCounters()
                applyFilters()
            }
        }

        refreshPermissionAndData()
    }

    fun selectTab(tab: AppsTab) {
        _selectedTab.value = tab
        applyFilters()
    }

    fun refreshPermissionAndData() {
        viewModelScope.launch {
            _isLoading.value = true
            _hasPermission.value = PermissionUtils.hasUsageAccessPermission(appContext)

            try {
                if (_hasPermission.value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    loadRealDataInternal()
                } else {
                    loadDummyAppsInternal()
                }
            } catch (e: Exception) {
                loadDummyAppsInternal()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun loadRealDataInternal() {
        val blockedPackages = blockListDataStore.blockedPackages.first()
        val allLimits = appLimitsDataStore.allAppLimits.first()
        val realApps = repository.getAppsDataUsage().first()

        val mergedApps = realApps.map { app ->
            val limit = allLimits[app.packageName] ?: 0.0

            app.copy(
                isBlocked = blockedPackages.contains(app.packageName),
                hasCustomLimit = limit > 0.0,
                customLimitGB = limit
            )
        }.sortedByDescending { it.usageBytes }

        _allApps.value = mergedApps

        updateCounters()
        applyFilters()
    }

    private suspend fun loadDummyAppsInternal() {
        val blockedPackages = blockListDataStore.blockedPackages.first()
        val allLimits = appLimitsDataStore.allAppLimits.first()

        val dummyApps = listOf(
            AppItem(
                name = "YouTube",
                packageName = "com.google.android.youtube",
                usageBytes = (0.9 * 1024 * 1024 * 1024).toLong(),
                lastUsed = "10 mins ago",
                isVideoApp = true,
                isBlocked = blockedPackages.contains("com.google.android.youtube"),
                hasCustomLimit = (allLimits["com.google.android.youtube"] ?: 0.0) > 0,
                customLimitGB = allLimits["com.google.android.youtube"] ?: 0.0
            ),
            AppItem(
                name = "TikTok",
                packageName = "com.zhiliaoapp.musically",
                usageBytes = (720 * 1024 * 1024).toLong(),
                lastUsed = "2 hours ago",
                isVideoApp = true,
                isBlocked = blockedPackages.contains("com.zhiliaoapp.musically"),
                hasCustomLimit = (allLimits["com.zhiliaoapp.musically"] ?: 0.0) > 0,
                customLimitGB = allLimits["com.zhiliaoapp.musically"] ?: 0.0
            ),
            AppItem(
                name = "Instagram",
                packageName = "com.instagram.android",
                usageBytes = (430 * 1024 * 1024).toLong(),
                lastUsed = "30 mins ago",
                isVideoApp = true,
                isBlocked = blockedPackages.contains("com.instagram.android"),
                hasCustomLimit = (allLimits["com.instagram.android"] ?: 0.0) > 0,
                customLimitGB = allLimits["com.instagram.android"] ?: 0.0
            ),
            AppItem(
                name = "Facebook",
                packageName = "com.facebook.katana",
                usageBytes = (260 * 1024 * 1024).toLong(),
                lastUsed = "1 hour ago",
                isVideoApp = false,
                isBlocked = blockedPackages.contains("com.facebook.katana"),
                hasCustomLimit = (allLimits["com.facebook.katana"] ?: 0.0) > 0,
                customLimitGB = allLimits["com.facebook.katana"] ?: 0.0
            ),
            AppItem(
                name = "Chrome",
                packageName = "com.android.chrome",
                usageBytes = (180 * 1024 * 1024).toLong(),
                lastUsed = "Just now",
                isVideoApp = false,
                isBlocked = blockedPackages.contains("com.android.chrome"),
                hasCustomLimit = (allLimits["com.android.chrome"] ?: 0.0) > 0,
                customLimitGB = allLimits["com.android.chrome"] ?: 0.0
            )
        ).sortedByDescending { it.usageBytes }

        _allApps.value = dummyApps

        updateCounters()
        applyFilters()
    }

    fun onSearch(query: String) {
        _searchQuery.value = query
        applyFilters()
    }

    private fun updateCounters() {
        val allApps = _allApps.value

        _totalAppsCount.value = allApps.size
        _blockedCount.value = allApps.count { it.isBlocked }
        _videoAppsCount.value = allApps.count { it.isVideoApp }
    }

    private fun applyFilters() {
        updateCounters()

        val query = _searchQuery.value.trim().lowercase()
        val tab = _selectedTab.value

        var filtered = _allApps.value

        if (query.isNotEmpty()) {
            filtered = filtered.filter { app ->
                app.name.lowercase().contains(query) ||
                        app.packageName.lowercase().contains(query)
            }
        }

        filtered = when (tab) {
            AppsTab.BLOCKED -> filtered.filter { it.isBlocked }
            AppsTab.VIDEO -> filtered.filter { it.isVideoApp }
            AppsTab.ALL -> filtered
        }

        _apps.value = filtered
    }

    fun toggleBlock(packageName: String) {
        _allApps.update { currentApps ->
            currentApps.map { app ->
                if (app.packageName == packageName) {
                    app.copy(isBlocked = !app.isBlocked)
                } else {
                    app
                }
            }
        }

        updateCounters()
        applyFilters()

        val updatedApp = _allApps.value.find { it.packageName == packageName } ?: return

        viewModelScope.launch {
            blockListDataStore.toggleBlockList(packageName, updatedApp.isBlocked)

            if (isVpnRunning()) {
                appContext.sendBroadcast(
                    Intent(SmartVpnService.UPDATE_BLOCK_LIST_ACTION)
                )
            }
        }
    }

    fun setAppLimit(packageName: String, limitGB: Double) {
        viewModelScope.launch {
            try {
                if (limitGB > 0) {
                    appLimitsDataStore.saveAppLimit(packageName, limitGB)
                    showSaveMessage("✅ Limit set to ${limitGB} GB")
                } else {
                    appLimitsDataStore.removeAppLimit(packageName)
                    showSaveMessage("✅ Limit removed")
                }

                _allApps.update { currentApps ->
                    currentApps.map { app ->
                        if (app.packageName == packageName) {
                            app.copy(
                                hasCustomLimit = limitGB > 0,
                                customLimitGB = limitGB
                            )
                        } else {
                            app
                        }
                    }
                }

                updateCounters()
                applyFilters()

                if (isVpnRunning()) {
                    appContext.sendBroadcast(
                        Intent(SmartVpnService.UPDATE_BLOCK_LIST_ACTION)
                    )
                }

            } catch (e: Exception) {
                showSaveMessage("❌ Failed to save limit")
            }
        }
    }

    private suspend fun showSaveMessage(message: String) {
        _saveMessage.value = message
        delay(2500)
        _saveMessage.value = null
    }

    private fun isVpnRunning(): Boolean {
        return appContext.getSharedPreferences("vpn_state", Context.MODE_PRIVATE)
            .getBoolean("is_running", false)
    }
}