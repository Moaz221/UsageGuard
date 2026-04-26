package com.example.usageguard.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.usageguard.MainActivity
import com.example.usageguard.data.AppLimitsDataStore
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.nio.ByteBuffer

class SmartVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false
    private var blockedAppsCount = 0

    private var packetThread: Thread? = null
    private var usageMonitorJob: Job? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val blockListStore by lazy {
        BlockListDataStore(applicationContext)
    }

    // ⭐ أضفنا ده فقط - كان ناقص
    private val appLimitsStore by lazy {
        AppLimitsDataStore(applicationContext)
    }

    private val settingsStore by lazy {
        SettingsDataStore(applicationContext)
    }

    private val usageRepository by lazy {
        DataUsageRepository(applicationContext)
    }

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UPDATE_BLOCK_LIST_ACTION) {
                Log.d(TAG, "🔄 Block list changed, restarting VPN...")
                restartVpn()
            }
        }
    }

    companion object {
        const val TAG = "SmartVpnService"

        const val ACTION_START = "ACTION_START_VPN"
        const val ACTION_STOP = "ACTION_STOP_VPN"
        const val UPDATE_BLOCK_LIST_ACTION = "com.example.usageguard.UPDATE_BLOCK_LIST"

        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "vpn_channel"

        const val LIMIT_REACHED_NOTIFICATION_ID = 1002

        // NetworkStatsManager مش real-time 100%، لكن 5 ثواني مناسب للاختبار
        const val MONITOR_INTERVAL_MS = 5_000L
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val filter = IntentFilter(UPDATE_BLOCK_LIST_ACTION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(updateReceiver, filter)
        }

        Log.d(TAG, "✅ Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startVpn()
            ACTION_STOP -> stopVpn()
        }

        return START_STICKY
    }

    private fun startVpn() {
        if (isRunning) {
            Log.d(TAG, "⚠️ Service already running")
            return
        }

        serviceScope.launch {
            try {
                val blockedPackages = blockListStore.blockedPackages.first()

                Log.d(TAG, "🛡️ Requested start")
                Log.d(TAG, "📦 Blocked packages from DataStore: $blockedPackages")

                val validBlockedPackages = blockedPackages.filter { packageName ->
                    isPackageInstalled(packageName)
                }

                blockedAppsCount = validBlockedPackages.size

                if (validBlockedPackages.isEmpty()) {
                    /*
                     * لو مفيش تطبيقات محظورة،
                     * ما نعملش VPN Tunnel حقيقي.
                     * نشغل Monitor فقط.
                     */
                    Log.d(TAG, "📊 No valid blocked apps. Starting monitor-only mode.")
                    startMonitorOnlyMode()
                    return@launch
                }

                startBlockingVpnMode(validBlockedPackages)

            } catch (e: Exception) {
                Log.e(TAG, "❌ VPN start failed: ${e.message}", e)
                stopVpn()
            }
        }
    }

    private fun startMonitorOnlyMode() {
        isRunning = true
        blockedAppsCount = 0
        saveVpnState(true)

        startForeground(
            NOTIFICATION_ID,
            createNotification(
                title = "🛡️ UsageGuard Shield Active",
                content = "Monitoring mode - no apps blocked"
            )
        )

        startUsageMonitor()

        Log.d(TAG, "✅ Monitor-only mode started. Internet will NOT be blocked.")
    }

    private fun startBlockingVpnMode(validBlockedPackages: List<String>) {
        try {
            Log.d(TAG, "🚫 Starting blocking VPN mode for: $validBlockedPackages")

            val builder = Builder()
                .setSession("UsageGuard")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")
                .addDnsServer("8.8.4.4")
                .setMtu(1500)

            /*
             * addAllowedApplication:
             * التطبيقات دي فقط تدخل الـ VPN Tunnel.
             * وبما إننا في handlePackets بنقرأ ومش بنعمل forward،
             * التطبيقات دي هيتقطع عنها النت.
             * باقي التطبيقات هتفضل شغالة عادي.
             */
            validBlockedPackages.forEach { packageName ->
                try {
                    builder.addAllowedApplication(packageName)
                    Log.d(TAG, "✅ Added to blocking tunnel: $packageName")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to add package to VPN: $packageName", e)
                }
            }

            // استثناء تطبيقنا نفسه احتياطي
            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {
            }

            val establishedInterface = builder.establish()

            if (establishedInterface == null) {
                Log.e(TAG, "❌ Failed to establish VPN interface")
                stopVpn()
                return
            }

            vpnInterface = establishedInterface
            isRunning = true
            blockedAppsCount = validBlockedPackages.size
            saveVpnState(true)

            startForeground(
                NOTIFICATION_ID,
                createNotification(
                    title = "🛡️ UsageGuard Shield Active",
                    content = "Blocking $blockedAppsCount app(s)"
                )
            )

            packetThread = Thread {
                handlePackets()
            }.also {
                it.start()
            }

            startUsageMonitor()

            Log.d(TAG, "✅ Blocking VPN started. Blocking $blockedAppsCount app(s).")

        } catch (e: Exception) {
            Log.e(TAG, "❌ startBlockingVpnMode failed: ${e.message}", e)
            stopVpn()
        }
    }

    private fun startUsageMonitor() {
        usageMonitorJob?.cancel()

        usageMonitorJob = serviceScope.launch {
            Log.d(TAG, "📊 Usage monitor started")

            while (isActive && isRunning) {
                try {
                    checkLimitAndAutoBlock()
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Usage monitor error: ${e.message}", e)
                }

                delay(MONITOR_INTERVAL_MS)
            }
        }
    }

    /*
     * هنا منطقك الحالي:
     * 1) Global Limit
     * 2) Top 3 Apps لو global limit اتعدى
     * 3) Per-App Limits
     */
    private suspend fun checkLimitAndAutoBlock() {
        // التحقق من الـ Global Limit أولاً
        val autoBlockEnabled = settingsStore.autoBlockEnabled.first()
        val limitGB = settingsStore.dataLimitGB.first()

        val appsUsage = usageRepository.getAppsDataUsage().first()
        val totalBytes = appsUsage.sumOf { it.usageBytes }
        val totalGB = totalBytes / (1024.0 * 1024.0 * 1024.0)

        if (autoBlockEnabled && limitGB > 0.0) {
            Log.d(TAG, "📊 Usage check: %.3f GB / %.3f GB".format(totalGB, limitGB))

            if (totalGB >= limitGB) {
                Log.w(TAG, "🚨 GLOBAL LIMIT REACHED. Auto-blocking top 3 apps...")
                handleGlobalLimitReached(appsUsage)
                return
            }
        }

        // ⭐ التحقق من Per-App Limits
        checkIndividualAppLimits(appsUsage)
    }

    private suspend fun handleGlobalLimitReached(
        appsUsage: List<com.example.usageguard.ui.apps.AppItem>
    ) {
        val currentBlockedPackages = blockListStore.blockedPackages.first().toMutableSet()

        val top3Apps = appsUsage
            .filter { app ->
                app.usageBytes > 0L &&
                        app.packageName != this@SmartVpnService.packageName &&
                        isPackageInstalled(app.packageName)
            }
            .sortedByDescending { it.usageBytes }
            .take(3)

        if (top3Apps.isEmpty()) {
            Log.w(TAG, "⚠️ No apps found to auto block")
            return
        }

        var changed = false
        top3Apps.forEach { app ->
            if (!currentBlockedPackages.contains(app.packageName)) {
                blockListStore.addToBlockList(app.packageName)
                currentBlockedPackages.add(app.packageName)
                changed = true
            }
        }

        if (changed) {
            showLimitReachedNotification(blockedAppsNames = top3Apps.map { it.name })
            restartVpn()
        }
    }

    /*
     * ⭐ المنطق الجديد المطلوب:
     * أول ما التطبيق يوصل/يتعدى الليميت الخاص به
     * يتم إضافته للـ BlockList
     * ثم Restart للـ VPN
     * وبالتالي النت يتقفل عليه فقط
     */
    private suspend fun checkIndividualAppLimits(
        appsUsage: List<com.example.usageguard.ui.apps.AppItem>
    ) {
        val currentBlocked = blockListStore.blockedPackages.first().toMutableSet()

        for (app in appsUsage) {
            val appLimit = appLimitsStore.getAppLimit(app.packageName).first() ?: continue
            val isEnabled = appLimitsStore.isPerAppLimitEnabled(app.packageName).first()

            if (!isEnabled || appLimit <= 0.0) continue

            val appGB = bytesToGB(app.usageBytes)

            Log.d(
                TAG,
                "📊 Checking ${app.name}: ${"%.3f".format(appGB)} GB / ${"%.3f".format(appLimit)} GB"
            )

            if (appGB >= appLimit && !currentBlocked.contains(app.packageName)) {
                Log.w(TAG, "🚨 ${app.name} exceeded its limit! Blocking now...")

                // أضف التطبيق للـ block list
                blockListStore.addToBlockList(app.packageName)
                currentBlocked.add(app.packageName)

                // إشعار للمستخدم
                showPerAppLimitReachedNotification(app.name, appLimit)

                // طبق الحظر فوراً
                restartVpn()
                break
            }
        }
    }

    private fun bytesToGB(bytes: Long): Double {
        return bytes / (1024.0 * 1024.0 * 1024.0)
    }

    private fun showPerAppLimitReachedNotification(appName: String, limitGB: Double) {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("🚫 App Limit Reached")
                .setContentText("$appName exceeded ${"%.2f".format(limitGB)} GB limit. Blocked!")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("🚫 App Limit Reached")
                .setContentText("$appName exceeded ${"%.2f".format(limitGB)} GB limit. Blocked!")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setAutoCancel(true)
                .build()
        }

        notificationManager.notify("${appName}_limit".hashCode(), notification)
    }

    private fun handlePackets() {
        val fileDescriptor = vpnInterface?.fileDescriptor ?: return
        val input = FileInputStream(fileDescriptor)
        val buffer = ByteBuffer.allocate(32767)

        Log.d(TAG, "📡 Packet loop started")

        try {
            while (isRunning) {
                buffer.clear()

                val length = input.read(buffer.array())

                when {
                    length > 0 -> {
                        /*
                         * Drop حقيقي:
                         * لا نكتب الـ packet في أي output.
                         * التطبيقات الموجودة داخل Tunnel فقط هيتقطع عنها النت.
                         */
                        Log.v(TAG, "🗑️ Dropped packet: $length bytes")
                    }

                    length < 0 -> {
                        break
                    }
                }
            }
        } catch (e: Exception) {
            if (isRunning) {
                Log.e(TAG, "❌ Packet loop error: ${e.message}", e)
            }
        } finally {
            try {
                input.close()
            } catch (_: Exception) {
            }

            Log.d(TAG, "📡 Packet loop stopped")
        }
    }

    private fun restartVpn() {
        serviceScope.launch {
            Log.d(TAG, "🔄 Restarting VPN...")

            stopTunnelOnly()

            delay(250)

            startVpn()
        }
    }

    private fun stopTunnelOnly() {
        isRunning = false
        saveVpnState(false)

        usageMonitorJob?.cancel()
        usageMonitorJob = null

        packetThread?.interrupt()
        packetThread = null

        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }

        vpnInterface = null
        blockedAppsCount = 0
    }

    private fun stopVpn() {
        stopTunnelOnly()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(Service.STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()

        Log.d(TAG, "🔴 VPN stopped")
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return try {
            packageManager.getApplicationInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun saveVpnState(running: Boolean) {
        getSharedPreferences("vpn_state", MODE_PRIVATE)
            .edit()
            .putBoolean("is_running", running)
            .apply()
    }

    private fun createNotification(
        title: String,
        content: String
    ): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()
        }
    }

    private fun showLimitReachedNotification(
        blockedAppsNames: List<String>
    ) {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val appsText = blockedAppsNames
            .take(3)
            .joinToString(", ")

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("🚫 Data Limit Reached")
                .setContentText("Blocked top apps: $appsText")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("🚫 Data Limit Reached")
                .setContentText("Blocked top apps: $appsText")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
        }

        notificationManager.notify(LIMIT_REACHED_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "UsageGuard VPN",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(updateReceiver)
        } catch (_: Exception) {
        }

        stopTunnelOnly()
        serviceScope.cancel()

        super.onDestroy()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }
}