package com.example.usageguard.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.usageguard.MainActivity
import com.example.usageguard.R

class NotificationHelper(private val context: Context) {

    companion object {
        // ⭐ Channel IDs
        const val CHANNEL_GENERAL = "general_alerts"
        const val CHANNEL_LIMIT = "limit_alerts"
        const val CHANNEL_NETWORK = "network_alerts"

        // ⭐ Notification IDs
        const val NOTIFICATION_MOBILE_DATA = 3001
        const val NOTIFICATION_LIMIT_REACHED = 3002
        const val NOTIFICATION_APP_BLOCKED = 3003
    }

    init {
        createNotificationChannels()
    }

    // ⭐ إنشاء كل الـ Channels
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            // Channel 1: General Alerts
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                context.getString(R.string.channel_general_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_general_desc)
                enableVibration(true)
                enableLights(true)
            }

            // Channel 2: Limit Alerts (High Priority)
            val limitChannel = NotificationChannel(
                CHANNEL_LIMIT,
                context.getString(R.string.channel_limit_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_limit_desc)
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            // Channel 3: Network Alerts (Mobile Data Warning)
            val networkChannel = NotificationChannel(
                CHANNEL_NETWORK,
                context.getString(R.string.channel_network_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_network_desc)
                enableVibration(true)
                enableLights(true)
            }

            // تسجيل كل الـ Channels
            notificationManager.createNotificationChannels(
                listOf(generalChannel, limitChannel, networkChannel)
            )
        }
    }

    // ⭐⭐⭐ Notification: استخدام بيانات الجوال
    fun showMobileDataWarning(usagePercent: Double, limitGB: Double, usedGB: Double) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val percentageText = "${(usagePercent * 100).toInt()}%"

        val notification = NotificationCompat.Builder(context, CHANNEL_NETWORK)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(context.getString(R.string.notif_mobile_data_title))
            .setContentText(context.getString(R.string.notif_mobile_data_content, percentageText, limitGB))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        context.getString(
                            R.string.notif_mobile_data_big_text,
                            usedGB,
                            limitGB,
                            limitGB - usedGB
                        )
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(NOTIFICATION_MOBILE_DATA, notification)
    }

    // ⭐⭐⭐ Notification: الوصول للـ Limit
    fun showLimitReachedNotification(usedGB: Double, limitGB: Double) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(context.getString(R.string.notif_limit_reached_title))
            .setContentText(context.getString(R.string.notif_limit_reached_content, limitGB))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        context.getString(
                            R.string.notif_limit_reached_big_text,
                            usedGB,
                            limitGB
                        )
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(NOTIFICATION_LIMIT_REACHED, notification)
    }

    // ⭐⭐⭐ Notification: التطبيق اتحظر
    fun showAppBlockedNotification(appName: String, limitGB: Double) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(context.getString(R.string.notif_app_blocked_title))
            .setContentText(context.getString(R.string.notif_app_blocked_content, appName, limitGB))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        context.getString(
                            R.string.notif_app_blocked_big_text,
                            appName,
                            limitGB
                        )
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .build()

        notificationManager.notify(
            appName.hashCode(),
            notification
        )
    }

    // ⭐⭐⭐ Notification: تحذير قبل الوصول للـ Limit (80% مثلاً)
    fun showLimitWarningNotification(usedGB: Double, limitGB: Double, threshold: Int) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(context.getString(R.string.notif_limit_warning_title))
            .setContentText(context.getString(R.string.notif_limit_warning_content, threshold))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        context.getString(
                            R.string.notif_limit_warning_big_text,
                            usedGB,
                            limitGB,
                            threshold
                        )
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()

        notificationManager.notify(NOTIFICATION_LIMIT_REACHED, notification)
    }

    // ⭐ إلغاء كل الإشعارات
    fun cancelAllNotifications() {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.cancelAll()
    }

    // ⭐ إلغاء إشعار محدد
    fun cancelNotification(notificationId: Int) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.cancel(notificationId)
    }
}
