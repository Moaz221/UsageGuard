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
                    // ⭐ مفيش داتا وهمية: من غير صلاحية بنعرض حالة فاضية
                    showEmptyState()
                }
            } catch (e: Exception) {
                showEmptyState()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun loadRealDataInternal() {
        val blockedPackages = blockListDataStore.blockedPackages.first()
        val allLimits = appLimitsDataStore.allAppLimits.first()
        // ⭐ نفس أساس الباقة: بيانات الموبايل بس (هي اللي بتتحسب على الحد)
        val realApps = repository
            .getAppsDataUsage(startOfTodayMillis(), includeWifi = false)
            .first()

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

    private fun startOfTodayMillis(): Long =
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun showEmptyState() {
        _allApps.value = emptyList()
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