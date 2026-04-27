package com.example.usageguard.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.usageguard.MainActivity

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_GENERAL = "general_alerts"
        const val CHANNEL_LIMIT = "limit_alerts"
        const val CHANNEL_NETWORK = "network_alerts"
        const val CHANNEL_BACKGROUND = "background_monitor"

        const val NOTIFICATION_MOBILE_DATA = 3001
        const val NOTIFICATION_LIMIT_REACHED = 3002
        const val NOTIFICATION_APP_BLOCKED = 3003
        const val NOTIFICATION_LIMIT_WARNING = 3004
        const val NOTIFICATION_BG_MONITOR = 2001
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "General Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "General notifications and tips"
                enableVibration(true)
                enableLights(true)
            }

            val limitChannel = NotificationChannel(
                CHANNEL_LIMIT,
                "Data Limit Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when data limit is reached"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val networkChannel = NotificationChannel(
                CHANNEL_NETWORK,
                "Network Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when using mobile data"
                enableVibration(true)
                enableLights(true)
            }

            val backgroundChannel = NotificationChannel(
                CHANNEL_BACKGROUND,
                "Background Monitor",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Keeps protection active in background"
                setShowBadge(false)
            }

            notificationManager.createNotificationChannels(
                listOf(generalChannel, limitChannel, networkChannel, backgroundChannel)
            )
        }
    }

    fun getBgMonitorNotification(contentText: String = "Monitoring data usage..."): android.app.Notification {
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_BACKGROUND)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("UsageGuard Active")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    fun updateBgMonitorNotification(content: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_BG_MONITOR, getBgMonitorNotification(content))
    }

    fun showMobileDataWarning(usagePercent: Double, limitGB: Double, usedGB: Double) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val percentageText = "${(usagePercent * 100).toInt()}%"
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val notif = NotificationCompat.Builder(context, CHANNEL_NETWORK)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("📶 Mobile Data Detected!")
            .setContentText("You've used $percentageText of your ${limitGB}GB limit")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "⚠️ You're now using Mobile Data!\n" +
                            "Used: ${"%.2f".format(usedGB)} GB / ${"%.1f".format(limitGB)} GB\n" +
                            "Remaining: ${"%.2f".format(remainingGB)} GB\n\n" +
                            "💡 Tip: Switch to WiFi to save your data."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        nm.notify(NOTIFICATION_MOBILE_DATA, notif)
    }

    fun showLimitWarningNotification(usedGB: Double, limitGB: Double, threshold: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("⚠️ Data Usage Warning")
            .setContentText("You've reached ${threshold}% of your limit!")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "⚠️ Almost at limit!\n" +
                            "Used: ${"%.2f".format(usedGB)} GB / ${"%.1f".format(limitGB)} GB\n" +
                            "You've reached ${threshold}% of your data limit."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFICATION_LIMIT_WARNING, notif)
    }

    fun showLimitReachedNotification(usedGB: Double, limitGB: Double) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("🚫 Data Limit Reached!")
            .setContentText("Limit exceeded - Top apps will be blocked")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "🚨 Limit Reached!\n" +
                            "Used: ${"%.2f".format(usedGB)} GB / ${"%.1f".format(limitGB)} GB\n\n" +
                            "Auto-block is active. Top consuming apps will be blocked."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        nm.notify(NOTIFICATION_LIMIT_REACHED, notif)
    }

    fun showAppBlockedNotification(appName: String, limitGB: Double) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val pi = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("🚫 App Blocked")
            .setContentText("$appName exceeded ${"%.2f".format(limitGB)} GB limit")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "🚫 App Limit Reached!\n" +
                            "$appName has exceeded ${"%.2f".format(limitGB)} GB limit.\n" +
                            "Internet has been blocked for this app."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .build()

        nm.notify(appName.hashCode(), notif)
    }

    fun cancelAllNotifications() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancelAll()
    }

    fun cancelNotification(notificationId: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(notificationId)
    }
}