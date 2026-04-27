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
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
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

    private val notificationHelper by lazy { NotificationHelper(applicationContext) }
    private val settingsStore by lazy { SettingsDataStore(applicationContext) }
    private val usageRepository by lazy { DataUsageRepository(applicationContext) }
    private val blockListDataStore by lazy { BlockListDataStore(applicationContext) }

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private var isOnMobileData = false
    private var hasShownMobileDataWarning = false
    private var hasShownLimitWarning = false
    private var lastCheckPercent = 0.0

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "✅ Background Monitor Service Created")
        observeSettingsChanges()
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
        // Start as foreground service using NotificationHelper
        val notification = notificationHelper.getBgMonitorNotification("Initializing usage monitor...")
        startForeground(NotificationHelper.NOTIFICATION_BG_MONITOR, notification)

        registerNetworkCallback()
        startUsageMonitorLoop()
        Log.d(TAG, "🚀 Background monitoring started")
    }

    private fun observeSettingsChanges() {
        // We could react to settings changes immediately if needed
        settingsStore.dataLimitGB
            .onEach { limit ->
                Log.d(TAG, "⚙️ Data limit updated: $limit GB")
                // Force a check if limit changes significantly
                checkLimitAndNotify()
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
            val enabled = settingsStore.mobileDataWarningEnabled.first()
            if (!enabled) return@launch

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
                
                notificationHelper.updateBgMonitorNotification("⚠️ Using Mobile Data: ${"%.2f".format(usedGB)} GB used")
                Log.d(TAG, "📨 Mobile Data warning sent")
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
        Log.d(TAG, "📊 Usage monitor loop started")
    }

    private suspend fun checkLimitAndNotify() {
        val limitGB = settingsStore.dataLimitGB.first()
        val threshold = settingsStore.alertThreshold.first()
        val autoBlock = settingsStore.autoBlockEnabled.first()
        val shieldEnabled = settingsStore.dataShieldEnabled.first()

        if (limitGB <= 0) return

        val appsUsage = usageRepository.getAppsDataUsage().first()
        val totalBytes = appsUsage.sumOf { it.usageBytes }
        val usedGB = totalBytes / (1024.0 * 1024.0 * 1024.0)
        val percent = usedGB / limitGB
        lastCheckPercent = percent

        // Update persistent notification with real stats
        val statusText = if (isOnMobileData) "📶 Mobile: " else "🏠 WiFi: "
        notificationHelper.updateBgMonitorNotification(
            "$statusText${"%.2f".format(usedGB)} / ${"%.1f".format(limitGB)} GB (${(percent * 100).toInt()}%)"
        )

        Log.d(TAG, "📊 Usage: %.2f / %.2f GB (%.0f%%)".format(usedGB, limitGB, percent * 100))

        // 1. Threshold Warning
        if (percent >= threshold && !hasShownLimitWarning) {
            hasShownLimitWarning = true
            notificationHelper.showLimitWarningNotification(
                usedGB = usedGB,
                limitGB = limitGB,
                threshold = (threshold * 100).toInt()
            )
        }

        // 2. Limit Reached (100%+)
        if (percent >= 1.0) {
            notificationHelper.showLimitReachedNotification(usedGB, limitGB)
            
            // Auto-block logic: Block top-consuming app if not already blocked
            if (autoBlock && appsUsage.isNotEmpty()) {
                val topApp = appsUsage.first()
                val blockedPackages = blockListDataStore.blockedPackages.first()
                if (!blockedPackages.contains(topApp.packageName)) {
                    blockListDataStore.addToBlockList(topApp.packageName)
                    notificationHelper.showAppBlockedNotification(topApp.name, limitGB)
                    Log.d(TAG, "🚫 Auto-blocked top app: ${topApp.name}")
                }
            }
        }

        // 3. Data Shield Logic (Extra protection)
        if (shieldEnabled && percent >= 0.9) {
             // Maybe reduce interval or perform extra checks
             Log.d(TAG, "🛡️ Data Shield active: approaching limit")
        }

        // Reset threshold warning if usage drops (e.g., new period or limit increased)
        if (percent < threshold) {
            hasShownLimitWarning = false
        }
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null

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
        Log.d(TAG, "⚠️ Task removed, attempting restart")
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