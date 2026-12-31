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

    fun todaySummary(): com.example.usageguard.data.model.DeviceSummary =
        com.example.usageguard.data.model.DeviceSummary(
            id = "Pixel 8|android",
            name = "Pixel 8",
            platform = "android",
            day = "2026-12-31",
            totalSeconds = 12_480,
            netBytes = 45L * MB,
            apps = listOf(
                com.example.usageguard.data.model.DeviceAppUsage("Instagram", 3_120, 20L * MB),
                com.example.usageguard.data.model.DeviceAppUsage("YouTube", 2_940, 12L * MB),
                com.example.usageguard.data.model.DeviceAppUsage("Chrome", 1_860, 8L * MB),
                com.example.usageguard.data.model.DeviceAppUsage("WhatsApp", 1_200, 3L * MB),
                com.example.usageguard.data.model.DeviceAppUsage("Telegram", 900, 2L * MB)
            )
        )

    fun dashboard(): DashboardState = DashboardState(
        // الباقة = بيانات الموبايل بس، والتوزيع = موبايل + واي فاي (نفس أرقام النظام)
        totalUsedGB = 1.12,
        limitGB = 2.0,
        todayUseGB = 0.045,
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
            TopAppUsage("YouTube", "com.google.android.youtube", 240 * MB, 240 * MB),
            TopAppUsage("Instagram", "com.instagram.android", 180 * MB, 180 * MB),
            TopAppUsage("Gangster Vegas", "com.gangstervagas.game", 96 * MB, 96 * MB)
        ),
        dailyBytes = listOf(38L * MB, 52L * MB, 21L * MB, 64L * MB, 44L * MB, 29L * MB, 46L * MB),
        avgDailyBytes = 42 * MB,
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
            todaySummary = SampleData.todaySummary(),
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

/** معاينة نمط شاشة الصلاحيات برقم عربي فوقها */
@Composable
fun ShotPermissionStyle(
    number: String,
    style: com.example.usageguard.ui.permissions.PermissionStyle
) {
    Box(Modifier.fillMaxSize().background(com.example.usageguard.ui.design.UgColors.Bg)) {
        com.example.usageguard.ui.permissions.PermissionScreen(onAllGranted = {}, style = style)
        androidx.compose.material3.Text(
            text = number,
            color = com.example.usageguard.ui.design.UgColors.Gold,
            fontSize = 40.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).padding(top = 8.dp)
        )
    }
}

/** معاينة شاشة الإحصائيات ببيانات عيّنة كبيرة (نفس حالة التقرير) */
@Composable
fun ShotStatsFull() {
    val daily = (1..30).map { day ->
        val mb = when (day % 7) {
            0 -> 1200L
            1 -> 200L
            3 -> 2600L
            else -> 500L
        } * 1024L * 1024L
        com.example.usageguard.data.repository.DailyUsageData(
            date = System.currentTimeMillis() - (30 - day) * 86_400_000L,
            mobileBytes = mb / 5,
            wifiBytes = mb - mb / 5,
            totalBytes = mb
        )
    }
    com.example.usageguard.ui.statistcs.StatisticsScreen(
        onBack = {},
        viewModel = com.example.usageguard.ui.statistics.StatisticsViewModel(
            androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application
        ),
        previewState = com.example.usageguard.ui.statistics.StatisticsState(
            selectedYear = 2026,
            selectedMonth = 10,
            selectedMonthName = "نوفمبر 2026",
            dailyUsageList = daily,
            monthTotalBytes = 53_600_000_000L,
            monthMobileBytes = 2_280_000_000L,
            monthWifiBytes = 51_300_000_000L,
            topUsageDays = daily.sortedByDescending { it.totalBytes }.take(3),
            last3Months = emptyList(),
            isLoading = false
        )
    )
}

/** معاينة تاب الأجهزة ببيانات عيّنة: جهازين + لابتوب */
@Composable
fun ShotDevices() {
    com.example.usageguard.ui.devices.DevicesContent(
        state = com.example.usageguard.ui.devices.DevicesState(
            link = com.example.usageguard.data.DevicesStore.Link(
                host = "192.168.1.5",
                port = 47821,
                token = "tok",
                deviceId = "Pixel 8|android",
                desktopName = "Moaz-Laptop"
            ),
            thisPhone = com.example.usageguard.data.model.DeviceSummary(
                id = "Pixel 8|android",
                name = "Pixel 8",
                platform = "android",
                day = "2026-12-31",
                totalSeconds = 7_320,
                netBytes = 845L * 1024 * 1024,
                apps = listOf(
                    com.example.usageguard.data.model.DeviceAppUsage("Instagram", 3_120, 410L * 1024 * 1024),
                    com.example.usageguard.data.model.DeviceAppUsage("YouTube", 1_980, 260L * 1024 * 1024)
                )
            ),
            remoteDevices = listOf(
                com.example.usageguard.data.model.DeviceSummary(
                    id = "MacBook Pro|macos",
                    name = "MacBook Pro",
                    platform = "macos",
                    day = "2026-12-31",
                    totalSeconds = 14_580,
                    netBytes = 2_460L * 1024 * 1024,
                    apps = listOf(
                        com.example.usageguard.data.model.DeviceAppUsage("Chrome", 7_200, 1_420L * 1024 * 1024)
                    ),
                    estimated = true
                )
            ),
            lastSyncMillis = System.currentTimeMillis() - 4 * 60_000L
        )
    )
}
