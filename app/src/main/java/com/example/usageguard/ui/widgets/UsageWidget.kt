package com.example.usageguard.ui.widgets

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.LocalContext
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity as startActivityWithIntent
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.usageguard.MainActivity
import com.example.usageguard.R
import com.example.usageguard.utils.BillingCycle
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.flow.first

class UsageWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = DataUsageRepository(context)
        val settings = SettingsDataStore(context)

        // ⭐ نفس حساب التطبيق: بيانات الموبايل من بداية دورة الفاتورة
        val period = try { settings.limitPeriod.first() } catch (e: Exception) { "MONTHLY" }
        val startDay = try { settings.billingCycleStartDay.first() } catch (e: Exception) { 1 }
        val cycleStart = BillingCycle.startMillis(period, startDay)

        val appsList = try {
            repository.getAppsDataUsage(cycleStart, includeWifi = false).first()
        } catch (e: Exception) {
            emptyList()
        }

        val totalBytes: Long = appsList.sumOf { it.usageBytes }
        val usedGB: Double = totalBytes / (1024.0 * 1024.0 * 1024.0)
        val limitGB: Double = try { settings.dataLimitGB.first() } catch (e: Exception) { 2.0 }
        val percentage: Double = if (limitGB > 0) (usedGB / limitGB).coerceIn(0.0, 1.0) else 0.0
        val remainingGB: Double = (limitGB - usedGB).coerceAtLeast(0.0)

        // ★ الإصلاح هنا: حدد الأنواع بوضوح ★
        val topApps: List<Pair<String, Double>> = try {
            appsList
                .sortedByDescending { it.usageBytes }
                .take(3)
                .map { app ->
                    val gb: Double = app.usageBytes / (1024.0 * 1024.0 * 1024.0)
                    val name: String = if (app.name.length > 10) {
                        app.name.take(10) + "…"
                    } else {
                        app.name
                    }
                    Pair(name, gb)
                }
        } catch (e: Exception) {
            emptyList<Pair<String, Double>>()
        }

        provideContent {
            GlanceTheme {
                WidgetContent(
                    usedGB = usedGB,
                    limitGB = limitGB,
                    remainingGB = remainingGB,
                    progress = percentage.toFloat(),
                    topApps = topApps
                )
            }
        }
    }

    // ═══════════════════════════════════════════
    // ★ الألوان الذهبية ★
    // ═══════════════════════════════════════════
    companion object WidgetColors {
        val bgDark = ColorProvider(
            day = Color(0xFF0D0D0F),
            night = Color(0xFF0D0D0F)
        )
        val cardBg = ColorProvider(
            day = Color(0xFF1A1A1E),
            night = Color(0xFF1A1A1E)
        )
        val gold = ColorProvider(
            day = Color(0xFFD4A017),
            night = Color(0xFFD4A017)
        )
        val goldLight = ColorProvider(
            day = Color(0xFFFFD54F),
            night = Color(0xFFFFD54F)
        )
        val goldDim = ColorProvider(
            day = Color(0xFF8B6914),
            night = Color(0xFF8B6914)
        )
        val textWhite = ColorProvider(
            day = Color(0xFFF5F5F5),
            night = Color(0xFFF5F5F5)
        )
        val textGray = ColorProvider(
            day = Color(0xFF8E8E93),
            night = Color(0xFF8E8E93)
        )
        val trackGray = ColorProvider(
            day = Color(0xFF2A2A2E),
            night = Color(0xFF2A2A2E)
        )
        val green = ColorProvider(
            day = Color(0xFF34C759),
            night = Color(0xFF34C759)
        )
        val red = ColorProvider(
            day = Color(0xFFEF4444),
            night = Color(0xFFEF4444)
        )
        val orange = ColorProvider(
            day = Color(0xFFF59E0B),
            night = Color(0xFFF59E0B)
        )
    }

    // ═══════════════════════════════════════════
    // ★★★ Widget Content ★★★
    // ═══════════════════════════════════════════
    @Composable
    private fun WidgetContent(
        usedGB: Double,
        limitGB: Double,
        remainingGB: Double,
        progress: Float,
        topApps: List<Pair<String, Double>>
    ) {
        val ctx = LocalContext.current
        val blockTopIntent = Intent(ctx, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_BLOCK_TOP_APP, true)
        }
        val statusColor = when {
            progress >= 0.9f -> red
            progress >= 0.6f -> orange
            else -> gold
        }

        val statusText = when {
            progress >= 0.9f -> ctx.getString(R.string.widget_status_critical)
            progress >= 0.6f -> ctx.getString(R.string.widget_status_warning)
            else -> ctx.getString(R.string.widget_status_safe)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgDark)
                .cornerRadius(20.dp)
                .padding(16.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {

            // ══════════════════════════════
            // ★ Header Row ★
            // ══════════════════════════════
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shield dot indicator
                Box(
                    modifier = GlanceModifier
                        .size(8.dp)
                        .cornerRadius(4.dp)
                        .background(gold)
                ) {}

                Spacer(modifier = GlanceModifier.width(6.dp))

                Text(
                    text = ctx.getString(R.string.widget_name),
                    style = TextStyle(
                        color = textGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )

                // Status badge
                Box(
                    modifier = GlanceModifier
                        .background(cardBg)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusText,
                        style = TextStyle(
                            color = statusColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            // ══════════════════════════════
            // ★ Main Usage Display ★
            // ══════════════════════════════
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                // Left: Usage number
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", usedGB),
                            style = TextStyle(
                                color = textWhite,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(3.dp))
                        Text(
                            text = ctx.getString(R.string.unit_gb),
                            style = TextStyle(
                                color = gold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = GlanceModifier.padding(bottom = 5.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = ctx.getString(R.string.widget_of_limit, limitGB),
                        style = TextStyle(
                            color = textGray,
                            fontSize = 10.sp
                        )
                    )
                }

                // Right: Percentage
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(java.util.Locale.US, "%d%%", (progress * 100).toInt()),
                        style = TextStyle(
                            color = statusColor,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = ctx.getString(R.string.widget_used_label),
                        style = TextStyle(
                            color = textGray,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            // ══════════════════════════════
            // ★ Progress Bar ★
            // ══════════════════════════════
            LinearProgressIndicator(
                progress = progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = statusColor,
                backgroundColor = trackGray
            )

            Spacer(modifier = GlanceModifier.height(10.dp))

            // ══════════════════════════════
            // ★ زرار "احجب أعلى تطبيق" ★
            // ══════════════════════════════
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = ctx.getString(R.string.widget_block_top),
                    style = TextStyle(
                        color = gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier
                        .background(cardBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clickable(startActivityWithIntent(blockTopIntent))
                )
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            // ══════════════════════════════
            // ★ Stats Row (3 items) ★
            // ══════════════════════════════
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .cornerRadius(12.dp)
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Remaining
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", remainingGB),
                        style = TextStyle(
                            color = green,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = ctx.getString(R.string.widget_left_label),
                        style = TextStyle(
                            color = textGray,
                            fontSize = 9.sp
                        )
                    )
                }

                // Divider
                Box(
                    modifier = GlanceModifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(trackGray)
                ) {}

                // Used today
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", usedGB),
                        style = TextStyle(
                            color = gold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = ctx.getString(R.string.widget_gb_used_label),
                        style = TextStyle(
                            color = textGray,
                            fontSize = 9.sp
                        )
                    )
                }

                // Divider
                Box(
                    modifier = GlanceModifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(trackGray)
                ) {}

                // Limit
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.0f", limitGB),
                        style = TextStyle(
                            color = textWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = ctx.getString(R.string.widget_gb_total_label),
                        style = TextStyle(
                            color = textGray,
                            fontSize = 9.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // ══════════════════════════════
            // ★ Top Apps ★
            // ══════════════════════════════
            if (topApps.isNotEmpty()) {
                Text(
                    text = ctx.getString(R.string.widget_top_usage),
                    style = TextStyle(
                        color = goldDim,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(cardBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    topApps.forEachIndexed { index, (name, gb) ->
                        val appProgress = if (limitGB > 0)
                            (gb / limitGB).toFloat().coerceIn(0f, 1f)
                        else 0f

                        val appColor = when {
                            appProgress >= 0.3f -> red
                            appProgress >= 0.15f -> orange
                            else -> gold
                        }

                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Rank number
                            Box(
                                modifier = GlanceModifier
                                    .size(18.dp)
                                    .cornerRadius(5.dp)
                                    .background(
                                        when (index) {
                                            0 -> ColorProvider(
                                                day = Color(0xFF3D2E0A),
                                                night = Color(0xFF3D2E0A)
                                            )
                                            1 -> ColorProvider(
                                                day = Color(0xFF2A2520),
                                                night = Color(0xFF2A2520)
                                            )
                                            else -> trackGray
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = TextStyle(
                                        color = when (index) {
                                            0 -> gold
                                            1 -> orange
                                            else -> textGray
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            Spacer(modifier = GlanceModifier.width(8.dp))

                            // App name
                            Text(
                                text = name,
                                style = TextStyle(
                                    color = textWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )

                            // Usage amount
                            Text(
                                text = if (gb >= 0.1) String.format(java.util.Locale.US, "%.1f GB", gb)
                                else String.format(java.util.Locale.US, "%.0f MB", gb * 1024),
                                style = TextStyle(
                                    color = appColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            // ══════════════════════════════
            // ★ Footer ★
            // ══════════════════════════════
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shield active indicator
                Box(
                    modifier = GlanceModifier
                        .size(6.dp)
                        .cornerRadius(3.dp)
                        .background(green)
                ) {}

                Spacer(modifier = GlanceModifier.width(5.dp))

                Text(
                    text = ctx.getString(R.string.widget_shield_active),
                    style = TextStyle(
                        color = green,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )

                Text(
                    text = ctx.getString(R.string.widget_tap_to_open),
                    style = TextStyle(
                        color = textGray,
                        fontSize = 9.sp
                    )
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Receiver
// ─────────────────────────────────────────────
class UsageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UsageWidget()
}