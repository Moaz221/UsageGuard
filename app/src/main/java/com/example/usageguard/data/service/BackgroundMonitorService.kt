package com.example.usageguard.data.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.net.VpnService
import com.example.usageguard.R
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.BlockReason
import com.example.usageguard.data.InsightsDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.AchievementTracker
import com.example.usageguard.utils.BillingCycle
import com.example.usageguard.utils.InsightsEngine
import com.example.usageguard.utils.LimitEvaluator
import com.example.usageguard.utils.NotificationHelper
import com.example.usageguard.utils.SmartNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BackgroundMonitorService : Service() {
    /** ⭐ الإشعارات بلغة التطبيق حتى لو الموبايل بلغة تانية */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.example.usageguard.utils.AppLocale.wrap(base))
    }


    companion object {
        const val TAG = "BgMonitorService"
        const val ACTION_START = "ACTION_START_MONITOR"
        const val ACTION_STOP = "ACTION_STOP_MONITOR"
        const val USAGE_CHECK_INTERVAL_MS = 30_000L
        private const val SHIELD_SUGGEST_THRESHOLD = 0.5
        private const val SHIELD_SUGGEST_COOLDOWN_MS = 12 * 60 * 60 * 1000L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var insightsJob: Job? = null

    private val notificationHelper by lazy { NotificationHelper(applicationContext) }
    private val settingsStore by lazy { SettingsDataStore(applicationContext) }
    private val usageRepository by lazy { DataUsageRepository(applicationContext) }
    private val blockListDataStore by lazy { BlockListDataStore(applicationContext) }

    private val achievementTracker by lazy { AchievementTracker(applicationContext) }
    private val insightsEngine by lazy {
        InsightsEngine(applicationContext, usageRepository, settingsStore)
    }
    private val smartNotifier by lazy { SmartNotificationHelper(applicationContext) }
    private val insightsStore by lazy { InsightsDataStore(applicationContext) }

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private var isOnMobileData = false
    private var hasShownMobileDataWarning = false
    private var hasShownLimitWarning = false

    /** آخر دورة شفناها — عشان التنبيهات ترجع تشتغل في الدورة الجديدة */
    private var lastCycleStart: Long = 0L
    private var lastCheckPercent = 0.0
    private var lastShieldSuggestionAt = 0L

    // ⭐ جديد: نخزن آخر قيمة للـ flag
    @Volatile
    private var mobileDataWarningCurrentlyEnabled = true

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "✅ Background Monitor Service Created")
        observeSettingsChanges()
        observeMobileDataWarningFlag() // ⭐ جديد
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                return START_NOT_STICKY
            }
            else -> startMonitoring()
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        val notification = notificationHelper.getBgMonitorNotification(getString(R.string.notif_bg_init))
        startForegroundCompat(notification)

        registerNetworkCallback()
        startUsageMonitorLoop()
        startInsightsMonitor()
        Log.d(TAG, "🚀 Background monitoring started")
    }

    /**
     * لازم نمرر نوع الـforeground service صريح على Android 14+،
     * والنوع هنا specialUse (مش dataSync) عشان مانقعش في حد الـ6 ساعات بتاع Android 15.
     */
    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIFICATION_BG_MONITOR,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_BG_MONITOR, notification)
        }
    }

    /**
     * Android 15+: النظام بينادي هنا لو الخدمة عدّت الوقت المسموح.
     * لازم نقفل نفسنا فوراً وإلا النظام بيرمي RemoteServiceException.
     */
    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "⏱️ Foreground service timeout - stopping monitor")
        stopMonitoring()
    }

    private fun observeSettingsChanges() {
        settingsStore.dataLimitGB
            .onEach { limit ->
                Log.d(TAG, "⚙️ Data limit updated: $limit GB")
                checkLimitAndNotify()
            }
            .launchIn(serviceScope)
    }

    // ⭐⭐⭐ الإصلاح الأساسي: مراقبة الـ flag وإلغاء الإشعار لما يتقفل
    private fun observeMobileDataWarningFlag() {
        settingsStore.mobileDataWarningEnabled
            .distinctUntilChanged()
            .onEach { enabled ->
                mobileDataWarningCurrentlyEnabled = enabled
                Log.d(TAG, "🔔 Mobile Data Warning toggle changed: $enabled")

                if (!enabled) {
                    // ✅ المستخدم قفل الـ toggle → اقفل الإشعار فوراً
                    notificationHelper.cancelNotification(NotificationHelper.NOTIFICATION_MOBILE_DATA)
                    hasShownMobileDataWarning = false
                    Log.d(TAG, "❌ Mobile Data Warning cancelled by user")
                } else {
                    // ✅ المستخدم فتح الـ toggle → reset
                    hasShownMobileDataWarning = false
                    // لو على Mobile Data دلوقتي، اعرض الإشعار
                    if (isOnMobileData) {
                        checkAndSendMobileDataWarning()
                    }
                }
            }
            .launchIn(serviceScope)
    }

    /**
     * ⭐ Data Shield: لما الإعداد يبقى مفعّل، الحماية بتشتغل تلقائي على الموبايل
     * وبتقف على الواي فاي (نفس اللي مكتوب تحت الزرار في الإعدادات).
     */
    private fun applyDataShield(nowOnMobile: Boolean) {
        serviceScope.launch {
            try {
                val enabled = settingsStore.dataShieldEnabled.first()
                if (!enabled) return@launch

                if (nowOnMobile) {
                    if (VpnService.prepare(applicationContext) == null) {
                        startShield()
                    } else {
                        Log.w(TAG, "Data Shield: محتاج إذن الـVPN من التطبيق مرة واحدة")
                    }
                } else {
                    stopShield()
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Data Shield error: ${e.message}")
            }
        }
    }

    private fun startShield() {
        val intent = Intent(this, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_START
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            Log.d(TAG, "🛡️ Data Shield started (mobile data)")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Data Shield start failed: ${e.message}")
        }
    }

    private fun stopShield() {
        val intent = Intent(this, SmartVpnService::class.java).apply {
            action = SmartVpnService.ACTION_STOP
        }
        try {
            startService(intent)
            Log.d(TAG, "🛡️ Data Shield stopped (WiFi)")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Data Shield stop failed: ${e.message}")
        }
    }

    private fun registerNetworkCallback() {
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val isMobile = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                val nowOnMobile = isMobile && !isWifi

                if (nowOnMobile && !isOnMobileData) {
                    isOnMobileData = true
                    Log.d(TAG, "📶 Mobile Data DETECTED!")
                    checkAndSendMobileDataWarning()
                }

                if (!nowOnMobile && isOnMobileData) {
                    isOnMobileData = false
                    hasShownMobileDataWarning = false
                    Log.d(TAG, "📶 Switched back to WiFi")
                    notificationHelper.updateBgMonitorNotification(getString(R.string.notif_bg_wifi))
                }
            }

            override fun onLost(network: Network) {
                val activeNetwork = connectivityManager?.activeNetwork
                val activeCaps = connectivityManager?.getNetworkCapabilities(activeNetwork)

                val stillOnMobile = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true &&
                        activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI).not()

                if (!stillOnMobile && isOnMobileData) {
                    isOnMobileData = false
                    hasShownMobileDataWarning = false
                    notificationHelper.updateBgMonitorNotification(getString(R.string.notif_bg_network_lost))
                }
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        try {
            val cb = networkCallback ?: return
            connectivityManager?.registerNetworkCallback(request, cb)
            Log.d(TAG, "📡 Network callback registered")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to register network callback: ${e.message}")
        }
    }

    private fun checkAndSendMobileDataWarning() {
        serviceScope.launch {
            // ⭐ شيك الأول لو الـ flag مقفول
            val enabled = settingsStore.mobileDataWarningEnabled.first()
            if (!enabled) {
                Log.d(TAG, "🔕 Mobile Data Warning disabled by user. Skipping.")
                return@launch
            }

            if (hasShownMobileDataWarning) return@launch
            hasShownMobileDataWarning = true

            try {
                val limitGB = settingsStore.dataLimitGB.first()
                val period = settingsStore.limitPeriod.first()
                val cycleStartDay = settingsStore.billingCycleStartDay.first()
                val cycleStart = BillingCycle.startMillis(period, cycleStartDay)
                val appsUsage = usageRepository
                    .getAppsDataUsage(cycleStart, includeWifi = false)
                    .first()
                val totalBytes = appsUsage.sumOf { it.usageBytes }
                val usedGB = totalBytes / (1024.0 * 1024.0 * 1024.0)
                val percent = if (limitGB > 0) usedGB / limitGB else 0.0

                notificationHelper.showMobileDataWarning(
                    usagePercent = percent,
                    limitGB = limitGB,
                    usedGB = usedGB
                )

                // ⭐ Update foreground بس لو الـ flag مفتوح
                if (mobileDataWarningCurrentlyEnabled) {
                    notificationHelper.updateBgMonitorNotification(
                        getString(R.string.notif_usage_gb_used, String.format(java.util.Locale.US, "%.2f", usedGB))
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error sending mobile data warning: ${e.message}")
            }
        }
    }

    private fun startUsageMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                try {
                    checkLimitAndNotify()
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Usage check error: ${e.message}")
                }
                // ⭐ بنحترم الـinterval اللي المستخدم ظابطه (افتراضي 30 ثانية)
                val seconds = settingsStore.backgroundMonitorIntervalSeconds.first()
                delay(seconds.coerceIn(15, 300) * 1000L)
            }
        }
    }

    private suspend fun checkLimitAndNotify() {
        try {
            val limitGB = settingsStore.dataLimitGB.first()
            val threshold = settingsStore.alertThreshold.first()
            val autoBlock = settingsStore.autoBlockEnabled.first()
            val period = settingsStore.limitPeriod.first()
            val cycleStartDay = settingsStore.billingCycleStartDay.first()

            if (limitGB <= 0) return

            // ⭐ الموبايل بس، ومن بداية دورة الفاتورة (مش استهلاك اليوم مع الواي فاي)
            val cycleStart = BillingCycle.startMillis(period, cycleStartDay)

            // ⭐ دورة جديدة = تنبيه جديد
            if (lastCycleStart != cycleStart) {
                lastCycleStart = cycleStart
                hasShownLimitWarning = false
                hasShownMobileDataWarning = false
            }

            val appsUsage = usageRepository
                .getAppsDataUsage(cycleStart, includeWifi = false)
                .first()
            val totalBytes = appsUsage.sumOf { it.usageBytes }
            val usedGB = totalBytes / (1024.0 * 1024.0 * 1024.0)
            val percent = usedGB / limitGB
            lastCheckPercent = percent

            notificationHelper.updateBgMonitorNotification(
                "${String.format(java.util.Locale.US, "%.2f", usedGB)} / " +
                    "${String.format(java.util.Locale.US, "%.1f", limitGB)} " +
                    "${getString(R.string.unit_gb)} (${(percent * 100).toInt().coerceIn(0, 100)}%)"
            )

            if (percent >= threshold && !hasShownLimitWarning) {
                hasShownLimitWarning = true
                notificationHelper.showLimitWarningNotification(
                    usedGB = usedGB,
                    limitGB = limitGB,
                    threshold = (threshold * 100).toInt(),
                    topApps = appsUsage,
                    daysUntilEmpty = LimitEvaluator.daysUntilLimit(
                        usedGB = usedGB,
                        limitGB = limitGB,
                        elapsedDays = BillingCycle.elapsedDays(cycleStart)
                    )
                )
            }

            if (percent >= 1.0) {
                notificationHelper.showLimitReachedNotification(usedGB, limitGB)
                if (autoBlock && appsUsage.isNotEmpty()) {
                    val blockMode = settingsStore.blockMode.first()
                    val blockedPackages = blockListDataStore.blockedPackages.first()

                    val candidates = LimitEvaluator.selectAutoBlock(
                        apps = appsUsage,
                        mode = blockMode,
                        protectedPackages = emptySet(),
                        alreadyBlocked = blockedPackages,
                        selfPackage = packageName
                    )

                    candidates.forEach { app ->
                        blockListDataStore.addToBlockList(app.packageName, BlockReason.LIMIT)
                        notificationHelper.showAppBlockedNotification(app.name, limitGB)
                    }
                }
            }

            if (percent < threshold) {
                hasShownLimitWarning = false
            }

            // ⭐ لو على الموبايل والاستهلاك عالي والحماية مش شغالة: نبعت إشعار يبدأ بالسبب
            maybeSuggestShield(percent)
        } catch (e: kotlinx.coroutines.CancellationException) {
            // ✅ متجاهلش الـ cancellation - ده عادي
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "❌ checkLimitAndNotify error: ${e.message}")
        }
    }

    private fun isShieldRunning(): Boolean =
        getSharedPreferences("vpn_state", MODE_PRIVATE).getBoolean("is_running", false)

    private fun maybeSuggestShield(percent: Double) {
        if (!isOnMobileData) return
        if (percent < SHIELD_SUGGEST_THRESHOLD) return
        if (isShieldRunning()) return

        val now = System.currentTimeMillis()
        if (now - lastShieldSuggestionAt < SHIELD_SUGGEST_COOLDOWN_MS) return

        lastShieldSuggestionAt = now
        notificationHelper.showShieldSuggestion((percent * 100).toInt())
    }

    private fun startInsightsMonitor() {
        insightsJob?.cancel()
        insightsJob = serviceScope.launch {
            while (isActive) {
                try {
                    val insights = insightsEngine.generateInsights()
                    val dismissedIds = insightsStore.dismissedIds.first()
                    val readIds = insightsStore.readIds.first()

                    val filtered = insights
                        .filter { !dismissedIds.contains(it.id) }
                        .map { it.copy(isRead = readIds.contains(it.id)) }

                    insightsStore.saveInsights(filtered)

                    filtered.filter {
                        !it.isRead && it.type.priority <= 2
                    }.forEach { insight ->
                        smartNotifier.showInsight(insight)
                        insightsStore.markAsRead(insight.id)
                    }

                    val newlyUnlocked = achievementTracker.checkAllAchievements()
                    achievementTracker.updateCurrentChallenge()

                    newlyUnlocked.forEach { achievement ->
                        showAchievementNotification(achievement)
                    }

                    Log.d(TAG, "✅ Insights & achievements check completed")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Insights monitor error: ${e.message}")
                }
                delay(30 * 60 * 1000L)
            }
        }
    }

    private fun showAchievementNotification(
        achievement: com.example.usageguard.data.model.AchievementId
    ) {
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(this, "smart_insights")
                .setContentTitle(getString(R.string.ach_notif_title))
                .setContentText(achievement.displayName)
                .setStyle(
                    android.app.Notification.BigTextStyle()
                        .bigText(
                            getString(
                                R.string.ach_notif_big,
                                achievement.displayName,
                                achievement.description
                            )
                        )
                )
                .setSmallIcon(android.R.drawable.btn_star_big_on)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(this)
                .setContentTitle(getString(R.string.ach_notif_title))
                .setContentText(achievement.displayName)
                .setSmallIcon(android.R.drawable.btn_star_big_on)
                .setAutoCancel(true)
                .build()
        }

        val nm = getSystemService(android.app.NotificationManager::class.java)
        nm?.notify(7000 + achievement.ordinal, notification)
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        insightsJob?.cancel()
        insightsJob = null

        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (_: Exception) {}

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
        Log.d(TAG, "🔴 Background monitoring stopped")
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

}