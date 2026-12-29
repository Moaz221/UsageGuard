package com.example.usageguard.ui.dashboard

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.usageguard.R
import com.example.usageguard.data.model.InsightAction
import com.example.usageguard.ui.apps.AppsScreen
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.components.UsageGuardBanner
import com.example.usageguard.ui.settings.BlockMode
import com.example.usageguard.ui.settings.LimitPeriod
import com.example.usageguard.ui.settings.SettingsScreen
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.utils.DataSizeFormatter
import kotlinx.coroutines.delay

sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val labelRes: Int
) {
    data object Home : BottomNavItem("home", Icons.Default.Home, R.string.nav_home)
    data object Statistics : BottomNavItem("statistics", Icons.Default.BarChart, R.string.nav_statistics)
    data object Apps : BottomNavItem("apps", Icons.AutoMirrored.Filled.List, R.string.nav_apps)
    data object Settings :
        BottomNavItem("settings", Icons.Default.Settings, R.string.nav_settings)
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    initialNavIndex: Int = 0
) {

    val state by viewModel.state.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val vpnNeedsPermission by viewModel.vpnNeedsPermission.collectAsState()
    val isOnMobileData by viewModel.isOnMobileData.collectAsState()

    var selectedNavItem by remember(initialNavIndex) { mutableIntStateOf(initialNavIndex) }

    // ⭐ إعادة فحص الصلاحية والبيانات لما المستخدم يرجع من إعدادات النظام
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDashboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    
    // ⭐ State للشاشات الفرعية
    var showInsights by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }
    
    val context = LocalContext.current

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnPermissionGranted()
        } else {
            viewModel.onVpnPermissionDenied()
        }
    }

    LaunchedEffect(vpnNeedsPermission) {
        if (vpnNeedsPermission) {
            val vpnIntent = VpnService.prepare(context)
            if (vpnIntent != null) {
                vpnPermissionLauncher.launch(vpnIntent)
            } else {
                viewModel.onVpnPermissionGranted()
            }
        }
    }

    LaunchedEffect(isOnMobileData) {
        if (isOnMobileData) {
            delay(2000)
            viewModel.sendMobileDataWarning()
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        bottomBar = {
            Column {
                UsageGuardBanner()
                DashboardBottomNavBar(
                    selectedIndex = selectedNavItem,
                    onItemClick = { selectedNavItem = it }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppColors.Background)
        ) {
            when {
                showInsights -> {
                    com.example.usageguard.ui.insights.InsightsScreen(
                        onBack = { showInsights = false },
                        onActionClick = { insight ->
                            when (val action = InsightAction.fromRoute(insight.actionRoute)) {
                                
                                // 🛡️ تشغيل الـ Shield/VPN
                                InsightAction.ActivateShield,
                                InsightAction.BlockAll -> {
                                    if (!state.isVpnEnabled) viewModel.toggleVpn()
                                    showInsights = false
                                }
                                
                                // 📊 شاشة الإحصائيات
                                InsightAction.ViewStatistics -> {
                                    selectedNavItem = 1  // Statistics tab
                                    showInsights = false
                                }
                                
                                // 📱 شاشة التطبيقات (Apps)
                                InsightAction.SetAppLimits,
                                InsightAction.EnableSmartMode -> {
                                    selectedNavItem = 2  // Apps tab
                                    showInsights = false
                                }
                                
                                // ⚙️ Settings (للـ schedule)
                                InsightAction.AddNightSchedule -> {
                                    selectedNavItem = 3  // Settings tab
                                    showInsights = false
                                }
                                
                                // 🚫 بلوك تطبيق معين
                                is InsightAction.BlockApp -> {
                                    viewModel.blockSpecificApp(action.packageName)
                                    selectedNavItem = 2  // يروح للـ Apps screen يشوف إن الأبلكيشن اتبلوك
                                    showInsights = false
                                }
                                
                                // 🔍 مراجعة تطبيق
                                is InsightAction.ReviewApp -> {
                                    selectedNavItem = 2  // Apps tab
                                    showInsights = false
                                    // ممكن نضيف بعدين highlight للتطبيق المحدد
                                }
                                
                                // 📶 WiFi Only لتطبيق
                                is InsightAction.SetWifiOnly -> {
                                    viewModel.setAppWifiOnly(action.packageName)
                                    selectedNavItem = 2
                                    showInsights = false
                                }
                                
                                // ❓ غير معروف - مفيش action
                                InsightAction.Unknown -> {
                                    // مش هيحصل حاجة، الزرار مش موجود أصلاً في الـ UI
                                }
                            }
                        }
                    )
                }
                
                showAchievements -> {
                    com.example.usageguard.ui.achievements.AchievementsScreen(
                        onBack = { showAchievements = false }
                    )
                }
                
                else -> {
                    when (selectedNavItem) {
                        0 -> {
                            DashboardHomeContent(
                                state = state,
                                hasPermission = hasPermission,
                                isOnMobileData = isOnMobileData,
                                onVpnToggle = { viewModel.toggleVpn() },
                                onRequestUsagePermission = {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                },
                                onRefresh = { viewModel.refreshDashboard() },
                                onOpenInsights = { showInsights = true },
                                onOpenAchievements = { showAchievements = true }
                            )
                        }

                        1 -> {
                            val statsViewModel: StatisticsViewModel = viewModel()
                            StatisticsScreen(
                                viewModel = statsViewModel,
                                onBack = { selectedNavItem = 0 }
                            )
                        }

                        2 -> AppsScreen()
                        3 -> SettingsScreen()
                    }
                }
            }

            if (isLoading) {
                LoadingOverlay()
            }
        }
    }
}

// ═══════════════════════════════════════════════
// Home Content - الترتيب الجديد
// ═══════════════════════════════════════════════
@Composable
private fun DashboardHomeContent(
    state: DashboardState,
    hasPermission: Boolean,
    isOnMobileData: Boolean,
    onVpnToggle: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DashboardHeader(
            isVpnEnabled = state.isVpnEnabled,
            onRefresh = onRefresh
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (isOnMobileData) {
            MobileDataWarningBanner(
                usagePercent = if (state.limitGB > 0) state.totalUsedGB / state.limitGB else 0.0,
                usedGB = state.totalUsedGB,
                limitGB = state.limitGB
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (!hasPermission) {
            PermissionWarningCard(onRequestPermission = onRequestUsagePermission)
            Spacer(modifier = Modifier.height(18.dp))
        }

        BillingCycleInfoCard(
            limitPeriod = state.limitPeriod,
            daysRemaining = state.daysRemaining,
            blockMode = state.blockMode
        )

        Spacer(modifier = Modifier.height(18.dp))

        // ★ الدايرة الجديدة بدل TODAY'S CONSUMPTION ★
        CircularConsumptionCard(
            usedGB = state.totalUsedGB,
            limitGB = state.limitGB
        )

        Spacer(modifier = Modifier.height(18.dp))

        // ★ Data Shield Card ★
        DataShieldCard(
            isEnabled = state.isVpnEnabled,
            onToggle = onVpnToggle
        )

        Spacer(modifier = Modifier.height(18.dp))

        QuickStatsRow(
            todayUse = state.todayUseGB,
            videoUse = state.videoUseGB,
            otherUse = state.otherUseGB
        )

        Spacer(modifier = Modifier.height(18.dp))

        // ★ Smart Insights Card ★
        SmartInsightsQuickAccessCard(onClick = onOpenInsights)

        Spacer(modifier = Modifier.height(18.dp))

        // ★ Achievements Card ★
        AchievementsQuickCard(onClick = onOpenAchievements)

        Spacer(modifier = Modifier.height(18.dp))

        ActiveScheduleCard()

        Spacer(modifier = Modifier.height(18.dp))

        RecentAlertsCard(alerts = state.recentAlerts)

        Spacer(modifier = Modifier.height(18.dp))

        NetworkUsageSplitCard(
            mobileUsed = state.mobileUseGB,
            wifiUsed = state.wifiUseGB
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ═══════════════════════════════════════════════
// Smart Insights Quick Card
// ═══════════════════════════════════════════════
@Composable
private fun SmartInsightsQuickAccessCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val store = remember { com.example.usageguard.data.InsightsDataStore(context) }
    val insights by store.insights.collectAsState(initial = emptyList())
    val unreadCount = insights.count { !it.isRead }
    
    if (insights.isEmpty()) return
    
    val topInsight = insights.firstOrNull() ?: return
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = topInsight.type.color.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            topInsight.type.color.copy(alpha = 0.15f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🤖", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.dash_smart_insights),
                            color = AppColors.TextWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (unreadCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(AppColors.Red, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dash_new_badge, unreadCount),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.dash_insights_available, insights.size),
                        color = AppColors.TextGray,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = topInsight.type.color,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Top insight preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        AppColors.Background,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = topInsight.type.icon,
                    contentDescription = null,
                    tint = topInsight.type.color,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = topInsight.title,
                        color = AppColors.TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = topInsight.message,
                        color = AppColors.TextGray,
                        fontSize = 11.sp,
                        maxLines = 2,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════
// Achievements Quick Card
// ═══════════════════════════════════════════════
@Composable
private fun AchievementsQuickCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val store = remember { com.example.usageguard.data.AchievementsDataStore(context) }
    val totalPoints by store.totalPoints.collectAsState(initial = 0)
    val unlocked by store.unlockedAchievements.collectAsState(initial = emptyList())
    val challenge by store.currentChallenge.collectAsState(initial = null)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(22.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            AppColors.AccentDark.copy(alpha = 0.4f),
                            AppColors.AccentGold.copy(alpha = 0.3f)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(18.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                AppColors.AccentGold.copy(alpha = 0.30f),
                                RoundedCornerShape(13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = AppColors.AccentGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dash_achievements),
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.dash_points, totalPoints),
                                color = AppColors.AccentGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .background(AppColors.TextGray, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.dash_unlocked, unlocked.size),
                                color = AppColors.TextGray,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                challenge?.let { ch ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                AppColors.Background.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🏆", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dash_active_challenge),
                                color = AppColors.AccentGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.dash_challenge_progress,
                                    ch.currentUsageGB,
                                    ch.targetGB,
                                    ch.daysRemaining()
                                ),
                                color = AppColors.TextWhite,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${(ch.progressPercent() * 100).toInt()}%",
                            color = if (ch.currentUsageGB <= ch.targetGB) 
                                AppColors.Green else AppColors.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveScheduleCard() {
    val context = LocalContext.current
    val store = remember { com.example.usageguard.data.SchedulesDataStore(context) }
    val schedules by store.schedules.collectAsState(initial = emptyList())
    val activeSchedules = schedules.filter { it.isActiveNow() }
    
    if (activeSchedules.isEmpty()) return
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Green.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            AppColors.Green.copy(alpha = 0.15f),
                            RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = AppColors.Green,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dash_active_schedules),
                        color = AppColors.TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.dash_rules_running, activeSchedules.size),
                        color = AppColors.Green,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(AppColors.Green, CircleShape)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            activeSchedules.take(2).forEach { rule ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            AppColors.Background,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = rule.emoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rule.name,
                            color = AppColors.TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.dash_until, rule.endTimeStr()),
                            color = AppColors.TextGray,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(AppColors.Green, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.status_active),
                            color = AppColors.Background,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (activeSchedules.indexOf(rule) < activeSchedules.lastIndex) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ CircularConsumptionCard - الكارت الجديد ★★★
// ═══════════════════════════════════════════════
@Composable
private fun CircularConsumptionCard(
    usedGB: Double,
    limitGB: Double
) {
    val gaugeTitle = stringResource(R.string.dash_cycle_consumption)
    val percentage = if (limitGB > 0) (usedGB / limitGB).toFloat().coerceIn(0f, 1f) else 0f
    val safePercentage = if (percentage.isNaN()) 0f else percentage

    val animatedPercentage by animateFloatAsState(
        targetValue = safePercentage,
        animationSpec = tween(durationMillis = 1400),
        label = "gauge_anim"
    )

    val gaugeColor by animateColorAsState(
        targetValue = when {
            safePercentage > 0.8f -> AppColors.Red
            safePercentage > 0.6f -> AppColors.Orange
            else -> AppColors.AccentGold
        },
        animationSpec = tween(500),
        label = "gauge_color"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // العنوان + النسبة
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gaugeTitle,
                    color = AppColors.AccentGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .background(
                            color = gaugeColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${(safePercentage * 100).toInt()}%",
                        color = gaugeColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ★ الدايرة ★
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(230.dp)
            ) {
                // Outer glow
                Canvas(modifier = Modifier.size(210.dp)) {
                    val strokeWidth = 18.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2
                    drawArc(
                        color = gaugeColor.copy(alpha = 0.08f),
                        startAngle = 135f,
                        sweepAngle = 270f * animatedPercentage,
                        useCenter = false,
                        style = Stroke(
                            width = strokeWidth + 10.dp.toPx(),
                            cap = StrokeCap.Round
                        ),
                        topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                        size = Size(radius * 2, radius * 2)
                    )
                }

                // Main arc
                Canvas(modifier = Modifier.size(210.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                    val arcSize = Size(radius * 2, radius * 2)

                    // Track
                    drawArc(
                        color = AppColors.TrackGray,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )

                    // Fill gradient ★ ذهبي ★
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                AppColors.AccentDark,
                                AppColors.AccentGold,
                                AppColors.AccentLight,
                                gaugeColor
                            )
                        ),
                        startAngle = 135f,
                        sweepAngle = 270f * animatedPercentage,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )

                    // Dashed dots
                    val innerRadius = radius - strokeWidth * 0.9f
                    val dashCount = 40
                    val dashAngle = 360f / dashCount
                    for (i in 0 until dashCount) {
                        val angle = Math.toRadians((135f + i * dashAngle).toDouble())
                        val cx =
                            center.x + innerRadius * kotlin.math.cos(angle).toFloat()
                        val cy =
                            center.y + innerRadius * kotlin.math.sin(angle).toFloat()
                        drawCircle(
                            color = AppColors.AccentGold.copy(alpha = 0.15f),
                            radius = 1.2.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Center content
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DataSizeFormatter.formatValue(usedGB),
                        color = AppColors.TextWhite,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = DataSizeFormatter.formatUnit(usedGB),
                        color = AppColors.AccentGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.used_today),
                        color = AppColors.TextGray,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // تحت الدايرة
            Row(
                modifier = Modifier
                    .background(
                        color = AppColors.AccentGold.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.of_limit_gauge, limitGB),
                    color = AppColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// DashboardHeader ★ ذهبي ★
// ─────────────────────────────────────────────
@Composable
private fun DashboardHeader(
    isVpnEnabled: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = stringResource(R.string.dashboard_title),
                color = AppColors.TextWhite,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.dashboard_subtitle),
                color = AppColors.TextGray,
                fontSize = 12.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(isVpnEnabled = isVpnEnabled)
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(38.dp)
                    .background(color = AppColors.CardBackground, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// StatusBadge
// ─────────────────────────────────────────────
@Composable
private fun StatusBadge(isVpnEnabled: Boolean) {
    val bgColor =
        if (isVpnEnabled) AppColors.AccentGold.copy(alpha = 0.15f) else AppColors.TrackGray
    val textColor = if (isVpnEnabled) AppColors.AccentGold else AppColors.TextGray

    Row(
        modifier = Modifier
            .background(color = bgColor, shape = RoundedCornerShape(50.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(
                    color = if (isVpnEnabled) AppColors.AccentGold else AppColors.TextGray,
                    shape = CircleShape
                )
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = if (isVpnEnabled) stringResource(R.string.status_active)
            else stringResource(R.string.status_off),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─────────────────────────────────────────────
// BillingCycleInfoCard ★ ذهبي ★
// ─────────────────────────────────────────────
@Composable
private fun BillingCycleInfoCard(
    limitPeriod: LimitPeriod,
    daysRemaining: Int,
    blockMode: BlockMode
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dash_cycle, periodLabel(limitPeriod)),
                        color = AppColors.TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            color = if (daysRemaining <= 3)
                                AppColors.Red.copy(alpha = 0.13f)
                            else
                                AppColors.AccentGold.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.dash_days_left,
                            daysRemaining,
                            daysRemaining
                        ),
                        color = if (daysRemaining <= 3) AppColors.Red else AppColors.AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = AppColors.Background,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(
                            color = AppColors.TextGray.copy(alpha = 0.15f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        val strokeW = 1.5.dp.toPx()
                        drawLine(
                            color = Color(0xFF6B7280),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, 0f),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color(0xFF6B7280),
                            radius = size.minDimension / 2,
                            style = Stroke(width = strokeW)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dash_auto_block_label, blockModeLabel(blockMode)),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// MobileDataWarningBanner
// ─────────────────────────────────────────────
@Composable
private fun MobileDataWarningBanner(
    usagePercent: Double,
    usedGB: Double,
    limitGB: Double
) {
    val safeUsagePercent =
        if (usagePercent.isNaN() || usagePercent.isInfinite()) 0.0 else usagePercent
    val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)
    val percentInt = (safeUsagePercent * 100).toInt().coerceIn(0, 100)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.Orange.copy(alpha = 0.09f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = AppColors.Orange.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = AppColors.Orange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mobile_data_warning_title),
                    color = AppColors.Orange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        R.string.mobile_data_warning_desc,
                        percentInt,
                        remainingGB
                    ),
                    color = AppColors.TextWhite,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.mobile_data_warning_tip),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// PermissionWarningCard
// ─────────────────────────────────────────────
@Composable
private fun PermissionWarningCard(onRequestPermission: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRequestPermission() },
        colors = CardDefaults.cardColors(containerColor = AppColors.Orange.copy(alpha = 0.09f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = AppColors.Orange.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val stroke = 1.8.dp.toPx()
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path,
                        color = Color(0xFFF97316),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color(0xFFF97316),
                        start = Offset(size.width / 2f, size.height * 0.35f),
                        end = Offset(size.width / 2f, size.height * 0.65f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFFF97316),
                        radius = stroke * 0.8f,
                        center = Offset(size.width / 2f, size.height * 0.78f)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.permission_required_title),
                    color = AppColors.Orange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.permission_required_desc),
                    color = AppColors.TextWhite.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = null,
                tint = AppColors.Orange,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ DataShieldCard - أيقونات Material بدل drawable ★★★
// ═══════════════════════════════════════════════
@Composable
private fun DataShieldCard(isEnabled: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // ★ أيقونة Shield من Material Icons ★
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = if (isEnabled)
                                AppColors.AccentGold.copy(alpha = 0.14f)
                            else
                                AppColors.TrackGray,
                            shape = RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Data Shield",
                        tint = if (isEnabled) AppColors.AccentGold else AppColors.TextGray,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.data_shield),
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        // ★ أيقونة صغيرة جنب الاسم ★
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = if (isEnabled) AppColors.AccentGold else AppColors.TextGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(AppColors.Green, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = if (isEnabled)
                                stringResource(R.string.vpn_active_desc)
                            else
                                stringResource(R.string.vpn_off_desc),
                            color = if (isEnabled) AppColors.Green else AppColors.TextGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Switch(
                checked = isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AppColors.AccentGold,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TrackGray,
                    checkedBorderColor = AppColors.AccentGold,
                    uncheckedBorderColor = AppColors.TrackGray
                )
            )
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ NetworkUsageSplitCard - أيقونات Material ★★★
// ═══════════════════════════════════════════════
@Composable
private fun NetworkUsageSplitCard(
    mobileUsed: Double,
    wifiUsed: Double
) {
    val total = mobileUsed + wifiUsed
    val mobileProgress = if (total > 0) (mobileUsed / total).toFloat() else 0f
    val wifiProgress = if (total > 0) (wifiUsed / total).toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            Text(
                text = stringResource(R.string.dash_network_split),
                color = AppColors.TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ★ Mobile row - أيقونة SignalCellularAlt ★
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = AppColors.Orange.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = AppColors.Orange.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SignalCellularAlt,
                        contentDescription = "Mobile Data",
                        tint = AppColors.Orange,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dash_mobile_data),
                        color = AppColors.TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { mobileProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AppColors.Orange,
                        trackColor = AppColors.TrackGray
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = DataSizeFormatter.format(mobileUsed),
                    color = AppColors.Orange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ★ WiFi row - أيقونة Wifi ★
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = AppColors.AccentGold.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = AppColors.AccentGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "WiFi",
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dash_wifi),
                        color = AppColors.TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { wifiProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = AppColors.AccentGold,
                        trackColor = AppColors.TrackGray
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = DataSizeFormatter.format(wifiUsed),
                    color = AppColors.AccentGold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// RecentAlertsCard ★ ذهبي ★
// ─────────────────────────────────────────────
@Composable
private fun RecentAlertsCard(alerts: List<AppAlert>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.recent_alerts),
                    color = AppColors.TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .background(
                            color = AppColors.AccentGold.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${alerts.size}",
                        color = AppColors.AccentGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (alerts.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_alerts_yet),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            } else {
                alerts.forEachIndexed { index, alert ->
                    AlertItem(alert = alert)
                    if (index != alerts.lastIndex) Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// AlertItem
// ─────────────────────────────────────────────
@Composable
private fun AlertItem(alert: AppAlert) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = AppColors.Background, shape = RoundedCornerShape(14.dp))
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    color = when (alert.severity) {
                        AlertSeverity.WARNING -> AppColors.Orange.copy(alpha = 0.12f)
                        AlertSeverity.CRITICAL -> AppColors.Red.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                packageName = alert.packageName,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 7
            )
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = alert.appName,
                color = AppColors.TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${alert.alertMessage} • ${alert.timeAgo}",
                color = AppColors.TextGray,
                fontSize = 11.sp
            )
        }
        Canvas(modifier = Modifier.size(20.dp)) {
            when (alert.severity) {
                AlertSeverity.WARNING -> {
                    val stroke = 1.5.dp.toPx()
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width / 2f, 2.dp.toPx())
                        lineTo(size.width - 2.dp.toPx(), size.height - 2.dp.toPx())
                        lineTo(2.dp.toPx(), size.height - 2.dp.toPx())
                        close()
                    }
                    drawPath(
                        path,
                        color = Color(0xFFF59E0B),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawLine(
                        Color(0xFFF59E0B),
                        Offset(size.width / 2f, size.height * 0.4f),
                        Offset(size.width / 2f, size.height * 0.65f),
                        stroke,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        Color(0xFFF59E0B),
                        stroke * 0.7f,
                        Offset(size.width / 2f, size.height * 0.78f)
                    )
                }

                AlertSeverity.CRITICAL -> {
                    val stroke = 1.5.dp.toPx()
                    drawCircle(color = Color(0xFFF87171), style = Stroke(width = stroke))
                    drawLine(
                        Color(0xFFF87171),
                        Offset(size.width * 0.3f, size.height * 0.3f),
                        Offset(size.width * 0.7f, size.height * 0.7f),
                        stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color(0xFFF87171),
                        Offset(size.width * 0.7f, size.height * 0.3f),
                        Offset(size.width * 0.3f, size.height * 0.7f),
                        stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// QuickStatsRow ★ ذهبي ★
// ─────────────────────────────────────────────
@Composable
private fun QuickStatsRow(todayUse: Double, videoUse: Double, otherUse: Double) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(
                label = stringResource(R.string.stat_today),
                value = DataSizeFormatter.format(todayUse),
                color = AppColors.AccentGold
            )
            DividerVertical()
            StatItem(
                label = stringResource(R.string.stat_video),
                value = DataSizeFormatter.format(videoUse),
                color = AppColors.Orange
            )
            DividerVertical()
            StatItem(
                label = stringResource(R.string.stat_other),
                value = DataSizeFormatter.format(otherUse),
                color = AppColors.Green
            )
        }
    }
}

@Composable
private fun DividerVertical() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(38.dp)
            .background(AppColors.TrackGray)
    )
}

@Composable
private fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = color,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = AppColors.TextGray, fontSize = 11.sp)
    }
}

// ─────────────────────────────────────────────
// LoadingOverlay
// ─────────────────────────────────────────────
@Composable
private fun LoadingOverlay() {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.loading))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 34.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LottieAnimation(
                    composition = composition,
                    iterations = LottieConstants.IterateForever,
                    modifier = Modifier.size(120.dp)
                )
                Text(
                    text = stringResource(R.string.loading_data),
                    color = AppColors.TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// BottomNavBar ★ ذهبي ★
// ─────────────────────────────────────────────
@Composable
private fun DashboardBottomNavBar(selectedIndex: Int, onItemClick: (Int) -> Unit) {
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Statistics,
        BottomNavItem.Apps,
        BottomNavItem.Settings
    )
    NavigationBar(
        containerColor = AppColors.CardBackground,
        modifier = Modifier.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {
        items.forEachIndexed { index, item ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.labelRes),
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = { Text(text = stringResource(item.labelRes), fontSize = 12.sp) },
                selected = selectedIndex == index,
                onClick = { onItemClick(index) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AppColors.AccentGold,
                    selectedTextColor = AppColors.AccentGold,
                    unselectedIconColor = AppColors.TextGray,
                    unselectedTextColor = AppColors.TextGray,
                    indicatorColor = AppColors.AccentGold.copy(alpha = 0.12f)
                )
            )
        }
    }
}

// ── تسميات محلية للـenums ──
@Composable
private fun periodLabel(period: LimitPeriod): String = when (period) {
    LimitPeriod.DAILY -> stringResource(R.string.dash_period_daily)
    LimitPeriod.WEEKLY -> stringResource(R.string.dash_period_weekly)
    LimitPeriod.MONTHLY -> stringResource(R.string.dash_period_monthly)
}

@Composable
private fun blockModeLabel(mode: BlockMode): String = when (mode) {
    BlockMode.TOP_3 -> stringResource(R.string.dash_block_top3)
    BlockMode.VIDEO_ONLY -> stringResource(R.string.dash_block_video)
    BlockMode.ALL_LIMITED -> stringResource(R.string.dash_block_all)
}
