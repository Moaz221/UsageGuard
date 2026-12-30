package com.example.usageguard.data.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.usageguard.MainActivity
import com.example.usageguard.R
import com.example.usageguard.data.AppLimitsDataStore
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.BlockReason
import com.example.usageguard.data.CategoriesDataStore
import com.example.usageguard.data.NetworkPolicyDataStore
import com.example.usageguard.data.ProtectedAppsDataStore
import com.example.usageguard.data.SchedulesDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.utils.BillingCycle
import com.example.usageguard.utils.ForegroundAppDetector
import com.example.usageguard.utils.LimitEvaluator
import com.example.usageguard.utils.SmartModeWhitelist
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
    /** ⭐ الإشعارات بلغة التطبيق حتى لو الموبايل بلغة تانية */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(com.example.usageguard.utils.AppLocale.wrap(base))
    }


    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false
    private var blockedAppsCount = 0

    private var packetThread: Thread? = null
    private var usageMonitorJob: Job? = null
    private var scheduleMonitorJob: Job? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val blockListStore by lazy { BlockListDataStore(applicationContext) }
    private val appLimitsStore by lazy { AppLimitsDataStore(applicationContext) }
    private val settingsStore by lazy { SettingsDataStore(applicationContext) }
    private val usageRepository by lazy { DataUsageRepository(applicationContext) }
    private val foregroundDetector by lazy { ForegroundAppDetector(applicationContext) }
    private val protectedAppsStore by lazy { ProtectedAppsDataStore(applicationContext) }
    private val networkPolicyStore by lazy { NetworkPolicyDataStore(applicationContext) }
    private val schedulesStore by lazy { SchedulesDataStore(applicationContext) }
    private val categoriesStore by lazy { CategoriesDataStore(applicationContext) }

    private var smartModeJob: Job? = null
    private var lastForegroundApp: String? = null
    private var lastScheduleBlocks: Set<String> = emptySet()
    private var pendingForegroundApp: String? = null
    private var pendingForegroundCount = 0
    private var lastSmartRebuildAt = 0L
    private val graceUntil = mutableMapOf<String, Long>()
    private var currentNetworkType: NetworkType = NetworkType.WIFI
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    enum class NetworkType { WIFI, MOBILE, NONE }

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UPDATE_BLOCK_LIST_ACTION) {
                Log.d(TAG, "🔄 Update broadcast received, restarting VPN...")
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
        const val MONITOR_INTERVAL_MS = 30_000L
        const val MIN_MONITOR_INTERVAL_MS = 15_000L
        const val SCHEDULE_CHECK_INTERVAL_MS = 60_000L
        const val SMART_MODE_CHECK_INTERVAL_MS = 3_000L
        const val SMART_STABLE_CHECKS = 2
        const val MIN_SMART_REBUILD_INTERVAL_MS = 10_000L
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerNetworkChangeListener()

        val filter = IntentFilter(UPDATE_BLOCK_LIST_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(updateReceiver, filter)
        }

        Log.d(TAG, "✅ Service created")
        // بنسجل حالة الجدولة الحالية عشان أول دورة ماتعملش restart من غير داعي
        serviceScope.launch {
            try {
                lastScheduleBlocks = getAppsToBlockBySchedule().toSet()
            } catch (e: Exception) {
                Log.e(TAG, "❌ Failed to read initial schedule blocks: ${e.message}")
            }
        }
        startScheduleMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startVpn()
            ACTION_STOP -> stopVpn()
            // النظام رجّع الخدمة بعد ما قتلها (START_STICKY) بـintent فاضي:
            // لو كانت شغالة قبل كده نكمّل، بدل ما نسيبها خدمة من غير foreground
            null -> if (wasRunningBefore()) startVpn()
        }
        return START_STICKY
    }

    private fun wasRunningBefore(): Boolean =
        getSharedPreferences("vpn_state", MODE_PRIVATE).getBoolean("is_running", false)

    private fun startVpn() {
        if (isRunning) {
            Log.d(TAG, "⚠️ Service already running")
            return
        }

        // الخدمة لازم تبقى foreground فوراً وإلا النظام ممكن يقتلها
        // (ForegroundServiceDidNotStartInTimeException) لو الـestablish اتأخر
        ensureForeground(getString(R.string.vpn_notif_preparing))

        serviceScope.launch {
            try {
                val smartModeEnabled = settingsStore.smartModeEnabled.first()
                if (smartModeEnabled) {
                    Log.d(TAG, "🎯 Smart Mode is ENABLED - blocking all except active app")
                    startSmartModeVpn()
                    return@launch
                }

                // ⭐ الإعداد blockOnlyOnMobileData: على الواي فاي منحجبش
                val blockOnlyOnMobile = settingsStore.blockOnlyOnMobileData.first()
                if (blockOnlyOnMobile && getCurrentNetworkType() == NetworkType.WIFI) {
                    Log.d(TAG, "📶 Block-on-mobile-only: إحنا على WiFi، monitor-only")
                    startMonitorOnlyMode()
                    return@launch
                }

                val blockedPackages = blockListStore.blockedPackages.first()
                
                // ⭐ Network Policy blocks
                val networkPolicyBlocks = getAppsToBlockByNetworkPolicy()
                
                // ⭐ Schedule blocks
                val scheduleBlocks = getAppsToBlockBySchedule()
                
                val combinedBlockList = (blockedPackages + networkPolicyBlocks + scheduleBlocks).distinct()

                Log.d(TAG, "🛡️ Requested start. Manual: ${blockedPackages.size}, Network: ${networkPolicyBlocks.size}, Schedule: ${scheduleBlocks.size}")

                // 🛡️ عمرنا ما نحجب تطبيق نظام/لانشر/خدمات جوجل حتى لو المستخدم حبسه
                val validBlockedPackages = combinedBlockList
                    .filter { isPackageInstalled(it) }
                    .filterNot { LimitEvaluator.isCritical(it) }
                blockedAppsCount = validBlockedPackages.size

                if (validBlockedPackages.isEmpty()) {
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

    private fun ensureForeground(content: String) {
        val notification = createNotification(getString(R.string.vpn_notif_blocking_title), content)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun getCurrentNetworkType(): NetworkType {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        fun typeOf(caps: NetworkCapabilities?): NetworkType = when {
            caps == null -> NetworkType.NONE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkType.NONE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.MOBILE
            else -> NetworkType.NONE
        }

        // الـactiveNetwork بيبقى هو الـVPN نفسه وقت ما الـtunnel شغال،
        // فلو لقيته VPN بندور على الشبكة الحقيقية اللي تحته
        val active = cm.activeNetwork
        val activeType = typeOf(active?.let { cm.getNetworkCapabilities(it) })
        if (activeType != NetworkType.NONE) return activeType

        cm.allNetworks.forEach { network ->
            val type = typeOf(cm.getNetworkCapabilities(network))
            if (type != NetworkType.NONE) return type
        }
        return NetworkType.NONE
    }

    private suspend fun getAppsToBlockByNetworkPolicy(): List<String> {
        val networkType = getCurrentNetworkType()
        currentNetworkType = networkType

        val allPolicies = networkPolicyStore.allPolicies.first()

        return allPolicies.filter { (_, policy) ->
            when (policy) {
                com.example.usageguard.data.model.NetworkPolicy.ALLOW_ALL -> false
                com.example.usageguard.data.model.NetworkPolicy.WIFI_ONLY ->
                    networkType == NetworkType.MOBILE
                com.example.usageguard.data.model.NetworkPolicy.MOBILE_ONLY ->
                    networkType == NetworkType.WIFI
                com.example.usageguard.data.model.NetworkPolicy.BLOCK_ALL -> true
            }
        }.keys.toList()
    }

    private suspend fun getAppsToBlockBySchedule(): List<String> {
        val rules = schedulesStore.schedules.first()
        val activeRules = rules.filter { it.isActiveNow() }
        if (activeRules.isEmpty()) return emptyList()

        val blockedPackages = mutableSetOf<String>()
        val allAppsCategories = categoriesStore.allCategories.first()

        activeRules.forEach { rule ->
            blockedPackages.addAll(rule.blockedPackages)
            if (rule.blockedCategories.isNotEmpty()) {
                allAppsCategories.forEach { (pkg, category) ->
                    if (rule.blockedCategories.contains(category.name)) {
                        blockedPackages.add(pkg)
                    }
                }
            }
        }
        return blockedPackages.toList()
    }

    private fun registerNetworkChangeListener() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                // شبكة الـVPN نفسها (transport = VPN) مش تغيير في اتصال المستخدم،
                // وكانت بتعمل restart للـtunnel مع كل establish
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return

                val newType = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.MOBILE
                    else -> NetworkType.NONE
                }

                if (newType == NetworkType.NONE) return

                if (newType != currentNetworkType && isRunning) {
                    Log.d(TAG, "🔄 Network changed: $currentNetworkType → $newType")
                    currentNetworkType = newType
                    restartVpn()
                }
            }
        }
        
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        
        try {
            val cb = networkCallback ?: return
            cm.registerNetworkCallback(request, cb)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to register network callback: ${e.message}")
        }
    }

    private fun startScheduleMonitor() {
        scheduleMonitorJob?.cancel()
        scheduleMonitorJob = serviceScope.launch {
            while (isActive) {
                try {
                    val smartModeEnabled = settingsStore.smartModeEnabled.first()
                    if (!smartModeEnabled) {
                        // بنعيد بناء الـtunnel بس لما قايمة الحجب المجدول تتغير فعلاً
                        val scheduleBlocks = getAppsToBlockBySchedule().toSet()
                        if (scheduleBlocks != lastScheduleBlocks) {
                            Log.d(TAG, "🗓️ Schedule blocks changed: ${lastScheduleBlocks.size} → ${scheduleBlocks.size}")
                            lastScheduleBlocks = scheduleBlocks
                            if (isRunning) restartVpn()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Schedule monitor error: ${e.message}", e)
                }
                delay(SCHEDULE_CHECK_INTERVAL_MS)
            }
        }
    }

    // ═══════════════════════════════════════════════
    // ⭐ Smart Mode - Block all except active app
    // ═══════════════════════════════════════════════

    private suspend fun startSmartModeVpn() {
        val currentApp = foregroundDetector.getCurrentForegroundApp()
        Log.d(TAG, "🎯 Smart Mode: current foreground = $currentApp")

        // 🛡️ أمان: لو ماعرفناش التطبيق اللي قدام المستخدم، الحجب الكامل هيقفل الموبايل
        // (كيبورد، إشعارات، شبكة) — في الحالة دي نرجع لـmonitor-only
        if (!SmartModeWhitelist.canBlockEverythingExcept(currentApp)) {
            Log.w(TAG, "⚠️ Smart Mode: no known foreground app → monitor-only (safe fallback)")
            startMonitorOnlyMode()
            return
        }

        lastForegroundApp = currentApp
        establishSmartVpn(currentApp)
        startSmartModeMonitor()
    }

    private suspend fun establishSmartVpn(allowedApp: String?) {
        try {
            val protectedApps = protectedAppsStore.protectedPackages.first()
            val builder = Builder()
                .setSession("UsageGuard SmartMode")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")
                .addDnsServer("8.8.4.4")
                .setMtu(1500)

            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {}
            
            // 🛡️ النظام + الكيبورد + اللانشر + خدمات الخلفية: دول مايتحجبوش أبدًا
            val whitelist = smartModeWhitelist(protectedApps)

            whitelist.forEach { allowedPkg ->
                if (allowedPkg == packageName) return@forEach
                try {
                    builder.addDisallowedApplication(allowedPkg)
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to whitelist: $allowedPkg", e)
                }
            }
            Log.d(TAG, "🛡️ Smart Mode whitelist: ${whitelist.size} package(s)")

            if (allowedApp != null && allowedApp != packageName && isPackageInstalled(allowedApp)) {
                try {
                    builder.addDisallowedApplication(allowedApp)
                    Log.d(TAG, "✅ Active app allowed: $allowedApp")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to whitelist active app: $allowedApp", e)
                }
            }

            val established = builder.establish()
            if (established == null) {
                Log.e(TAG, "❌ Failed to establish Smart VPN")
                stopVpn()
                return
            }

            vpnInterface = established
            isRunning = true
            saveVpnState(true)

            startForeground(
                NOTIFICATION_ID,
                createNotification(
                    title = getString(R.string.vpn_notif_smart_title),
                    content = if (allowedApp != null)
                        getString(
                            R.string.vpn_notif_smart_content,
                            getAppNameFromPackage(allowedApp),
                            protectedApps.size
                        )
                    else
                        getString(R.string.vpn_notif_smart_content_none, protectedApps.size)
                )
            )

            packetThread = Thread { handlePackets() }.also { it.start() }

        } catch (e: Exception) {
            Log.e(TAG, "❌ establishSmartVpn failed: ${e.message}", e)
            stopVpn()
        }
    }

    private fun startSmartModeMonitor() {
        smartModeJob?.cancel()
        smartModeJob = serviceScope.launch {
            while (isActive && isRunning) {
                try {
                    val currentApp = foregroundDetector.getCurrentForegroundApp()
                    if (currentApp == null) {
                        // مش عارفين مين قدام المستخدم: مانعملش restart بحجب كامل
                        pendingForegroundApp = null
                        pendingForegroundCount = 0
                    } else if (currentApp != lastForegroundApp && currentApp != packageName) {
                        // التطبيق لازم يفضل في المقدمة دورتين ورا بعض قبل ما نعيد بناء الـtunnel،
                        // عشان إشعار أو keyboard أو switch سريع مايعملش restart للـVPN
                        if (currentApp == pendingForegroundApp) {
                            pendingForegroundCount++
                        } else {
                            pendingForegroundApp = currentApp
                            pendingForegroundCount = 1
                        }

                        val isStable = pendingForegroundCount >= SMART_STABLE_CHECKS
                        val cooldownPassed = System.currentTimeMillis() - lastSmartRebuildAt >=
                            MIN_SMART_REBUILD_INTERVAL_MS

                        if (isStable && cooldownPassed) {
                            Log.d(TAG, "🔄 Foreground changed: $lastForegroundApp → $currentApp")
                            lastForegroundApp = currentApp
                            pendingForegroundApp = null
                            pendingForegroundCount = 0
                            lastSmartRebuildAt = System.currentTimeMillis()
                            restartSmartVpn(currentApp)
                        }
                    } else {
                        pendingForegroundApp = null
                        pendingForegroundCount = 0
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Smart monitor error: ${e.message}", e)
                }
                delay(SMART_MODE_CHECK_INTERVAL_MS)
            }
        }
    }

    private suspend fun restartSmartVpn(newAllowedApp: String) {
        packetThread?.interrupt()
        packetThread = null
        try { vpnInterface?.close() } catch (_: Exception) {}
        vpnInterface = null
        delay(150)
        establishSmartVpn(newAllowedApp)
    }

    private fun getAppNameFromPackage(packageName: String): String {
        return try {
            val info = this.packageManager.getApplicationInfo(packageName, 0)
            this.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast(".")
        }
    }

    private fun startMonitorOnlyMode() {
        isRunning = true
        blockedAppsCount = 0
        saveVpnState(true)

        startForeground(
            NOTIFICATION_ID,
            createNotification(
                title = getString(R.string.vpn_notif_monitor_title),
                content = getString(R.string.vpn_notif_monitor_content)
            )
        )

        startUsageMonitor()
    }

    private fun startBlockingVpnMode(validBlockedPackages: List<String>) {
        serviceScope.launch {
            try {
                val protectedApps = protectedAppsStore.protectedPackages.first()
                val finalBlockList = validBlockedPackages.filter { !protectedApps.contains(it) }
                
                if (finalBlockList.isEmpty()) {
                    Log.d(TAG, "📊 All blocked apps are protected. Monitor-only mode.")
                    startMonitorOnlyMode()
                    return@launch
                }
                
                establishBlockingVpn(finalBlockList)
                
            } catch (e: Exception) {
                Log.e(TAG, "❌ startBlockingVpnMode failed: ${e.message}", e)
                stopVpn()
            }
        }
    }

    private fun establishBlockingVpn(finalBlockList: List<String>) {
        try {
            Log.d(TAG, "🚫 Starting blocking VPN mode for: $finalBlockList")

            val builder = Builder()
                .setSession("UsageGuard")
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("8.8.8.8")
                .addDnsServer("8.8.4.4")
                .setMtu(1500)

            finalBlockList.forEach { packageName ->
                try {
                    builder.addAllowedApplication(packageName)
                    Log.d(TAG, "✅ Added to blocking tunnel: $packageName")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Failed to add package to VPN: $packageName", e)
                }
            }

            try { builder.addDisallowedApplication(packageName) } catch (_: Exception) {}

            val establishedInterface = builder.establish()
            if (establishedInterface == null) {
                Log.e(TAG, "❌ Failed to establish VPN interface")
                stopVpn()
                return
            }

            vpnInterface = establishedInterface
            isRunning = true
            blockedAppsCount = finalBlockList.size
            saveVpnState(true)

            startForeground(
                NOTIFICATION_ID,
                createNotification(
                    title = getString(R.string.vpn_notif_blocking_title),
                    content = getString(R.string.vpn_notif_blocking_content, blockedAppsCount)
                )
            )

            packetThread = Thread { handlePackets() }.also { it.start() }
            startUsageMonitor()

        } catch (e: Exception) {
            Log.e(TAG, "❌ establishBlockingVpn failed: ${e.message}", e)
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
                delay(monitorIntervalMs())
            }
        }
    }

    /** بنحترم interval الإعدادات، وبحد أدنى 15 ثانية عشان البطارية */
    private suspend fun monitorIntervalMs(): Long {
        val seconds = try {
            settingsStore.activeMonitorIntervalSeconds.first()
        } catch (e: Exception) {
            (MONITOR_INTERVAL_MS / 1000L).toInt()
        }
        return (seconds * 1000L).coerceAtLeast(MIN_MONITOR_INTERVAL_MS)
    }

    /** التطبيقات اللي الوضع الذكي بيسيبها من غير حجب (نظام/كيبورد/لانشر/خدمات خلفية) */
    private fun smartModeWhitelist(protectedApps: Set<String>): Set<String> {
        val apps = try {
            packageManager.getInstalledApplications(0).map { info ->
                SmartModeWhitelist.InstalledApp(
                    packageName = info.packageName,
                    isSystem = (info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                    hasLauncherActivity = packageManager.getLaunchIntentForPackage(info.packageName) != null
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to list installed apps: ${e.message}")
            emptyList()
        }

        val imePackages = try {
            val imm = getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            (imm?.enabledInputMethodList.orEmpty() + imm?.inputMethodList.orEmpty())
                .map { it.packageName }
                .toSet()
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to read IMEs: ${e.message}")
            emptySet()
        }

        return SmartModeWhitelist.compute(
            apps = apps,
            imePackages = imePackages,
            launcherPackages = launcherPackages(),
            protectedPackages = protectedApps,
            selfPackage = packageName
        )
    }

    /** كل التطبيقات اللي بتشتغل كـLauncher — ممنوع حجبها */
    private fun launcherPackages(): Set<String> = try {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_HOME)
        packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.toSet()
    } catch (_: Exception) {
        emptySet()
    }

    private suspend fun checkLimitAndAutoBlock() {
        val autoBlockEnabled = settingsStore.autoBlockEnabled.first()
        val limitGB = settingsStore.dataLimitGB.first()
        val period = settingsStore.limitPeriod.first()
        val cycleStartDay = settingsStore.billingCycleStartDay.first()
        // ⭐ الموبايل بس، من بداية دورة الفاتورة
        val cycleStart = BillingCycle.startMillis(period, cycleStartDay)
        val appsUsage = usageRepository.getAppsDataUsage(cycleStart, includeWifi = false).first()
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
        checkIndividualAppLimits(appsUsage)
    }

    private suspend fun handleGlobalLimitReached(
        appsUsage: List<com.example.usageguard.ui.apps.AppItem>
    ) {
        val currentBlockedPackages = blockListStore.blockedPackages.first()
        val protectedApps = protectedAppsStore.protectedPackages.first()
        val blockMode = settingsStore.blockMode.first()

        val appsToBlock = LimitEvaluator.selectAutoBlock(
            apps = appsUsage,
            mode = blockMode,
            protectedPackages = protectedApps,
            alreadyBlocked = currentBlockedPackages,
            selfPackage = packageName,
            launcherPackages = launcherPackages()
        )

        if (appsToBlock.isEmpty()) {
            Log.w(TAG, "⚠️ No apps found to auto block (or all are protected)")
            return
        }

        appsToBlock.forEach { app ->
            blockListStore.addToBlockList(app.packageName, BlockReason.LIMIT)
        }

        showLimitReachedNotification(blockedAppsNames = appsToBlock.map { it.name })
        restartVpn()
    }

    private suspend fun checkIndividualAppLimits(
        appsUsage: List<com.example.usageguard.ui.apps.AppItem>
    ) {
        val currentBlocked = blockListStore.blockedPackages.first().toMutableSet()
        val protectedApps = protectedAppsStore.protectedPackages.first()
        // ⭐ قراءة واحدة لكل الليميتات بدل قراءتين DataStore لكل تطبيق
        val allLimits = appLimitsStore.allLimitsWithState.first()
        val graceEnabled = settingsStore.gracePeriodEnabled.first()
        val graceSeconds = settingsStore.gracePeriodSeconds.first()
        val now = System.currentTimeMillis()

        val launchers = launcherPackages()
        for (app in appsUsage) {
            if (protectedApps.contains(app.packageName)) continue
            // 🛡️ نظام/لانشر/خدمات جوجل: ممنوع الحجب حتى لو عدّى حدّه
            if (LimitEvaluator.isCritical(app.packageName) || launchers.contains(app.packageName)) continue

            val limitState = allLimits[app.packageName] ?: continue
            if (!limitState.enabled || limitState.limitGB <= 0.0) continue

            val appGB = app.usageBytes / (1024.0 * 1024.0 * 1024.0)
            if (appGB < limitState.limitGB || currentBlocked.contains(app.packageName)) continue

            // ⭐ فترة سماح اختيارية قبل الحجب
            if (graceEnabled) {
                val until = graceUntil.getOrPut(app.packageName) {
                    Log.d(TAG, "⏳ ${app.name} عدّى الحد، grace ${graceSeconds}s")
                    now + graceSeconds * 1000L
                }
                if (now < until) continue
            }

            Log.w(TAG, "🚨 ${app.name} exceeded its limit! Blocking now...")
            blockListStore.addToBlockList(app.packageName, BlockReason.LIMIT)
            currentBlocked.add(app.packageName)
            graceUntil.remove(app.packageName)
            showPerAppLimitReachedNotification(app.name, limitState.limitGB)
            restartVpn()
            break
        }
    }

    private fun showPerAppLimitReachedNotification(appName: String, limitGB: Double) {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.vpn_notif_app_limit_title))
                .setContentText(getString(R.string.vpn_notif_app_limit_content, appName, limitGB))
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setAutoCancel(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(getString(R.string.vpn_notif_app_limit_title))
                .setContentText(getString(R.string.vpn_notif_app_limit_content, appName, limitGB))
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
                if (length < 0) break
            }
        } catch (e: Exception) {
            if (isRunning) Log.e(TAG, "❌ Packet loop error: ${e.message}")
        } finally {
            try { input.close() } catch (_: Exception) {}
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
        smartModeJob?.cancel()
        smartModeJob = null
        // ⚠️ scheduleMonitorJob مابنلغيهوش هنا: كان بيلغي نفسه أول ما restartVpn يتنادى،
        // فالحجب المجدول كان بيشتغل مرة واحدة وبعدها يتوقف خالص
        lastForegroundApp = null
        pendingForegroundApp = null
        pendingForegroundCount = 0
        packetThread?.interrupt()
        packetThread = null
        try { vpnInterface?.close() } catch (_: Exception) {}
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
        } catch (_: Exception) {
            false
        }
    }

    private fun saveVpnState(running: Boolean) {
        getSharedPreferences("vpn_state", MODE_PRIVATE).edit().putBoolean("is_running", running).apply()
    }

    private fun createNotification(title: String, content: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(title).setContentText(content).setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent).setOngoing(true).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(title).setContentText(content).setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentIntent(pendingIntent).setOngoing(true).build()
        }
    }

    private fun showLimitReachedNotification(blockedAppsNames: List<String>) {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val appsText = blockedAppsNames.take(3).joinToString(", ")
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.vpn_notif_limit_title))
                .setContentText(getString(R.string.vpn_notif_limit_content, appsText))
                .setSmallIcon(android.R.drawable.ic_lock_lock).setContentIntent(pendingIntent).setAutoCancel(true).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle(getString(R.string.vpn_notif_limit_title))
                .setContentText(getString(R.string.vpn_notif_limit_content, appsText))
                .setSmallIcon(android.R.drawable.ic_lock_lock).setContentIntent(pendingIntent).setAutoCancel(true).build()
        }
        notificationManager.notify(LIMIT_REACHED_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "UsageGuard VPN", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(updateReceiver) } catch (_: Exception) {}
        try {
            networkCallback?.let {
                (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).unregisterNetworkCallback(it)
            }
        } catch (_: Exception) {}
        stopTunnelOnly()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }
}
