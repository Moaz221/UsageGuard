package com.example.usageguard

import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.Icons
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.example.usageguard.ui.dashboard.AppLimitRow
import com.example.usageguard.ui.dashboard.DashboardHome
import com.example.usageguard.utils.BillingCycle
import com.example.usageguard.ui.dashboard.DashboardState
import com.example.usageguard.ui.dashboard.TopAppUsage
import com.example.usageguard.ui.settings.LimitPeriod
import com.example.usageguard.ui.settings.BlockMode
import androidx.compose.ui.unit.sp

/**
 * شاشات الداشبورد ببيانات عيّنة — للـ screenshots بتاعة التصميم بس (مش شغّالة في التطبيق).
 */
object SampleData {
    private const val MB = 1024L * 1024L
    private const val GB = 1024.0 * 1024.0 * 1024.0

    fun dashboard(): DashboardState = DashboardState(
        totalUsedGB = 1.62,
        limitGB = 2.0,
        todayUseGB = 0.205,
        mobileUseGB = 1.12,
        wifiUseGB = 0.50,
        isVpnEnabled = true,
        isRunning = true,
        alertThreshold = 0.8,
        limitPeriod = LimitPeriod.MONTHLY,
        currentCycleStart = BillingCycle.startMillis("MONTHLY", 1),
        daysRemaining = BillingCycle.daysRemaining("MONTHLY", 1),
        elapsedDays = BillingCycle.elapsedDays(BillingCycle.startMillis("MONTHLY", 1), System.currentTimeMillis()),
        billingCycleStartDay = 1,
        blockMode = BlockMode.TOP_3,
        hasPermission = true,
        topApps = listOf(
            TopAppUsage("YouTube", "com.google.android.youtube", 640 * MB, 640 * MB),
            TopAppUsage("Instagram", "com.instagram.android", 420 * MB, 180 * MB),
            TopAppUsage("Telegram", "org.telegram.messenger", 310 * MB, 90 * MB)
        ),
        dailyBytes = listOf(140L * MB, 98 * MB, 152 * MB, 205 * MB, 120 * MB, 88 * MB, 118 * MB),
        avgDailyBytes = 205 * MB,
        deltaPercent = 18,
        daysToEmpty = 3,
        daysEarly = 3,
        limitRows = listOf(
            AppLimitRow("YouTube", "com.google.android.youtube", 0.3, 180 * MB),
            AppLimitRow("Instagram", "com.instagram.android", 0.15, 168 * MB)
        )
    )
}

@Composable
fun ShotDashboard() {
    Box(Modifier.fillMaxSize()) {
        DashboardHome(
            state = SampleData.dashboard(),
            hasPermission = true,
            isOnMobileData = false,
            onVpnToggle = {},
            onBlockTopApp = {},
            onRequestPermission = {},
            onRefresh = {},
            onOpenInsights = {},
            onOpenAchievements = {},
            onOpenApps = {}
        )
    }
}


/** معاينة كارت إشعار بنفس نصوص الإشعار الحقيقية (مش سكرين شوت من النظام) */
@androidx.compose.runtime.Composable
fun ShotNotifCard(title: String, text: String, bigText: String) {
    androidx.compose.foundation.layout.Column(
        androidx.compose.ui.Modifier
            .fillMaxSize()
            .background(com.example.usageguard.ui.design.UgColors.Bg)
            .padding(androidx.compose.foundation.layout.PaddingValues(14.dp))
    ) {
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(40.dp))
        com.example.usageguard.ui.design.UgCard {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.Top,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier
                        .size(34.dp)
                        .background(com.example.usageguard.ui.design.UgColors.Gold, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Default.Warning,
                        contentDescription = null,
                        tint = com.example.usageguard.ui.design.UgColors.Bg,
                        modifier = androidx.compose.ui.Modifier.size(18.dp)
                    )
                }
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight(1f)) {
                    androidx.compose.material3.Text("حارس الاستهلاك · الآن", style = com.example.usageguard.ui.design.UgType.caption)
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(4.dp))
                    androidx.compose.material3.Text(title, style = com.example.usageguard.ui.design.UgType.bodyStrong)
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(6.dp))
                    androidx.compose.material3.Text(text, style = com.example.usageguard.ui.design.UgType.body)
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(6.dp))
                    androidx.compose.material3.Text(bigText, style = com.example.usageguard.ui.design.UgType.caption)
                }
            }
        }
    }
}

/** معاينة شريط التنقل العائم (التصميم ٥) على خلفية الشاشة */
@Composable
fun ShotNavBar(selectedIndex: Int = 0) {
    Box(
        Modifier.fillMaxSize().background(com.example.usageguard.ui.design.UgColors.Bg),
        contentAlignment = androidx.compose.ui.Alignment.BottomCenter
    ) {
        com.example.usageguard.ui.dashboard.UgFloatingNavBar(
            selectedIndex = selectedIndex,
            onItemClick = {}
        )
    }
}

/** معاينة التور (إطار العنصر + كارت الشرح) — للتحقق من التخطيط */
@Composable
fun ShotTour() {
    val steps = com.example.usageguard.ui.tour.Tours.statistics
    Box(Modifier.fillMaxSize().background(com.example.usageguard.ui.design.UgColors.Bg)) {
        // محتوى وهمي ورا التور
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().padding(16.dp)
        ) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(40.dp))
            com.example.usageguard.ui.design.UgCard {
                androidx.compose.material3.Text(
                    "تحليل الاستهلاك",
                    style = com.example.usageguard.ui.design.UgType.title
                )
                androidx.compose.material3.Text(
                    "شوف استهلاكك على مدار الوقت",
                    style = com.example.usageguard.ui.design.UgType.caption
                )
            }
        }
        com.example.usageguard.ui.tour.CoachTourOverlay(
            steps = steps,
            onDismiss = {},
            startStep = 0
        )
    }
}

/** معاينة نمط معيّن من شريط التنقل برقم عربي فوقه */
@Composable
fun ShotNavStyle(number: String, style: com.example.usageguard.ui.dashboard.NavStyle) {
    Box(
        Modifier.fillMaxSize().background(com.example.usageguard.ui.design.UgColors.Bg)
    ) {
        androidx.compose.material3.Text(
            text = number,
            color = com.example.usageguard.ui.design.UgColors.Gold,
            fontSize = 48.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.TopCenter)
                .padding(top = 40.dp)
        )
        com.example.usageguard.ui.dashboard.UgFloatingNavBar(
            selectedIndex = 0,
            onItemClick = {},
            style = style,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
        )
    }
}
