package com.example.usageguard.ui.dashboard

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.NetworkMonitor
import com.example.usageguard.utils.NotificationHelper
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.delay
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
    private val networkMonitor = NetworkMonitor(context)
    private val notificationHelper = NotificationHelper(context)

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _vpnNeedsPermission = MutableStateFlow(false)
    val vpnNeedsPermission: StateFlow<Boolean> = _vpnNeedsPermission.asStateFlow()

    // ⭐ جديد: هل المستخدم على Mobile Data؟
    private val _isOnMobileData = MutableStateFlow(false)
    val isOnMobileData: StateFlow<Boolean> = _isOnMobileData.asStateFlow()

    // ⭐ عشان ما نبعتش Notification كل ثانية
    private var hasShownMobileDataWarning = false
    private var hasShownLimitWarning = false

    init {
        // ⭐ قراءة الـ Limit أولاً
        viewModelScope.launch {
            settingsDataStore.dataLimitGB.collect { limit ->
                _state.update { it.copy(limitGB = limit) }
                refreshDashboard()
            }
        }

        // ⭐ قراءة نسبة التنبيه
        viewModelScope.launch {
            settingsDataStore.alertThreshold.collect { threshold ->
                _state.update { it.copy(alertThreshold = threshold) }
            }
        }

        // ⭐⭐⭐ مراقبة نوع الشبكة وإرسال Notification
        viewModelScope.launch {
            networkMonitor.isOnMobileData.collect { isMobile ->
                _isOnMobileData.value = isMobile
                
                // ⭐ أول مرة ي-switch لـ Mobile Data → نبعت Notification
                if (isMobile && !hasShownMobileDataWarning) {
                    hasShownMobileDataWarning = true
                    notificationHelper.showMobileDataWarning(
                        usagePercent = if (_state.value.limitGB > 0) _state.value.totalUsedGB / _state.value.limitGB else 0.0,
                        limitGB = _state.value.limitGB,
                        usedGB = _state.value.totalUsedGB
                    )
                }
                
                // ⭐ لو رجع لـ WiFi → نسمح نبعت التاني لما يرجع Mobile Data
                if (!isMobile) {
                    hasShownMobileDataWarning = false
                }
            }
        }
    }

    fun refreshDashboard() {
        _hasPermission.value = PermissionUtils.hasUsageAccessPermission(context)

        if (_hasPermission.value) {
            loadRealData()
        } else {
            loadDummyData()
        }
    }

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

                    // ⭐⭐⭐ تحقق من الـ Threshold وإرسال Warning
                    checkAndSendLimitWarning(bytesToGB(totalBytes))

                }
            } catch (e: Exception) {
                loadDummyData()
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ⭐⭐⭐ تحقق هل وصل الـ Usage للـ Threshold
    private fun checkAndSendLimitWarning(usedGB: Double) {
        val limitGB = _state.value.limitGB
        val threshold = _state.value.alertThreshold
        
        if (limitGB <= 0) return

        val usagePercent = usedGB / limitGB

        // ⭐ لو وصل للـ Threshold (مثلاً 80%) ومش بعتنا قبل كده
        if (usagePercent >= threshold && !hasShownLimitWarning) {
            hasShownLimitWarning = true
            
            notificationHelper.showLimitWarningNotification(
                usedGB = usedGB,
                limitGB = limitGB,
                threshold = (threshold * 100).toInt()
            )
        }

        // ⭐ لو وصل للـ 100%
        if (usagePercent >= 1.0) {
            notificationHelper.showLimitReachedNotification(
                usedGB = usedGB,
                limitGB = limitGB
            )
        }

        // ⭐ لو نزل تحت الـ Threshold (مثلاً عمل Reset)
        if (usagePercent < threshold) {
            hasShownLimitWarning = false
        }
    }

    // ⭐⭐⭐ دالة لإرسال Mobile Data Warning يدوياً
    fun sendMobileDataWarning() {
        notificationHelper.showMobileDataWarning(
            usagePercent = if (_state.value.limitGB > 0) _state.value.totalUsedGB / _state.value.limitGB else 0.0,
            limitGB = _state.value.limitGB,
            usedGB = _state.value.totalUsedGB
        )
    }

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

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }

        viewModelScope.launch {
            delay(700)
            syncVpnState()
        }
    }

    private fun stopVpnService() {
        val intent = Intent(context, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_STOP
        }

        context.startService(intent)

        viewModelScope.launch {
            delay(300)
            syncVpnState()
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

    private fun syncVpnState() {
        val running = context
            .getSharedPreferences("vpn_state", Context.MODE_PRIVATE)
            .getBoolean("is_running", false)

        _state.update {
            it.copy(isVpnEnabled = running, isRunning = running)
        }
    }

    private fun bytesToGB(bytes: Long): Double {
        return bytes / (1024.0 * 1024.0 * 1024.0)
    }

    private fun loadDummyData() {
        _state.update { current ->
            DashboardState(
                totalUsedGB = 1.4,
                limitGB = current.limitGB,
                isVpnEnabled = current.isVpnEnabled,
                isRunning = current.isRunning,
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
