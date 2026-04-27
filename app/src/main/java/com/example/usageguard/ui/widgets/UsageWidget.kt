package com.example.usageguard.ui.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator // ⭐ الاستيراد الصحيح هنا
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider // ⭐ الاستيراد الصحيح للألوان
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.usageguard.MainActivity
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.settings.SettingsDataStore
import kotlinx.coroutines.flow.first

class UsageWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = DataUsageRepository(context)
        val settings = SettingsDataStore(context)

        // جلب البيانات مع التعامل مع الأخطاء لو الداتا لسه مفيش
        val appsList = try { repository.getAppsDataUsage().first() } catch (e: Exception) { emptyList() }
        val totalBytes = appsList.sumOf { it.usageBytes }
        val usedGB = totalBytes / (1024.0 * 1024.0 * 1024.0)

        val limitGB = try { settings.dataLimitGB.first() } catch (e: Exception) { 2.0 }
        val percentage = if (limitGB > 0) (usedGB / limitGB).coerceIn(0.0, 1.0) else 0.0

        provideContent {
            GlanceTheme {
                SmallWidgetContent(usedGB, limitGB, percentage.toFloat())
            }
        }
    }

    @Composable
    private fun SmallWidgetContent(usedGB: Double, limitGB: Double, progress: Float) {
        // ⭐ حل مشكلة הـ Night (تمرير نفس اللون للصباح والمساء للحفاظ على الثيم الدارك)
        val bgColor = ColorProvider(day = Color(0xFF161B27), night = Color(0xFF161B27))
        val accentBlue = ColorProvider(day = Color(0xFF3B82F6), night = Color(0xFF3B82F6))
        val textWhite = ColorProvider(day = Color.White, night = Color.White)
        val textGray = ColorProvider(day = Color(0xFF6B7280), night = Color(0xFF6B7280))
        val barBg = ColorProvider(day = Color(0xFF1C2333), night = Color(0xFF1C2333))
        val successGreen = ColorProvider(day = Color(0xFF34D399), night = Color(0xFF34D399))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {
            // Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .background(accentBlue)
                ) {}

                Spacer(modifier = GlanceModifier.width(6.dp))

                Text(
                    text = "GUARD",
                    style = TextStyle(
                        color = ColorProvider(day = Color(0xFF4B5563), night = Color(0xFF4B5563)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )

                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = TextStyle(
                        color = ColorProvider(day = Color(0xFF60A5FA), night = Color(0xFF60A5FA)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            // Middle
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "%.1f".format(usedGB),
                        style = TextStyle(
                            color = textWhite,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "GB",
                        style = TextStyle(
                            color = textGray,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = GlanceModifier.padding(start = 2.dp, bottom = 4.dp)
                    )
                }
                Text(
                    text = "of %.0f GB limit".format(limitGB),
                    style = TextStyle(color = textGray, fontSize = 9.sp)
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            // Footer
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                // ⭐ استخدام الـ LinearProgressIndicator الصحيح
                LinearProgressIndicator(
                    progress = progress,
                    modifier = GlanceModifier.fillMaxWidth().height(5.dp),
                    color = accentBlue,
                    backgroundColor = barBg
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "Protection Active",
                        style = TextStyle(color = textGray, fontSize = 9.sp),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = "%.1f left".format((limitGB - usedGB).coerceAtLeast(0.0)),
                        style = TextStyle(
                            color = successGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

// Receiver الخاص بالـ Widget
class UsageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UsageWidget()
}