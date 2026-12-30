package com.example.usageguard.ui.dashboard

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.NetworkPolicyDataStore
import com.example.usageguard.data.model.NetworkPolicy
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.R
import com.example.usageguard.ui.apps.AppItem
import com.example.usageguard.ui.settings.BlockMode
import com.example.usageguard.ui.settings.LimitPeriod
import com.example.usageguard.utils.BillingCycle
import com.example.usageguard.utils.UsageAnalytics
import com.example.usageguard.utils.LimitEvaluator
import com.example.usageguard.utils.NetworkMonitor
import com.example.usageguard.utils.NotificationHelper
import com.example.usageguard.utils.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class DashboardViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val repository = DataUsageRepository(context)
    private val settingsDataStore = SettingsDataStore(context)
    private val blockListDataStore = BlockListDataStore(context)
    private val networkPolicyStore = NetworkPolicyDataStore(context)
    private val appLimitsDataStore = com.example.usageguard.data.AppLimitsDataStore(context)
    private val networkMonitor = NetworkMonitor(context)

    companion object {
        /** أقل استهلاك يستاهل تنبيه في "التنبيهات الأخيرة" */
        private const val MIN_ALERT_BYTES = 10L * 1024 * 1024

        /** ميلي ثانية في اليوم — لقراءة آخر 7 أيام */
        private const val DAY_MS = 24L * 60 * 60 * 1000

        /** بايت في الجيجا */
        private const val GB = 1024.0 * 1024.0 * 1024.0
    }
    private val notificationHelper = NotificationHelper(context)

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _vpnNeedsPermission = MutableStateFlow(false)
    val vpnNeedsPermission: StateFlow<Boolean> = _vpnNeedsPermission.asStateFlow()

    private val _shieldNotice = MutableStateFlow<Boolean?>(null)
    /** تأكيد تشغيل/إيقاف الدرع: true = اتشغّل، false = اتوقف. بيتفضى بعد ما يتعرض */
    val shieldNotice: StateFlow<Boolean?> = _shieldNotice.asStateFlow()

    private val _blockMessage = MutableStateFlow<String?>(null)
    /** رسالة الحجب (Toast) — بتتفضى بعد ما تتقرأ */
    val blockMessage: StateFlow<String?> = _blockMessage.asStateFlow()

    private val _isOnMobileData = MutableStateFlow(false)
    val isOnMobileData: StateFlow<Boolean> = _isOnMobileData.asStateFlow()

    private var hasShownMobileDataWarning = false
    private var hasShownLimitWarning = false

    /** آخر دورة شفناها — عشان نرجّع أعلام التنبيه عند بداية دورة جديدة */
    private var lastCycleStart: Long = 0L

    init {
        // ⭐ قراءة كل الإعدادات بطريقة Type-Safe
        viewModelScope.launch {
            combine(
                settingsDataStore.dataLimitGB,
                settingsDataStore.alertThreshold,
                settingsDataStore.limitPeriod,
                settingsDataStore.billingCycleStartDay,
                settingsDataStore.blockMode
            ) { limit, threshold, period, startDay, mode ->
                
                val cycleStart = calculateCycleStart(period, startDay)
                val daysRemaining = calculateDaysRemaining(period, startDay)

                _state.update {
                    it.copy(
                        limitGB = limit,
                        alertThreshold = threshold,
                        limitPeriod = getPeriodFromString(period),
                        billingCycleStartDay = startDay,
                        currentCycleStart = cycleStart,
                        daysRemaining = daysRemaining,
                        blockMode = getBlockModeFromString(mode)
                    )
                }
                // ⭐ نعمل Refresh للبيانات بعدها
                refreshDashboard()
            }.collect {}
        }

        // ⭐ مراقبة الشبكة
        viewModelScope.launch {
            networkMonitor.isOnMobileData.collect { isMobile ->
                _isOnMobileData.value = isMobile

                if (isMobile && !hasShownMobileDataWarning) {
                    hasShownMobileDataWarning = true
                    notificationHelper.showMobileDataWarning(
                        usagePercent = if (_state.value.limitGB > 0) _state.value.totalUsedGB / _state.value.limitGB else 0.0,
                        limitGB = _state.value.limitGB,
                        usedGB = _state.value.totalUsedGB
                    )
                }

                if (!isMobile) {
                    hasShownMobileDataWarning = false
                }
            }
        }
    }

    // ============================================
    // ⭐ Billing Cycle Calculations
    // ============================================

    private fun calculateCycleStart(periodStr: String, startDay: Int): Long {
        val calendar = Calendar.getInstance()
        
        return when (periodStr) {
            "DAILY" -> {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                calendar.timeInMillis
            }
            "WEEKLY" -> {
                val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                val daysToSubtract = when (dayOfWeek) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> 0
                }
                calendar.add(Calendar.DAY_OF_YEAR, -daysToSubtract)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                calendar.timeInMillis
            }
            else -> {
                val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
                if (currentDay < startDay) {
                    calendar.add(Calendar.MONTH, -1)
                }
                calendar.set(Calendar.DAY_OF_MONTH, startDay)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                calendar.timeInMillis
            }
        }
    }

    private fun calculateDaysRemaining(periodStr: String, startDay: Int): Int {
        val calendar = Calendar.getInstance()
        
        return when (periodStr) {
            "DAILY" -> 1
            "WEEKLY" -> {
                val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                val daysToSunday = when (dayOfWeek) {
                    Calendar.SUNDAY -> 0
                    Calendar.MONDAY -> 6
                    Calendar.TUESDAY -> 5
                    Calendar.WEDNESDAY -> 4
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 2
                    Calendar.SATURDAY -> 1
                    else -> 0
                }
                daysToSunday + 1
            }
            else -> {
                val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
                val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                (maxDay - currentDay) + 1
            }
        }
    }

    private fun getPeriodFromString(period: String): LimitPeriod {
        return try {
            LimitPeriod.valueOf(period)
        } catch (e: Exception) {
            LimitPeriod.DAILY
        }
    }

    private fun getBlockModeFromString(mode: String): BlockMode {
        return try {
            BlockMode.valueOf(mode)
        } catch (e: Exception) {
            BlockMode.TOP_3
        }
    }

    // ============================================
    // Rest of Dashboard Functions
    // ============================================

    fun refreshDashboard() {
        _hasPermission.value = PermissionUtils.hasUsageAccessPermission(context)

        if (_hasPermission.value) {
            loadRealData()
        } else {
            // ⭐ من غير صلاحية الاستخدام مفيش أرقام حقيقية، فمنعرضش أرقام وهمية
            showEmptyState()
        }
    }

    private fun loadRealData() {
        viewModelScope.launch {
            _isLoading.value = true

            try {
                val period = settingsDataStore.limitPeriod.first()
                val startDay = settingsDataStore.billingCycleStartDay.first()
                val cycleStart = BillingCycle.startMillis(period, startDay)
                val now = System.currentTimeMillis()

                // ⭐ دورة جديدة = تنبيهات جديدة
                if (lastCycleStart != cycleStart) {
                    lastCycleStart = cycleStart
                    hasShownLimitWarning = false
                    hasShownMobileDataWarning = false
                }

                val limits = appLimitsDataStore.allLimitsWithState.first()

                // قراءة الإحصائيات على IO (مش على الـmain thread)
                val snapshot = withContext(Dispatchers.IO) {
                    val cycleApps = repository.getAppsDataUsage(cycleStart, includeWifi = false).first()
                    val todayApps = repository.getAppsDataUsage().first()
                    val mobileBytes = repository.getMobileUsageBytes(cycleStart, now)
                    val wifiBytes = repository.getWifiUsageBytes(cycleStart, now)

                    // ⭐ آخر 7 أيام: مين بياكل الباقة + الرسم البياني (أرقام حقيقية)
                    val weekStart = now - 7L * DAY_MS
                    val weekApps = repository.getAppsDataUsage(weekStart, includeWifi = true).first()
                    val weekMobile = repository.getPerAppUsage(weekStart, now, includeWifi = false)
                    val daily = (6 downTo 0).map { back ->
                        val dayStart = startOfDayMillis(now - back * DAY_MS)
                        repository.getTotalUsageBytes(dayStart, dayStart + DAY_MS)
                    }

                    Snapshot(
                        cycleApps = cycleApps,
                        todayApps = todayApps,
                        mobileBytes = mobileBytes,
                        wifiBytes = wifiBytes,
                        weekApps = weekApps,
                        weekMobileBytes = weekMobile,
                        dailyBytes = daily,
                        limits = limits
                    )
                }

                val cycleApps = snapshot.cycleApps
                val totalBytes = cycleApps.sumOf { it.usageBytes }
                val todayBytes = snapshot.todayApps.sumOf { it.usageBytes }
                val videoBytes = cycleApps.filter { it.isVideoApp }.sumOf { it.usageBytes }
                val otherBytes = (totalBytes - videoBytes).coerceAtLeast(0L)

                // ⭐ التنبيهات لأي تطبيق استهلك 10 ميجا أو أكتر بس (كانت بتطلع لتطبيقات 0 ميجا)
                val alerts = cycleApps
                    .filter { it.usageBytes >= MIN_ALERT_BYTES }
                    .take(3)
                    .map { app ->
                        val appGB = bytesToGB(app.usageBytes)
                        val appMB = (app.usageBytes / (1024.0 * 1024.0)).toInt()
                        AppAlert(
                            appName = app.name,
                            packageName = app.packageName,
                            iconRes = null,
                            alertMessage = if (app.isVideoApp) {
                                context.getString(R.string.dash_alert_high_usage)
                            } else {
                                context.getString(R.string.dash_alert_mb_used, appMB)
                            },
                            timeAgo = context.getString(R.string.dash_today_label),
                            severity = when {
                                appGB > 0.5 -> AlertSeverity.CRITICAL
                                else -> AlertSeverity.WARNING
                            }
                        )
                    }

                // ⭐ التحليل: كله محسوب من البيانات الحقيقية
                val limitBytes = (_state.value.limitGB * GB).toLong()
                val elapsedDays = BillingCycle.elapsedDays(cycleStart, now)
                val daysLeft = _state.value.daysRemaining
                val cycleDays = (elapsedDays + daysLeft).coerceAtLeast(1)

                val avgDaily = UsageAnalytics.averageOf(snapshot.dailyBytes)
                val sustainable = UsageAnalytics.sustainableDailyBytes(limitBytes, cycleDays)
                val delta = UsageAnalytics.deltaPercent(avgDaily, sustainable)
                val remainingBytes = (limitBytes - totalBytes).coerceAtLeast(0L)
                val toEmpty = UsageAnalytics.daysToEmpty(remainingBytes, avgDaily)
                val early = UsageAnalytics.daysEarly(daysLeft, toEmpty)

                val topApps = snapshot.weekApps
                    .filter { it.usageBytes > 0L }
                    .sortedByDescending { it.usageBytes }
                    .take(3)
                    .map {
                        TopAppUsage(
                            name = it.name,
                            packageName = it.packageName,
                            bytes = it.usageBytes,
                            mobileBytes = snapshot.weekMobileBytes[it.packageName] ?: 0L
                        )
                    }

                val limitRows = snapshot.limits.entries
                    .filter { it.value.limitGB > 0.0 }
                    .sortedByDescending { it.value.limitGB }
                    .take(4)
                    .map { (pkg, st) ->
                        val todayApp = snapshot.todayApps.firstOrNull { it.packageName == pkg }
                        val name = todayApp?.name
                            ?: snapshot.weekApps.firstOrNull { it.packageName == pkg }?.name
                            ?: pkg.substringAfterLast('.')
                        AppLimitRow(
                            name = name,
                            packageName = pkg,
                            limitGB = st.limitGB,
                            usedTodayBytes = todayApp?.usageBytes ?: 0L
                        )
                    }

                _state.update { currentState ->
                    currentState.copy(
                        totalUsedGB = bytesToGB(totalBytes),
                        todayUseGB = bytesToGB(todayBytes),
                        videoUseGB = bytesToGB(videoBytes),
                        otherUseGB = bytesToGB(otherBytes),
                        mobileUseGB = bytesToGB(snapshot.mobileBytes),
                        wifiUseGB = bytesToGB(snapshot.wifiBytes),
                        recentAlerts = alerts,
                        topApps = topApps,
                        dailyBytes = snapshot.dailyBytes,
                        avgDailyBytes = avgDaily,
                        deltaPercent = delta,
                        daysToEmpty = toEmpty,
                        daysEarly = early,
                        elapsedDays = elapsedDays,
                        limitRows = limitRows
                    )
                }

                checkAndSendLimitWarning(bytesToGB(totalBytes), cycleApps, cycleStart)
            } catch (e: Exception) {
                showEmptyState()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private data class Snapshot(
        val cycleApps: List<AppItem>,
        val todayApps: List<AppItem>,
        val mobileBytes: Long,
        val wifiBytes: Long,
        val weekApps: List<AppItem>,
        val weekMobileBytes: Map<String, Long>,
        val dailyBytes: List<Long>,
        val limits: Map<String, com.example.usageguard.data.AppLimitsDataStore.AppLimitState>
    )

    private fun startOfDayMillis(millis: Long): Long =
        (Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }).timeInMillis

    private fun checkAndSendLimitWarning(
        usedGB: Double,
        apps: List<AppItem>,
        cycleStart: Long
    ) {
        val limitGB = _state.value.limitGB
        val threshold = _state.value.alertThreshold

        if (limitGB <= 0) return

        val usagePercent = usedGB / limitGB

        if (usagePercent >= threshold && !hasShownLimitWarning) {
            hasShownLimitWarning = true
            notificationHelper.showLimitWarningNotification(
                usedGB = usedGB,
                limitGB = limitGB,
                threshold = (threshold * 100).toInt(),
                topApps = apps,
                daysUntilEmpty = LimitEvaluator.daysUntilLimit(
                    usedGB = usedGB,
                    limitGB = limitGB,
                    elapsedDays = BillingCycle.elapsedDays(cycleStart)
                )
            )
        }

        if (usagePercent >= 1.0) {
            notificationHelper.showLimitReachedNotification(
                usedGB = usedGB,
                limitGB = limitGB
            )
        }

        if (usagePercent < threshold) {
            hasShownLimitWarning = false
        }
    }

    fun sendMobileDataWarning() {
        notificationHelper.showMobileDataWarning(
            usagePercent = if (_state.value.limitGB > 0) _state.value.totalUsedGB / _state.value.limitGB else 0.0,
            limitGB = _state.value.limitGB,
            usedGB = _state.value.totalUsedGB
        )
    }

    /** "احجب أعلى تطبيق" من الداشبورد */
    fun blockTopAppNow() {
        viewModelScope.launch {
            val blocked = try {
                com.example.usageguard.utils.QuickBlock.blockTopApp(context)
            } catch (e: Exception) {
                null
            }
            _blockMessage.value = blocked?.let { context.getString(R.string.blocked_toast, it.name) }
                ?: context.getString(R.string.blocked_none)
            refreshDashboard()
        }
    }

    fun consumeBlockMessage() { _blockMessage.value = null }

    fun toggleVpn() {
        val currentState = _state.value.isVpnEnabled
        if (!currentState) startVpnService() else stopVpnService()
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
        viewModelScope.launch { delay(700); syncVpnState() }
    }

    private fun stopVpnService() {
        val intent = Intent(context, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_STOP
        }
        context.startService(intent)
        viewModelScope.launch { delay(300); syncVpnState() }
    }

    fun onVpnPermissionGranted() { _vpnNeedsPermission.value = false; startVpnService() }
    fun onVpnPermissionDenied() {
        _vpnNeedsPermission.value = false
        _state.update { it.copy(isVpnEnabled = false, isRunning = false) }
    }

    private fun syncVpnState() {
        val running = context.getSharedPreferences("vpn_state", Context.MODE_PRIVATE)
            .getBoolean("is_running", false)
        val wasRunning = _state.value.isVpnEnabled
        _state.update { it.copy(isVpnEnabled = running, isRunning = running) }
        // ⭐ تأكيد واضح للمستخدم إن الدرع اتشغّل فعلاً أو اتوقف
        if (running != wasRunning) _shieldNotice.value = running
    }

    private fun bytesToGB(bytes: Long): Double = bytes / (1024.0 * 1024.0 * 1024.0)

    // ⭐ تنفيذ البلوك لتطبيق معين
    fun blockSpecificApp(packageName: String) {
        viewModelScope.launch {
            blockListDataStore.addToBlockList(packageName)
        }
    }

    // ⭐ WiFi Only: كانت بتضيف التطبيق للـblock list (يعني بتقفله خالص)،
    // الصح إنها تحط network policy = WIFI_ONLY
    fun setAppWifiOnly(packageName: String) {
        viewModelScope.launch {
            networkPolicyStore.setPolicy(packageName, NetworkPolicy.WIFI_ONLY)
        }
    }

    /**
     * مفيش صلاحية Usage Access (أو القراءة فشلت): منصفّرش الأرقام كلها بصفر
     * بدل ما نعرض استهلاك وهمي (كان بيعرض 1.4 GB وYouTube/TikTok كأنهم حقيقيين).
     */
    private fun showEmptyState() {
        _state.update { current ->
            current.copy(
                totalUsedGB = 0.0,
                todayUseGB = 0.0,
                videoUseGB = 0.0,
                otherUseGB = 0.0,
                mobileUseGB = 0.0,
                wifiUseGB = 0.0,
                recentAlerts = emptyList()
            )
        }
    }
}
