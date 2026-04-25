package com.example.usageguard.ui.dashboard

import android.app.Application
import android.content.Intent
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val repository = DataUsageRepository(context)
    private val settingsDataStore = SettingsDataStore(context)

    // ⭐ حالة الـ Dashboard
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    // ⭐ حالة الصلاحية
    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    // ⭐ حالة التحميل
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ⭐ لعمل Update للـ UI عن حالة الـ VPN
    private val _vpnNeedsPermission = MutableStateFlow(false)
    val vpnNeedsPermission: StateFlow<Boolean> = _vpnNeedsPermission.asStateFlow()

    init {
        // ⭐ قراءة الـ Limit أولاً
        viewModelScope.launch {
            settingsDataStore.dataLimit.collect { limit ->
                _state.update { it.copy(limitGB = limit) }
                refreshDashboard() // نحدث البيانات بعد ما نعرف الـ Limit
            }
        }

        // ⭐ قراءة نسبة التنبيه
        viewModelScope.launch {
            settingsDataStore.alertThreshold.collect { threshold ->
                // نستخدمها لاحقاً في تحديد لون الـ Gauge أو التنبيهات
            }
        }
    }

    // ============================================
    // ⭐ تحديث البيانات
    // ============================================
    fun refreshDashboard() {
        _hasPermission.value = PermissionUtils.hasUsageAccessPermission(context)

        if (_hasPermission.value) {
            loadRealData()
        } else {
            loadDummyData()
        }
    }

    // ============================================
    // ⭐ جلب البيانات الحقيقية
    // ============================================
    private fun loadRealData() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                repository.getAppsDataUsage().collect { appsList ->

                    val totalBytes = appsList.sumOf { it.usageBytes }
                    val videoBytes = appsList
                        .filter { it.isVideoApp }
                        .sumOf { it.usageBytes }
                    val otherBytes = totalBytes - videoBytes

                    // ⭐ حساب التنبيهات من التطبيقات المستهلكة
                    val alerts = appsList.take(3).map { app ->
                        val appGB = bytesToGB(app.usageBytes)
                        AppAlert(
                            appName = app.name,
                            packageName = app.packageName,
                            iconRes = null,
                            alertMessage = if (app.isVideoApp) {
                                "high usage alert"
                            } else {
                                "${"%.0f".format(appGB * 1024)} MB used"
                            },
                            timeAgo = app.lastUsed,
                            severity = when {
                                appGB > 0.5 -> AlertSeverity.CRITICAL
                                appGB > 0.2 -> AlertSeverity.WARNING
                                else -> AlertSeverity.WARNING
                            }
                        )
                    }

                    _state.update { currentState ->
                        currentState.copy(
                            totalUsedGB = bytesToGB(totalBytes),
                            todayUseGB = bytesToGB(totalBytes),
                            videoUseGB = bytesToGB(videoBytes),
                            otherUseGB = bytesToGB(otherBytes),
                            recentAlerts = alerts
                        )
                    }
                }
            } catch (e: Exception) {
                loadDummyData()
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ============================================
    // ⭐ تشغيل / إيقاف الـ VPN (Kill Switch)
    // ============================================
    fun toggleVpn() {
        val currentState = _state.value.isVpnEnabled

        if (!currentState) {
            startVpnService()
        } else {
            stopVpnService()
        }
    }

    private fun startVpnService() {
        val vpnIntent = VpnService.prepare(context)

        if (vpnIntent != null) {
            _vpnNeedsPermission.value = true
            return
        }

        val intent = Intent(context, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_START
        }
        
        // استخدام startForegroundService للخدمات التي تعمل في الواجهة
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }

        _state.update {
            it.copy(isVpnEnabled = true, isRunning = true)
        }
    }

    private fun stopVpnService() {
        val intent = Intent(context, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_STOP
        }
        context.startService(intent)

        _state.update {
            it.copy(isVpnEnabled = false, isRunning = false)
        }
    }

    fun onVpnPermissionGranted() {
        _vpnNeedsPermission.value = false
        startVpnService()
    }

    fun onVpnPermissionDenied() {
        _vpnNeedsPermission.value = false
        _state.update {
            it.copy(isVpnEnabled = false, isRunning = false)
        }
    }

    private fun bytesToGB(bytes: Long): Double {
        return bytes / (1024.0 * 1024.0 * 1024.0)
    }

    private fun loadDummyData() {
        _state.update {
            DashboardState(
                totalUsedGB = 1.4,
                limitGB = it.limitGB, // استخدم الليميت الحالي من الستيت
                isVpnEnabled = false,
                isRunning = false,
                todayUseGB = 1.4,
                videoUseGB = 0.9,
                otherUseGB = 0.5,
                recentAlerts = listOf(
                    AppAlert(
                        appName = "YouTube",
                        packageName = "com.google.android.youtube",
                        iconRes = null,
                        alertMessage = "high usage alert",
                        timeAgo = "10 mins ago",
                        severity = AlertSeverity.WARNING
                    ),
                    AppAlert(
                        appName = "TikTok",
                        packageName = "com.zhiliaoapp.musically",
                        iconRes = null,
                        alertMessage = "video streaming blocked",
                        timeAgo = "2 hours ago",
                        severity = AlertSeverity.CRITICAL
                    )
                )
            )
        }
    }
}
