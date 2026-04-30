package com.example.usageguard.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.usageguard.MainActivity
import com.example.usageguard.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_GENERAL = "general_alerts"
        const val CHANNEL_LIMIT = "limit_alerts"
        const val CHANNEL_NETWORK = "network_alerts"
        const val CHANNEL_BACKGROUND = "background_monitor"
        const val CHANNEL_APP_BLOCK = "app_block_alerts"

        private const val GROUP_USAGE = "com.usageguard.USAGE_GROUP"
        private const val GROUP_BLOCK = "com.usageguard.BLOCK_GROUP"

        const val NOTIFICATION_MOBILE_DATA = 3001
        const val NOTIFICATION_LIMIT_REACHED = 3002
        const val NOTIFICATION_APP_BLOCKED = 3003
        const val NOTIFICATION_LIMIT_WARNING = 3004
        const val NOTIFICATION_BG_MONITOR = 2001
        const val NOTIFICATION_USAGE_SUMMARY = 3005

        private const val COLOR_GOLD = 0xFFD4A017.toInt()
        private const val COLOR_RED = 0xFFEF4444.toInt()
        private const val COLOR_ORANGE = 0xFFF59E0B.toInt()
        private const val COLOR_GREEN = 0xFF34C759.toInt()
    }

    init {
        createNotificationChannels()
    }

    // ═══════════════════════════════════════════
    // Channels
    // ═══════════════════════════════════════════
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_GENERAL, "General Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "General notifications"
                    enableVibration(true)
                    lightColor = COLOR_GOLD
                },
                NotificationChannel(
                    CHANNEL_LIMIT, "Data Limit Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Critical limit alerts"
                    enableVibration(true)
                    lightColor = COLOR_RED
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                },
                NotificationChannel(
                    CHANNEL_NETWORK, "Network Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Network change alerts"
                    enableVibration(true)
                    lightColor = COLOR_ORANGE
                },
                NotificationChannel(
                    CHANNEL_APP_BLOCK, "App Block Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "App block notifications"
                    enableVibration(true)
                    lightColor = COLOR_RED
                },
                NotificationChannel(
                    CHANNEL_BACKGROUND, "Background Monitor",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "Background monitoring"
                    setShowBadge(false)
                    enableVibration(false)
                }
            )

            nm.createNotificationChannels(channels)
        }
    }

    // ═══════════════════════════════════════════
    // PendingIntent Helpers
    // ═══════════════════════════════════════════
    private fun getMainPendingIntent(requestCode: Int = 0): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getWifiSettingsPendingIntent(): PendingIntent {
        return PendingIntent.getActivity(
            context, 100, Intent(Settings.ACTION_WIFI_SETTINGS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // ═══════════════════════════════════════════
    // Format Helpers
    // ═══════════════════════════════════════════
    private fun formatUsage(gb: Double): String {
        return if (gb >= 0.1) {
            "${"%.1f".format(gb)} GB used"
        } else {
            "${"%.1f".format(gb * 1024)} MB used"
        }
    }

    private fun formatUsageShort(gb: Double): String {
        return if (gb >= 0.1) "${"%.1f".format(gb)} GB"
        else "${"%.0f".format(gb * 1024)} MB"
    }

    // ═══════════════════════════════════════════
    // ★ Custom RemoteViews Builder ★
    // ═══════════════════════════════════════════
    private fun buildSmallView(
        mobileGB: Double,
        wifiGB: Double
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_usage)

        views.setTextViewText(R.id.tv_mobile_usage, formatUsage(mobileGB))
        views.setTextViewText(R.id.tv_wifi_usage, formatUsage(wifiGB))

        // Extra info
        views.setTextViewText(R.id.tv_mobile_extra, "")
        views.setTextViewText(R.id.tv_wifi_extra, "")

        return views
    }

    private fun buildExpandedView(
        mobileGB: Double,
        wifiGB: Double,
        totalGB: Double,
        limitGB: Double,
        isShieldActive: Boolean,
        daysRemaining: Int = 0
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.notification_usage_expanded)

        // Status
        views.setTextViewText(
            R.id.tv_status,
            if (isShieldActive) "Shield Active" else "Shield Off"
        )
        views.setTextColor(
            R.id.tv_status,
            if (isShieldActive) COLOR_GREEN else 0xFF888888.toInt()
        )

        // Mobile row
        val mobileExtra = if (daysRemaining > 0) "$daysRemaining days" else ""
        views.setTextViewText(R.id.tv_mobile_usage_exp, formatUsage(mobileGB))
        views.setTextViewText(R.id.tv_mobile_extra_exp, mobileExtra)

        // WiFi row
        val wifiExtra = if (daysRemaining > 0) "$daysRemaining days" else ""
        views.setTextViewText(R.id.tv_wifi_usage_exp, formatUsage(wifiGB))
        views.setTextViewText(R.id.tv_wifi_extra_exp, wifiExtra)

        // Total
        views.setTextViewText(
            R.id.tv_total_label,
            "Total: ${formatUsageShort(totalGB)}"
        )
        views.setTextViewText(
            R.id.tv_limit_info,
            "of ${"%.1f".format(limitGB)} GB"
        )

        return views
    }

    // ═══════════════════════════════════════════
    // ★★★ 1. Background Monitor (Custom Layout) ★★★
    // ═══════════════════════════════════════════
    fun getBgMonitorNotification(
        contentText: String
    ): android.app.Notification {
        return NotificationCompat.Builder(context, CHANNEL_BACKGROUND)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("UsageGuard Active")
            .setContentText(contentText)
            .setColor(COLOR_GOLD)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(getMainPendingIntent())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    fun getBgMonitorCustomNotification(
        mobileGB: Double,
        wifiGB: Double,
        totalGB: Double,
        limitGB: Double,
        isShieldActive: Boolean,
        daysRemaining: Int = 0
    ): android.app.Notification {
        val smallView = buildSmallView(mobileGB, wifiGB)
        val expandedView = buildExpandedView(
            mobileGB, wifiGB, totalGB, limitGB, isShieldActive, daysRemaining
        )

        return NotificationCompat.Builder(context, CHANNEL_BACKGROUND)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(COLOR_GOLD)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(getMainPendingIntent())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setCustomContentView(smallView)
            .setCustomBigContentView(expandedView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .build()
    }

    fun updateBgMonitorNotification(content: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_BG_MONITOR, getBgMonitorNotification(content))
    }

    fun updateBgMonitorCustom(
        mobileGB: Double,
        wifiGB: Double,
        totalGB: Double,
        limitGB: Double,
        isShieldActive: Boolean,
        daysRemaining: Int = 0
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(
            NOTIFICATION_BG_MONITOR,
            getBgMonitorCustomNotification(
                mobileGB, wifiGB, totalGB, limitGB, isShieldActive, daysRemaining
            )
        )
    }

    // ═══════════════════════════════════════════
    // ★★★ 2. Mobile Data Warning ★★★
    // ═══════════════════════════════════════════
    fun showMobileDataWarning(
        usagePercent: Double,
        limitGB: Double,
        usedGB: Double
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val percent = (usagePercent * 100).toInt()
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val color = when {
            percent >= 90 -> COLOR_RED
            percent >= 70 -> COLOR_ORANGE
            else -> COLOR_GOLD
        }

        val urgency = when {
            percent >= 90 -> "Critical"
            percent >= 70 -> "Warning"
            else -> "Active"
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_NETWORK)
            .setSmallIcon(R.drawable.ic_notif_network)
            .setContentTitle("Mobile Data · $urgency")
            .setContentText(
                "${formatUsageShort(usedGB)} of ${formatUsageShort(limitGB)} · " +
                        "${formatUsageShort(remainingGB)} left"
            )
            .setColor(color)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Mobile Data · $urgency")
                    .setSummaryText("$percent% used")
                    .bigText(
                        "You're currently using mobile data\n\n" +
                                "▸ Used: ${formatUsageShort(usedGB)} of ${formatUsageShort(limitGB)}\n" +
                                "▸ Remaining: ${formatUsageShort(remainingGB)}\n" +
                                "▸ Status: $percent% used\n\n" +
                                "Connect to WiFi to save data."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(1))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                R.drawable.ic_notification, "Open App",
                getMainPendingIntent(10)
            )
            .addAction(
                R.drawable.ic_notif_wifi, "WiFi Settings",
                getWifiSettingsPendingIntent()
            )
            .build()

        nm.notify(NOTIFICATION_MOBILE_DATA, notif)
    }

    // ═══════════════════════════════════════════
    // ★★★ 3. Limit Warning ★★★
    // ═══════════════════════════════════════════
    fun showLimitWarningNotification(
        usedGB: Double,
        limitGB: Double,
        threshold: Int
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val color = when {
            threshold >= 90 -> COLOR_RED
            threshold >= 70 -> COLOR_ORANGE
            else -> COLOR_GOLD
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(R.drawable.ic_notif_warning)
            .setContentTitle("Usage at $threshold%")
            .setContentText(
                "${formatUsageShort(usedGB)} of ${formatUsageShort(limitGB)} · " +
                        "${formatUsageShort(remainingGB)} left"
            )
            .setColor(color)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Data Usage at $threshold%")
                    .setSummaryText("Action recommended")
                    .bigText(
                        "You've reached $threshold% of your limit\n\n" +
                                "▸ Used: ${formatUsageShort(usedGB)}\n" +
                                "▸ Limit: ${formatUsageShort(limitGB)}\n" +
                                "▸ Remaining: ${formatUsageShort(remainingGB)}\n\n" +
                                if (threshold >= 90)
                                    "Auto-blocking will activate soon."
                                else
                                    "Consider reducing usage."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(2))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setProgress(100, threshold, false)
            .addAction(
                R.drawable.ic_notification, "View Details",
                getMainPendingIntent(20)
            )
            .addAction(
                R.drawable.ic_notif_wifi, "WiFi Settings",
                getWifiSettingsPendingIntent()
            )
            .build()

        nm.notify(NOTIFICATION_LIMIT_WARNING, notif)
    }

    // ═══════════════════════════════════════════
    // ★★★ 4. Limit Reached (Critical) ★★★
    // ═══════════════════════════════════════════
    fun showLimitReachedNotification(
        usedGB: Double,
        limitGB: Double
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val overageGB = (usedGB - limitGB).coerceAtLeast(0.0)

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(R.drawable.ic_notif_block)
            .setContentTitle("Data Limit Reached!")
            .setContentText("Auto-blocking active · Top apps blocked")
            .setColor(COLOR_RED)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Data Limit Reached!")
                    .setSummaryText("Immediate action required")
                    .bigText(
                        buildString {
                            append("Your data limit has been reached\n\n")
                            append("▸ Used: ${formatUsageShort(usedGB)}\n")
                            append("▸ Limit: ${formatUsageShort(limitGB)}\n")
                            if (overageGB > 0) {
                                append("▸ Over by: ${formatUsageShort(overageGB)}\n")
                            }
                            append("\nTop consuming apps have been blocked.")
                        }
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(getMainPendingIntent(3))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setProgress(100, 100, false)
            .setFullScreenIntent(getMainPendingIntent(30), true)
            .addAction(
                R.drawable.ic_notification, "Manage Apps",
                getMainPendingIntent(31)
            )
            .addAction(
                R.drawable.ic_notif_warning, "Increase Limit",
                getMainPendingIntent(32)
            )
            .build()

        nm.notify(NOTIFICATION_LIMIT_REACHED, notif)
    }

    // ═══════════════════════════════════════════
    // ★★★ 5. App Blocked ★★★
    // ═══════════════════════════════════════════
    fun showAppBlockedNotification(
        appName: String,
        limitGB: Double
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val notif = NotificationCompat.Builder(context, CHANNEL_APP_BLOCK)
            .setSmallIcon(R.drawable.ic_notif_block)
            .setContentTitle("$appName Blocked")
            .setContentText(
                "Exceeded ${formatUsageShort(limitGB)} limit · Internet blocked"
            )
            .setColor(COLOR_RED)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("$appName Blocked")
                    .setSummaryText("App limit exceeded")
                    .bigText(
                        "$appName has exceeded its data limit\n\n" +
                                "▸ Limit: ${formatUsageShort(limitGB)}\n" +
                                "▸ Action: Internet blocked\n\n" +
                                "Open UsageGuard to unblock or adjust."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(4))
            .setAutoCancel(true)
            .setGroup(GROUP_BLOCK)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .addAction(
                R.drawable.ic_notification, "Manage",
                getMainPendingIntent(40)
            )
            .build()

        nm.notify(appName.hashCode(), notif)
        showBlockGroupSummary(nm)
    }

    // ═══════════════════════════════════════════
    // ★ Block Group Summary ★
    // ═══════════════════════════════════════════
    private fun showBlockGroupSummary(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val summary = NotificationCompat.Builder(context, CHANNEL_APP_BLOCK)
                .setSmallIcon(R.drawable.ic_notif_block)
                .setContentTitle("Apps Blocked")
                .setContentText("Multiple apps blocked")
                .setColor(COLOR_RED)
                .setGroup(GROUP_BLOCK)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(getMainPendingIntent(5))
                .setStyle(
                    NotificationCompat.InboxStyle()
                        .setSummaryText("Tap to manage")
                )
                .build()

            nm.notify(NOTIFICATION_APP_BLOCKED, summary)
        }
    }

    // ═══════════════════════════════════════════
    // ★★★ 6. Daily Summary ★★★
    // ═══════════════════════════════════════════
    fun showDailyUsageSummary(
        usedGB: Double,
        limitGB: Double,
        topApps: List<Pair<String, Double>> = emptyList()
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val percent = if (limitGB > 0) ((usedGB / limitGB) * 100).toInt().coerceIn(0, 100) else 0
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val color = when {
            percent >= 80 -> COLOR_RED
            percent >= 60 -> COLOR_ORANGE
            else -> COLOR_GREEN
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Daily Summary · $percent%")
            .setContentText("${formatUsageShort(usedGB)} used · ${formatUsageShort(remainingGB)} left")
            .setColor(color)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(getMainPendingIntent(6))
            .setAutoCancel(true)
            .setProgress(100, percent, false)

        if (topApps.isNotEmpty()) {
            val inboxStyle = NotificationCompat.InboxStyle()
                .setBigContentTitle("Daily Summary · $percent%")
                .setSummaryText("${formatUsageShort(usedGB)} of ${formatUsageShort(limitGB)}")

            inboxStyle.addLine("▸ ${formatUsageShort(usedGB)} of ${formatUsageShort(limitGB)} used")
            inboxStyle.addLine("▸ ${formatUsageShort(remainingGB)} remaining")
            inboxStyle.addLine("")

            topApps.take(3).forEachIndexed { i, (name, gb) ->
                inboxStyle.addLine("${i + 1}. $name · ${formatUsageShort(gb)}")
            }

            builder.setStyle(inboxStyle)
        }

        builder.addAction(
            R.drawable.ic_notification, "Details",
            getMainPendingIntent(60)
        )

        nm.notify(NOTIFICATION_USAGE_SUMMARY, builder.build())
    }

    // ═══════════════════════════════════════════
    // Cancel Helpers
    // ═══════════════════════════════════════════
    fun cancelAllNotifications() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancelAll()
    }

    fun cancelNotification(notificationId: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(notificationId)
    }

    fun cancelAppBlockNotification(appName: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(appName.hashCode())
    }

    fun cancelUsageNotifications() {
        cancelNotification(NOTIFICATION_MOBILE_DATA)
        cancelNotification(NOTIFICATION_LIMIT_WARNING)
        cancelNotification(NOTIFICATION_LIMIT_REACHED)
    }
}