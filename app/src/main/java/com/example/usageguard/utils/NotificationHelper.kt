package com.example.usageguard.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.usageguard.MainActivity
import com.example.usageguard.R
import com.example.usageguard.ui.apps.AppItem

class NotificationHelper(rawContext: Context) {

    /** ⭐ بنبني الإشعارات بلغة التطبيق مش لغة الموبايل */
    private val context: Context = AppLocale.wrap(rawContext)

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
        const val NOTIFICATION_SHIELD_SUGGESTION = 3006

        private const val COLOR_GOLD = 0xFFD4A017.toInt()
        /** أقل مدة بين إشعارين من نفس النوع */
        private const val COOLDOWN_MS = 6L * 60L * 60L * 1000L
        /** أو لو الاستهلاك زاد بالنسبة دي (نقاط مئوية) */
        private const val GROWTH_PERCENT = 10
        private const val GATE_PREFS = "notif_gate"

        private const val COLOR_RED = 0xFFEF4444.toInt()
        private const val COLOR_ORANGE = 0xFFF59E0B.toInt()
        private const val COLOR_GREEN = 0xFF34C759.toInt()
    }

    init {
        createNotificationChannels()
    }

    // ⭐ أرقام لاتينية جوه النص العربي
    private fun str(resId: Int, vararg args: Any): String =
        DigitFormat.latin(context.getString(resId, *args))


    // ═══════════════════════════════════════════
    // ⭐ منع تكرار الإشعارات: إشعار واحد لكل نوع لكل فترة،
    //    أو لو الاستهلاك زاد بشكل واضح (١٠ نقطة مئوية)
    // ═══════════════════════════════════════════
    internal fun shouldPost(kind: String, percentNow: Int, cooldownMs: Long = COOLDOWN_MS): Boolean {
        val prefs = context.getSharedPreferences(GATE_PREFS, Context.MODE_PRIVATE)
        val lastMs = prefs.getLong("${kind}_ms", 0L)
        val lastPct = prefs.getInt("${kind}_pct", -1)
        val now = System.currentTimeMillis()

        val cooledDown = lastMs == 0L || now - lastMs >= cooldownMs
        val grewEnough = lastPct >= 0 && percentNow - lastPct >= GROWTH_PERCENT

        if (!cooledDown && !grewEnough) return false

        prefs.edit()
            .putLong("${kind}_ms", now)
            .putInt("${kind}_pct", percentNow)
            .apply()
        return true
    }

    // ═══════════════════════════════════════════
    // Channels
    // ═══════════════════════════════════════════
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)

            // ⭐ أندرويد مابيغيّرش اسم قناة اتعملت — لو لغة التطبيق اتغيرت نعيد إنشاء القنوات
            val prefs = context.getSharedPreferences("notif_channels", Context.MODE_PRIVATE)
            val usedLanguage = prefs.getString("language", null)
            val currentLanguage = AppLocale.current(context)
            if (usedLanguage != null && usedLanguage != currentLanguage) {
                runCatching {
                    nm.notificationChannels.forEach { channel ->
                        nm.deleteNotificationChannel(channel.id)
                    }
                    nm.cancelAll()
                }
            }
            prefs.edit().putString("language", currentLanguage).apply()

            val channels = listOf(
                NotificationChannel(
                    CHANNEL_GENERAL,
                    str(R.string.channel_general_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = str(R.string.channel_general_desc)
                    enableVibration(true)
                    lightColor = COLOR_GOLD
                },
                NotificationChannel(
                    CHANNEL_LIMIT,
                    str(R.string.channel_limit_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = str(R.string.channel_limit_desc)
                    enableVibration(true)
                    lightColor = COLOR_RED
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
                NotificationChannel(
                    CHANNEL_NETWORK,
                    str(R.string.channel_network_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = str(R.string.channel_network_desc)
                    enableVibration(true)
                    lightColor = COLOR_ORANGE
                },
                NotificationChannel(
                    CHANNEL_APP_BLOCK,
                    str(R.string.channel_limit_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = str(R.string.channel_limit_desc)
                    enableVibration(true)
                    lightColor = COLOR_RED
                },
                NotificationChannel(
                    CHANNEL_BACKGROUND,
                    str(R.string.app_name),
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = str(R.string.dashboard_subtitle)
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

    /**
     * زرار "احجب أعلى تطبيق" بيفتح التطبيق، لأن الحجب الفعلي محتاج الحماية (VPN) شغالة
     * ولو مش شغالة لازم موافقة المستخدم.
     */
    private fun getBlockTopAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_BLOCK_TOP_APP, true)
        }
        return PendingIntent.getActivity(
            context, 700, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** بيفتح التطبيق على شاشة الإعدادات */
    private fun getSettingsPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
        }
        return PendingIntent.getActivity(
            context, 900, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * إشعار بيبدأ بالسبب ("انت بتستهلك نت كتير") مش باسم الفيتشر.
     */
    fun showShieldSuggestion(percent: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val notif = NotificationCompat.Builder(context, CHANNEL_NETWORK)
            .setSmallIcon(R.drawable.ic_notif_network)
            .setContentTitle(str(R.string.shield_suggestion_title))
            .setContentText(str(R.string.shield_suggestion_text, percent))
            .setColor(COLOR_ORANGE)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(str(R.string.shield_suggestion_title))
                    .bigText(str(R.string.shield_suggestion_text, percent))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getSettingsPendingIntent())
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_notif_block,
                str(R.string.shield_suggestion_action),
                getSettingsPendingIntent()
            )
            .build()

        nm.notify(NOTIFICATION_SHIELD_SUGGESTION, notif)
    }

    // ═══════════════════════════════════════════
    // Format Helpers
    // ═══════════════════════════════════════════
    private fun formatUsageShort(gb: Double): String {
        return if (gb >= 0.1) {
            "${String.format(java.util.Locale.US, "%.1f", gb)} ${str(R.string.unit_gb)}"
        } else {
            "${String.format(java.util.Locale.US, "%.0f", gb * 1024)} ${str(R.string.unit_mb)}"
        }
    }

    // ═══════════════════════════════════════════
    // ★★★ 1. Background Monitor ★★★
    // ═══════════════════════════════════════════
    fun getBgMonitorNotification(contentText: String): Notification {
        val safeText = DigitFormat.latin(contentText)
        return NotificationCompat.Builder(context, CHANNEL_BACKGROUND)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(str(R.string.notif_bg_title))
            .setContentText(safeText)
            .setColor(COLOR_GOLD)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(getMainPendingIntent())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    fun updateBgMonitorNotification(content: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_BG_MONITOR, getBgMonitorNotification(content))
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
        if (!shouldPost("mobile_data", (usagePercent * 100).toInt(), COOLDOWN_MS * 2)) return
        val percent = (usagePercent * 100).toInt()
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val color = when {
            percent >= 90 -> COLOR_RED
            percent >= 70 -> COLOR_ORANGE
            else -> COLOR_GOLD
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_NETWORK)
            .setSmallIcon(R.drawable.ic_notif_network)
            .setContentTitle(str(R.string.notif_mobile_data_title))
            .setContentText(
                str(
                    R.string.notif_mobile_data_content,
                    formatUsageShort(usedGB),
                    limitGB
                )
            )
            .setColor(color)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(str(R.string.notif_mobile_data_title))
                    .setSummaryText("$percent%")
                    .bigText(
                        str(
                            R.string.notif_mobile_data_big_text,
                            usedGB,
                            limitGB,
                            remainingGB
                        )
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(1))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                R.drawable.ic_notification, str(R.string.notif_action_open_app),
                getMainPendingIntent(10)
            )
            .addAction(
                R.drawable.ic_notif_wifi, str(R.string.notif_action_wifi),
                getWifiSettingsPendingIntent()
            )
            .build()

        nm.notify(NOTIFICATION_MOBILE_DATA, notif)
    }

    // ═══════════════════════════════════════════
    // ★★★ 3. Limit Warning ★★★
    // ═══════════════════════════════════════════
    /**
     * @param topApps أعلى التطبيقات استهلاكاً (بنعرض أول 3 بالأرقام)
     * @param daysUntilEmpty كام يوم باقي على ما الباقة تخلص (null = مش معروف)
     */
    fun showLimitWarningNotification(
        usedGB: Double,
        limitGB: Double,
        threshold: Int,
        topApps: List<AppItem> = emptyList(),
        daysUntilEmpty: Int? = null
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val percentNow = if (limitGB > 0) ((usedGB / limitGB) * 100).toInt() else threshold
        if (!shouldPost("limit_warning", percentNow)) return
        val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)

        val color = when {
            threshold >= 90 -> COLOR_RED
            threshold >= 70 -> COLOR_ORANGE
            else -> COLOR_GOLD
        }

        val topAppsLine = if (topApps.isEmpty()) {
            ""
        } else {
            topApps.take(3)
                .joinToString(" · ") { "${it.name} ${formatUsageShort(it.usageGB())}" }
        }

        val etaLine = when {
            daysUntilEmpty == null -> ""
            daysUntilEmpty <= 0 -> str(R.string.notif_eta_today)
            else -> str(R.string.notif_eta_line, daysUntilEmpty)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(R.drawable.ic_notif_warning)
            .setContentTitle(str(R.string.notif_limit_warning_title))
            .setContentText(
                str(
                    R.string.notif_limit_warning_content,
                    threshold
                )
            )
            .setColor(color)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(str(R.string.notif_limit_warning_title))
                    .setSummaryText("$threshold%")
                    .bigText(
                        buildString {
                            append(str(R.string.notif_limit_warning_big_text, usedGB, limitGB, threshold))
                            if (topAppsLine.isNotEmpty()) {
                                append("\n\n")
                                append(str(R.string.notif_top_apps_line, topAppsLine))
                            }
                            if (etaLine.isNotEmpty()) {
                                append("\n")
                                append(etaLine)
                            }
                        }
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(2))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setProgress(100, threshold, false)
            .addAction(
                R.drawable.ic_notification, str(R.string.notif_action_view_details),
                getMainPendingIntent(20)
            )

        if (topApps.isNotEmpty()) {
            builder.addAction(
                R.drawable.ic_notif_block, str(R.string.notif_action_block_top),
                getBlockTopAppPendingIntent()
            )
        }

        nm.notify(NOTIFICATION_LIMIT_WARNING, builder.build())
    }

    // ═══════════════════════════════════════════
    // ★★★ 4. Limit Reached ★★★
    // ═══════════════════════════════════════════
    fun showLimitReachedNotification(
        usedGB: Double,
        limitGB: Double
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (!shouldPost("limit_reached", 100 + ((usedGB - limitGB).coerceAtLeast(0.0) * 10).toInt())) return
        val overageGB = (usedGB - limitGB).coerceAtLeast(0.0)

        val bigText = buildString {
            append(str(R.string.notif_limit_reached_big_text, usedGB, limitGB))
            if (overageGB > 0) {
                append("\n")
                append(str(R.string.notif_reached_over, formatUsageShort(overageGB)))
            }
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_LIMIT)
            .setSmallIcon(R.drawable.ic_notif_block)
            .setContentTitle(str(R.string.notif_limit_reached_title))
            .setContentText(str(R.string.notif_limit_reached_content, limitGB))
            .setColor(COLOR_RED)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(str(R.string.notif_limit_reached_title))
                    .bigText(bigText)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(getMainPendingIntent(3))
            .setAutoCancel(true)
            .setGroup(GROUP_USAGE)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setProgress(100, 100, false)
            .setFullScreenIntent(getMainPendingIntent(30), true)
            .addAction(
                R.drawable.ic_notification, str(R.string.notif_action_manage),
                getMainPendingIntent(31)
            )
            .addAction(
                R.drawable.ic_notif_warning, str(R.string.notif_action_increase_limit),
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
            .setContentTitle(str(R.string.notif_app_blocked_title))
            .setContentText(str(R.string.notif_app_blocked_content, appName, limitGB))
            .setColor(COLOR_RED)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(str(R.string.notif_app_blocked_title))
                    .bigText(str(R.string.notif_app_blocked_big_text, appName, limitGB))
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(getMainPendingIntent(4))
            .setAutoCancel(true)
            .setGroup(GROUP_BLOCK)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .addAction(
                R.drawable.ic_notification, str(R.string.notif_action_manage),
                getMainPendingIntent(40)
            )
            .build()

        nm.notify(appName.hashCode(), notif)
        showBlockGroupSummary(nm)
    }

    private fun showBlockGroupSummary(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val summary = NotificationCompat.Builder(context, CHANNEL_APP_BLOCK)
                .setSmallIcon(R.drawable.ic_notif_block)
                .setContentTitle(str(R.string.notif_blocked_group_title))
                .setContentText(str(R.string.notif_blocked_group_text))
                .setColor(COLOR_RED)
                .setGroup(GROUP_BLOCK)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(getMainPendingIntent(5))
                .setStyle(
                    NotificationCompat.InboxStyle()
                        .setSummaryText(str(R.string.notif_blocked_group_text))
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
            .setContentTitle(str(R.string.notif_daily_title, percent))
            .setContentText(
                str(
                    R.string.notif_daily_content,
                    formatUsageShort(usedGB),
                    formatUsageShort(remainingGB)
                )
            )
            .setColor(color)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(getMainPendingIntent(6))
            .setAutoCancel(true)
            .setProgress(100, percent, false)

        if (topApps.isNotEmpty()) {
            val inboxStyle = NotificationCompat.InboxStyle()
                .setBigContentTitle(str(R.string.notif_daily_title, percent))
                .setSummaryText(str(R.string.notif_daily_content, formatUsageShort(usedGB), formatUsageShort(limitGB)))

            topApps.take(3).forEachIndexed { i, (name, gb) ->
                inboxStyle.addLine("${i + 1}. $name · ${formatUsageShort(gb)}")
            }

            builder.setStyle(inboxStyle)
        }

        builder.addAction(
            R.drawable.ic_notification, str(R.string.notif_action_details),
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
