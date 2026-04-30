package com.example.usageguard.data.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.InsightsDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.AchievementTracker
import com.example.usageguard.utils.InsightsEngine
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

    companion object {
        const val TAG = "BgMonitorService"
        const val ACTION_START = "ACTION_START_MONITOR"
        const val ACTION_STOP = "ACTION_STOP_MONITOR"
        const val USAGE_CHECK_INTERVAL_MS = 30_000L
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
    private var lastCheckPercent = 0.0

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
        val notification = notificationHelper.getBgMonitorNotification("Initializing usage monitor...")
        startForeground(NotificationHelper.NOTIFICATION_BG_MONITOR, notification)

        registerNetworkCallback()
        startUsageMonitorLoop()
        startInsightsMonitor()
        Log.d(TAG, "🚀 Background monitoring started")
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
                    notificationHelper.updateBgMonitorNotification("Monitoring usage (WiFi Active)")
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
                    notificationHelper.updateBgMonitorNotification("Monitoring usage (Network Lost)")
                }
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        try {
            connectivityManager?.registerNetworkCallback(request, networkCallback!!)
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
                val appsUsage = usageRepository.getAppsDataUsage().first()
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
                        "⚠️ Using Mobile Data: ${"%.2f".format(usedGB)} GB used"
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
                delay(USAGE_CHECK_INTERVAL_MS)
            }
        }
    }

    private suspend fun checkLimitAndNotify() {
        try {
            val limitGB = settingsStore.dataLimitGB.first()
            val threshold = settingsStore.alertThreshold.first()
            val autoBlock = settingsStore.autoBlockEnabled.first()

            if (limitGB <= 0) return

            val appsUsage = usageRepository.getAppsDataUsage().first()
            val totalBytes = appsUsage.sumOf { it.usageBytes }
            val usedGB = totalBytes / (1024.0 * 1024.0 * 1024.0)
            val percent = usedGB / limitGB
            lastCheckPercent = percent

            val statusText = if (isOnMobileData && mobileDataWarningCurrentlyEnabled) {
                "📶 Mobile: "
            } else if (isOnMobileData) {
                ""
            } else {
                "🏠 WiFi: "
            }

            notificationHelper.updateBgMonitorNotification(
                "$statusText${"%.2f".format(usedGB)} / ${"%.1f".format(limitGB)} GB (${(percent * 100).toInt()}%)"
            )

            if (percent >= threshold && !hasShownLimitWarning) {
                hasShownLimitWarning = true
                notificationHelper.showLimitWarningNotification(
                    usedGB = usedGB,
                    limitGB = limitGB,
                    threshold = (threshold * 100).toInt()
                )
            }

            if (percent >= 1.0) {
                notificationHelper.showLimitReachedNotification(usedGB, limitGB)
                if (autoBlock && appsUsage.isNotEmpty()) {
                    val topApp = appsUsage.first()
                    val blockedPackages = blockListDataStore.blockedPackages.first()
                    if (!blockedPackages.contains(topApp.packageName)) {
                        blockListDataStore.addToBlockList(topApp.packageName)
                        notificationHelper.showAppBlockedNotification(topApp.name, limitGB)
                    }
                }
            }

            if (percent < threshold) {
                hasShownLimitWarning = false
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            // ✅ متجاهلش الـ cancellation - ده عادي
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "❌ checkLimitAndNotify error: ${e.message}")
        }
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
                .setContentTitle("🎉 Achievement Unlocked!")
                .setContentText("${achievement.emoji} ${achievement.displayName}")
                .setStyle(
                    android.app.Notification.BigTextStyle()
                        .bigText("${achievement.emoji} ${achievement.displayName}\n${achievement.description}\n+100 points!")
                )
                .setSmallIcon(android.R.drawable.btn_star_big_on)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(this)
                .setContentTitle("🎉 Achievement Unlocked!")
                .setContentText("${achievement.emoji} ${achievement.displayName}")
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

    override fun onTaskRemoved(rootIntent: Intent?) {
        val restartIntent = Intent(applicationContext, BackgroundMonitorService::class.java).apply {
            action = ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.startForegroundService(restartIntent)
        } else {
            applicationContext.startService(restartIntent)
        }
        super.onTaskRemoved(rootIntent)
    }
}