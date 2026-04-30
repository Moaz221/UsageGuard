package com.example.usageguard.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.usageguard.MainActivity
import com.example.usageguard.data.model.InsightType
import com.example.usageguard.data.model.SmartInsight

class SmartNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID_SMART = "smart_insights"
        const val CHANNEL_NAME = "Smart Insights"
        const val BASE_NOTIFICATION_ID = 5000
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_SMART,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "AI-powered usage insights and tips"
            }
            
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun showInsight(insight: SmartInsight) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            insight.id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                putExtra("insight_id", insight.id)
                putExtra("action_route", insight.actionRoute)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID_SMART)
                .setContentTitle(insight.title)
                .setContentText(insight.message)
                .setStyle(Notification.BigTextStyle().bigText(insight.message))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(getPriority(insight.type))
                .apply {
                    insight.actionLabel?.let { label ->
                        addAction(
                            Notification.Action.Builder(
                                null,
                                label,
                                pendingIntent
                            ).build()
                        )
                    }
                }
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
                .setContentTitle(insight.title)
                .setContentText(insight.message)
                .setStyle(Notification.BigTextStyle().bigText(insight.message))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
        }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val notificationId = BASE_NOTIFICATION_ID + insight.id.hashCode()
        notificationManager?.notify(notificationId, notification)
    }

    private fun getPriority(type: InsightType): Int {
        return when (type) {
            InsightType.CRITICAL_USAGE -> Notification.PRIORITY_HIGH
            InsightType.LIMIT_PREDICTION -> Notification.PRIORITY_HIGH
            InsightType.TOP_CONSUMER -> Notification.PRIORITY_DEFAULT
            else -> Notification.PRIORITY_LOW
        }
    }
}
