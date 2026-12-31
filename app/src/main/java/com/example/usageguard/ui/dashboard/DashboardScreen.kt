package com.example.usageguard.ui.dashboard

import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.usageguard.ui.components.UsageGuardBanner
import com.example.usageguard.ui.design.UgAlertRow
import com.example.usageguard.ui.design.UgActionRow
import com.example.usageguard.ui.design.UgBar
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgChip
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgDot
import com.example.usageguard.ui.design.UgGap
import com.example.usageguard.ui.design.UgInnerCard
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgRing
import com.example.usageguard.ui.design.UgSectionTitle
import com.example.usageguard.ui.design.UgSoftChip
import com.example.usageguard.ui.design.UgSpace
import com.example.usageguard.ui.design.UgType
import androidx.compose.ui.geometry.Rect
import com.example.usageguard.ui.devices.DevicesScreen
import com.example.usageguard.ui.devices.DevicesViewModel
import com.example.usageguard.ui.settings.SettingsScreen
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.utils.DataSizeFormatter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.style.TextOverflow
import com.example.usageguard.ui.design.UgLoadingCentered
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.graphics.graphicsLayer

/**
 * ═══════════════════════════════════════════════
 *  الداشبورد: ليّاوت التصميم C + كلام التحليل بتاع B
 *  كل رقم هنا حقيقي ومحسوب من الاستخدام، مفيش داتا وهمية.
 * ═══════════════════════════════════════════════
 */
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
    val blockMessage by viewModel.blockMessage.collectAsState()

    var selectedNavItem by remember(initialNavIndex) { mutableIntStateOf(initialNavIndex) }

    // تاب الأجهزة: الـViewModel بيتعمل مرة واحدة ويفضل عايش مع الشاشة
    val devicesViewModel: DevicesViewModel = viewModel()

    // استهلاك النهاردة لكل تطبيق — بيتحدث مع كل فتح للشاشة
    val todayUsageViewModel: TodayUsageViewModel = viewModel()
    val todaySummary by todayUsageViewModel.summary.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDashboard()
                todayUsageViewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showInsights by remember { mutableStateOf(false) }
    var showAchievements by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onVpnPermissionGranted()
        } else {
            viewModel.onVpnPermissionDenied()
        }
    }

    LaunchedEffect(vpnNeedsPermission) {
        if (vpnNeedsPermission) {
            val vpnIntent = VpnService.prepare(context)
            if (vpnIntent != null) vpnPermissionLauncher.launch(vpnIntent)
            else viewModel.onVpnPermissionGranted()
        }
    }

    LaunchedEffect(blockMessage) {
        blockMessage?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.consumeBlockMessage()
        }
    }

    LaunchedEffect(isOnMobileData) {
        if (isOnMobileData) {
            delay(2000)
            viewModel.sendMobileDataWarning()
        }
    }

    Scaffold(
        containerColor = UgColors.Bg,
        bottomBar = {
            // الشريط عائم فوق المحتوى: مفيش خلفية مصمتة وراه، ومرفوع فوق شريط الإيماءات
            Column(modifier = Modifier.navigationBarsPadding()) {
                UsageGuardBanner()
                UgFloatingNavBar(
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
                // الكيبورد يزق المحتوى بدل ما يغطيه
                .imePadding()
                .background(UgColors.Bg)
        ) {
            when {
                showInsights -> {
                    com.example.usageguard.ui.insights.InsightsScreen(
                        onBack = { showInsights = false },
                        onActionClick = { insight ->
                            when (val action = InsightAction.fromRoute(insight.actionRoute)) {
                                InsightAction.ActivateShield, InsightAction.BlockAll -> {
                                    if (!state.isVpnEnabled) viewModel.toggleVpn()
                                    showInsights = false
                                }
                                InsightAction.ViewStatistics -> {
                                    selectedNavItem = 1
                                    showInsights = false
                                }
                                InsightAction.SetAppLimits, InsightAction.EnableSmartMode -> {
                                    selectedNavItem = 2
                                    showInsights = false
                                }
                                InsightAction.AddNightSchedule -> {
                                    selectedNavItem = 4
                                    showInsights = false
                                }
                                is InsightAction.BlockApp -> {
                                    viewModel.blockSpecificApp(action.packageName)
                                    selectedNavItem = 2
                                    showInsights = false
                                }
                                is InsightAction.ReviewApp -> {
                                    selectedNavItem = 2
                                    showInsights = false
                                }
                                is InsightAction.SetWifiOnly -> {
                                    viewModel.setAppWifiOnly(action.packageName)
                                    selectedNavItem = 2
                                    showInsights = false
                                }
                                InsightAction.Unknown -> Unit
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
                        0 -> DashboardHome(
                            state = state,
                            todaySummary = todaySummary,
                            hasPermission = hasPermission,
                            isOnMobileData = isOnMobileData,
                            onVpnToggle = { viewModel.toggleVpn() },
                            onBlockTopApp = { viewModel.blockTopAppNow() },
                            onRequestPermission = {
                                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            },
                            onRefresh = { viewModel.refreshDashboard() },
                            onOpenInsights = { showInsights = true },
                            onOpenAchievements = { showAchievements = true },
                            onOpenApps = { selectedNavItem = 2 }
                        )

                        1 -> {
                            val statsViewModel: StatisticsViewModel = viewModel()
                            StatisticsScreen(
                                viewModel = statsViewModel,
                                onBack = { selectedNavItem = 0 }
                            )
                        }

                        2 -> AppsScreen()
                        3 -> DevicesScreen(
                            viewModel = devicesViewModel,
                            onOpenUsageAccess = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                        )
                        4 -> SettingsScreen()
                    }
                }
            }

            if (isLoading) UgLoadingOverlay()
        }
    }
}

// ═══════════════════════════════════════════════
// الصفحة الرئيسية
// ═══════════════════════════════════════════════
@Composable
internal fun DashboardHome(
    state: DashboardState,
    todaySummary: com.example.usageguard.data.model.DeviceSummary? = null,
    initialNetworkTab: Int = 0,
    hasPermission: Boolean,
    isOnMobileData: Boolean,
    onVpnToggle: () -> Unit,
    onBlockTopApp: () -> Unit,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenApps: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = UgSpace.screen)
    ) {
        Spacer(Modifier.height(10.dp))

        UgHomeHeader(state = state, onRefresh = onRefresh)

        if (!hasPermission) {
            UgGap()
            PermissionCard(onRequestPermission = onRequestPermission)
        }

        UgGap()

        // ⭐ ١) الاستهلاك الكلي: أول حاجة في الشاشة وأكبر رقم فيها
        ConsumptionCard(state = state, initialNetworkTab = initialNetworkTab)

        UgGap()

        // ⭐ ٢) استهلاك النهاردة: كل تطبيق واخد قد إيه، على طول من غير دوس
        TodayUsageCard(summary = todaySummary)

        UgGap()

        // ⭐ ٣) اختصارات سريعة، وبعدها باقي التفاصيل
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickChip(
                icon = Icons.Default.Insights,
                label = stringResource(R.string.dash_smart_insights),
                onClick = onOpenInsights
            )
            QuickChip(
                icon = Icons.Default.EmojiEvents,
                label = stringResource(R.string.dash_achievements),
                onClick = onOpenAchievements
            )
        }

        if (isOnMobileData) {
            UgGap()
            MobileDataCard(
                percent = state.usagePercentage(),
                usedText = formatBytes(state.totalUsedGB * GB),
                limitText = formatBytes(state.limitGB * GB)
            )
        }

        UgGap()

        // ⭐ ارتفاع موحّد: الكارتين بيقروا نفس الارتفاع مهما اختلف محتواهم
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NetworkSplitCard(
                mobileGB = state.mobileUseGB,
                wifiGB = state.wifiUseGB,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            WeekChartCard(
                daily = state.dailyBytes,
                avgBytes = state.avgDailyBytes,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        UgGap()

        TopAppsCard(
            apps = state.topApps,
            onClick = onOpenApps,
        )

        UgGap()

        ReasonsCard(state = state)

        UgGap()

        LimitsCard(rows = state.limitRows, onOpenApps = onOpenApps)

        UgGap()

        UgActionRow(
            primaryLabel = stringResource(R.string.dash_block_top),
            onPrimary = onBlockTopApp,
            secondaryLabel = stringResource(
                if (state.isVpnEnabled) R.string.dash_disable_shield else R.string.dash_enable_shield
            ),
            onSecondary = onVpnToggle
        )

        // مساحة تحت عشان آخر كارت مايتقطعش ورا الشريط العائم
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun UgHomeHeader(state: DashboardState, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.dash_guard_title), style = UgType.title)
            Spacer(Modifier.height(3.dp))
            Text(cycleRangeText(state), style = UgType.label)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.isVpnEnabled) {
                UgSoftChip(text = stringResource(R.string.dash_live), color = UgColors.Gold)
                Spacer(Modifier.width(4.dp))
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = UgColors.TextDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(UgColors.Track.copy(alpha = 0.6f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = UgColors.Gold, modifier = Modifier.size(13.dp))
        Text(label, style = UgType.label.copy(color = UgColors.Text))
    }
}

// ── كارت النسبة (قلب التصميم C) ──
@Composable
private fun ConsumptionCard(state: DashboardState, initialNetworkTab: Int = 0) {
    // التبديل بين داتا وواي فاي جوه نفس الكارت
    var network by rememberSaveable { mutableStateOf(initialNetworkTab) } // 0 = داتا، 1 = واي فاي
    val isMobile = network == 0

    val usedGb = if (isMobile) state.mobileUseGB else state.wifiUseGB
    val limitGb = state.limitGB
    // مفيش سقف = مفيش نسبة خالص (الواي فاي، أو حد الباقة صفر)
    val hasCap = isMobile && limitGb > 0.0
    val percent = if (hasCap) ((usedGb / limitGb) * 100).toInt().coerceIn(0, 100) else 0
    val statusText = when {
        !hasCap -> if (isMobile) stringResource(R.string.dash_mobile_no_cap) else stringResource(R.string.dash_wifi_cycle)
        percent >= 100 -> stringResource(R.string.dash_over_limit)
        percent >= (state.alertThreshold * 100).toInt() -> stringResource(R.string.dash_near_limit)
        else -> stringResource(R.string.dash_safe)
    }
    val statusColor = when {
        !hasCap -> UgColors.TextDim
        percent >= 100 -> UgColors.Red
        percent >= (state.alertThreshold * 100).toInt() -> UgColors.Gold
        else -> UgColors.Green
    }

    val belowOneGb = usedGb < 1.0
    val usedValue = if (belowOneGb) {
        String.format(Locale.US, if (usedGb * 1024 < 10) "%.1f" else "%.0f", usedGb * 1024)
    } else {
        formatGB(usedGb)
    }
    val unitText = if (belowOneGb) "MB" else "GB"
    val limitText = "${formatGB(limitGb)} GB"
    val noUsage = usedGb <= 0.0

    UgCard(padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        // ── المبدّل: واي فاي / داتا ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(UgRadius.pill))
                    .background(UgColors.Track.copy(alpha = 0.55f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                NetworkTab(
                    text = stringResource(R.string.dash_net_mobile),
                    selected = isMobile,
                    onClick = { network = 0 }
                )
                NetworkTab(
                    text = stringResource(R.string.dash_net_wifi),
                    selected = !isMobile,
                    onClick = { network = 1 }
                )
            }
            if (isMobile && state.daysRemaining > 0) {
                Text(
                    pluralStringResource(R.plurals.dash_days_ends, state.daysRemaining, state.daysRemaining),
                    style = UgType.caption
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (hasCap) {
            // داتا بسقف: الرقم يمين والدايرة شمال — الكارت مليان
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    if (noUsage) {
                        Text(
                            text = stringResource(R.string.dash_no_mobile_usage),
                            style = UgType.bodyStrong.copy(color = UgColors.TextDim)
                        )
                    } else {
                        Text(
                            text = ltr(usedValue),
                            style = UgType.display.copy(fontSize = 42.sp, lineHeight = 46.sp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = unitText,
                            style = UgType.label.copy(
                                color = UgColors.GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = ltr("/ $limitText"),
                            style = UgType.label.copy(fontSize = 13.sp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                if (!noUsage) {
                    UgRing(
                        progress = percent / 100f,
                        size = 74.dp,
                        stroke = 8.dp,
                        label = if (percent < 1) {
                            String.format(Locale.US, "%.2f%%", state.usagePercentageExact())
                        } else "$percent%"
                    )
                }
            }
        } else {
            // من غير سقف (واي فاي): الرقم في نص الكارت، وتحته إجمالي الشبكتين —
            // عشان الحالة دي تبان نفس وزن حالة الداتا مش نص كارت فاضي
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (noUsage) {
                    Text(
                        text = stringResource(R.string.dash_no_wifi_usage),
                        style = UgType.bodyStrong.copy(color = UgColors.TextDim)
                    )
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = ltr(usedValue),
                            style = UgType.display.copy(fontSize = 42.sp, lineHeight = 46.sp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = unitText,
                            style = UgType.label.copy(
                                color = UgColors.GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                // الرقم في Text لوحده: لو دخل جوه جملة عربية بيتقلب ترتيبه
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.dash_both_networks), style = UgType.caption)
                    Spacer(Modifier.width(4.dp))
                    // الرقم والوحدة في Textين منفصلين: النص الواحد بيتقلب في السياق العربي
                    val (value, unit) = splitBytes((state.mobileUseGB + state.wifiUseGB) * GB)
                    Text(value, style = UgType.caption.copy(color = UgColors.Text))
                    Spacer(Modifier.width(2.dp))
                    Text(unit, style = UgType.caption.copy(color = UgColors.Text))
                }
            }
        }

        if (!noUsage) {
            Spacer(Modifier.height(12.dp))
            if (hasCap) {
                UgBar(progress = percent / 100f, height = 7.dp)
            } else {
                // الواي فاي مالوش باقة: البار بيوضح نسبته من إجمالي الشبكتين
                val total = (state.mobileUseGB + state.wifiUseGB).coerceAtLeast(0.0001)
                UgBar(
                    progress = (state.wifiUseGB / total).toFloat().coerceIn(0f, 1f),
                    height = 7.dp,
                    color = UgColors.TextMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UgDot(statusColor, size = 6.dp)
            Text(statusText, style = UgType.label.copy(color = statusColor, fontWeight = FontWeight.Bold))
            Spacer(Modifier.weight(1f))
            if (hasCap) {
                UgSoftChip(
                    text = stringResource(R.string.dash_remaining_amount, formatBytes(state.remainingGB * GB)),
                    color = statusColor
                )
            } else {
                Text(stringResource(R.string.dash_wifi_no_limit), style = UgType.caption)
            }
        }
    }
}

/** يفصل الرقم عن الوحدة عشان يترتبوا صح في سياق عربي */
private fun splitBytes(bytes: Double): Pair<String, String> {
    val gb = bytes / GB
    return when {
        gb >= 10.0 -> String.format(Locale.US, "%.1f", gb) to "GB"
        gb >= 1.0 -> String.format(Locale.US, "%.2f", gb) to "GB"
        gb * 1024 >= 1.0 -> (gb * 1024).toInt().toString() to "MB"
        else -> (gb * 1024 * 1024).toInt().toString() to "KB"
    }
}

/** تاب صغير جوه الكارت: داتا / واي فاي */
@Composable
private fun NetworkTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(if (selected) UgColors.Gold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = UgType.label.copy(
                color = if (selected) UgColors.OnStatus else UgColors.TextDim,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

// ── توزيع الشبكة ──
@Composable
private fun NetworkSplitCard(mobileGB: Double, wifiGB: Double, modifier: Modifier = Modifier) {
    val total = (mobileGB + wifiGB).coerceAtLeast(0.0001)
    UgCard(modifier = modifier) {
        UgSectionTitle(stringResource(R.string.dash_network_split))
        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.dash_net_split_period), style = UgType.caption)
        Spacer(Modifier.height(10.dp))
        // الصفوف بتتباعد بالتساوي في المساحة المتاحة
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            NetRow(
                label = stringResource(R.string.dash_mobile_data),
                value = formatBytes(mobileGB * GB),
                fraction = (mobileGB / total).toFloat(),
                color = UgColors.Gold
            )
            NetRow(
                label = stringResource(R.string.dash_wifi),
                value = formatBytes(wifiGB * GB),
                fraction = (wifiGB / total).toFloat(),
                color = UgColors.TextMuted
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.dash_split_total, ltr(formatBytes((mobileGB + wifiGB) * GB))),
            style = UgType.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetRow(label: String, value: String, fraction: Float, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            UgDot(color, size = 6.dp)
            Text(label, style = UgType.label.copy(color = UgColors.Text), modifier = Modifier.weight(1f))
            Text(
                ltr(value),
                style = UgType.label.copy(color = UgColors.Text),
                            )
        }
        Spacer(Modifier.height(5.dp))
        UgBar(fraction, color = color, height = 5.dp, glow = color != UgColors.TextMuted)
    }
}

// ── رسم بياني 7 أيام ──
@Composable
private fun WeekChartCard(daily: List<Long>, avgBytes: Long, modifier: Modifier = Modifier) {
    val max = (daily.maxOrNull() ?: 0L).coerceAtLeast(1L)
    UgCard(modifier = modifier) {
        UgSectionTitle(stringResource(R.string.dash_last7))
        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.dash_mobile_only), style = UgType.caption)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 62.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            daily.forEachIndexed { index, bytes ->
                val h = (bytes.toFloat() / max * 100f).coerceAtLeast(6f)
                val isToday = index == daily.lastIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(h / 100f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isToday) Brush.verticalGradient(listOf(UgColors.GoldLight, UgColors.Gold))
                            else Brush.verticalGradient(
                                listOf(UgColors.Gold.copy(alpha = 0.55f), UgColors.Gold.copy(alpha = 0.28f))
                            )
                        )
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (avgBytes > 0) stringResource(R.string.dash_avg_daily, ltr(formatBytes(avgBytes.toDouble())))
            else stringResource(R.string.dash_no_data_yet),
            style = UgType.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ── مين بياكل الباقة ──
@Composable
private fun TopAppsCard(apps: List<TopAppUsage>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val max = (apps.maxOfOrNull { it.bytes } ?: 0L).coerceAtLeast(1L)
    UgCard(modifier = modifier.clickable(onClick = onClick)) {
        UgSectionTitle(
            text = stringResource(R.string.dash_who_eats),
            trailing = stringResource(R.string.dash_last7)
        )
        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.dash_mobile_only), style = UgType.caption)
        Spacer(Modifier.height(10.dp))
        if (apps.isEmpty()) {
            Text(stringResource(R.string.dash_no_data_yet), style = UgType.caption)
        } else {
            apps.forEachIndexed { index, app ->
                if (index > 0) Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        app.name,
                        style = UgType.label.copy(
                            color = UgColors.Text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.width(104.dp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    UgBar(
                        progress = app.bytes.toFloat() / max,
                        modifier = Modifier.weight(1f),
                        height = 5.dp
                    )
                    Text(
                        ltr(formatBytes(app.bytes.toDouble())),
                        style = UgType.label.copy(color = UgColors.TextDim),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.width(62.dp)
                    )
                }
            }
        }
    }
}

// ── الأسباب: نفس كلام التصميم B بس بأرقام حقيقية ──
@Composable
private fun ReasonsCard(state: DashboardState) {
    val top = state.topApps.firstOrNull()
    val reasons = mutableListOf<Pair<Int, String>>()

    if (top != null) {
        val amount = formatBytes(top.bytes.toDouble())
        reasons += if (top.mobileBytes > 0 && top.mobileBytes == top.bytes) {
            R.string.dash_reason_app_mobile to
                stringResource(R.string.dash_reason_app_mobile, top.name, amount)
        } else if (top.mobileBytes > 0) {
            R.string.dash_reason_app_mobile to
                stringResource(R.string.dash_reason_app_mobile, top.name, formatBytes(top.mobileBytes.toDouble()))
        } else {
            R.string.dash_reason_app_all to
                stringResource(R.string.dash_reason_app_all, top.name, amount)
        }
    }

    val early = state.daysEarly
    val toEmpty = state.daysToEmpty
    when {
        early != null && early > 0 -> reasons += R.string.dash_reason_will_empty_early to
            pluralStringResource(R.plurals.dash_days_early, early, early)
        toEmpty != null && early != null && early <= 0 -> reasons += R.string.dash_reason_will_empty to
            pluralStringResource(R.plurals.dash_days_after, toEmpty, toEmpty)
    }

    val delta = state.deltaPercent
    if (delta != null && delta != 0) {
        reasons += if (delta > 0) {
            R.string.dash_reason_delta_high to stringResource(R.string.dash_reason_delta_high, delta)
        } else {
            R.string.dash_reason_delta_low to stringResource(R.string.dash_reason_delta_low, -delta)
        }
    }

    if (reasons.isEmpty()) return

    UgCard {
        UgAlertRow(tag = stringResource(R.string.dash_reason_tag)) {
            Text(reasons.first().second, style = UgType.body, modifier = Modifier.weight(1f))
        }
        reasons.drop(1).forEach { (_, text) ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                UgDot(UgColors.Gold, size = 5.dp)
                Text(text, style = UgType.body, modifier = Modifier.weight(1f))
            }
        }
    }
}

// ── حدود التطبيقات ──
@Composable
private fun LimitsCard(rows: List<AppLimitRow>, onOpenApps: () -> Unit) {
    UgCard {
        UgSectionTitle(
            text = stringResource(R.string.dash_limits_title),
            trailing = stringResource(R.string.nav_apps)
        )
        Spacer(Modifier.height(10.dp))
        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.dash_no_limits),
                style = UgType.caption,
                modifier = Modifier.clickable(onClick = onOpenApps)
            )
        } else {
            rows.forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        row.name,
                        style = UgType.body.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        ltr(stringResource(R.string.dash_per_day, formatBytes(row.limitGB * GB))),
                        style = UgType.label.copy(color = UgColors.TextDim),
                                            )
                    UgChip(
                        text = stringResource(
                            if (row.overLimit) R.string.dash_status_over else R.string.dash_status_ok
                        ),
                        color = if (row.overLimit) UgColors.Gold else UgColors.Green
                    )
                }
            }
        }
    }
}

// ── كروت مساعدة ──
@Composable
private fun PermissionCard(onRequestPermission: () -> Unit) {
    UgCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = UgColors.Gold, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.permission_required_title), style = UgType.bodyStrong)
                Text(stringResource(R.string.permission_required_desc), style = UgType.caption)
            }
        }
        Spacer(Modifier.height(10.dp))
        UgActionRow(
            primaryLabel = stringResource(R.string.btn_open_settings),
            onPrimary = onRequestPermission,
            secondaryLabel = stringResource(R.string.btn_edit_limit),
            onSecondary = onRequestPermission
        )
    }
}

@Composable
private fun MobileDataCard(percent: Int, usedText: String, limitText: String) {
    UgCard {
        UgAlertRow(tag = stringResource(R.string.dash_reason_tag)) {
            Text(
                text = stringResource(R.string.dash_mobile_data) + " · $usedText / $limitText",
                style = UgType.body,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        UgBar(percent / 100f)
    }
}

@Composable
private fun UgLoadingOverlay() {
    // من غير بوكس ولا سكريم: الأنيميشن والنص على خلفية الشاشة على طول
    UgLoadingCentered(stringResource(R.string.loading_data))
}

// ── البار السفلي: نفس لغة التصميم ──
private enum class NavItem(val icon: ImageVector, val labelRes: Int) {
    Home(Icons.Default.Home, R.string.nav_home),
    Statistics(Icons.Default.BarChart, R.string.nav_statistics),
    Apps(Icons.AutoMirrored.Filled.List, R.string.nav_apps),
    Devices(Icons.Default.Devices, R.string.nav_devices),
    Settings(Icons.Default.Settings, R.string.nav_settings)
}

@Composable
fun UgFloatingNavBar(
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = NavItem.entries
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .shadow(8.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(UgColors.Surface.copy(alpha = 0.97f))
            .border(0.6.dp, UgColors.Line.copy(alpha = 0.7f), RoundedCornerShape(30.dp))
            .height(62.dp)
    ) {
        val itemWidth = maxWidth / items.size
        val targetX = itemWidth * selectedIndex
        val capsuleX = remember { Animatable(targetX.value) }
        LaunchedEffect(targetX) {
            capsuleX.animateTo(targetX.value, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }

        // ── الهالة الذهبية الخفيفة تحت التاب النشط (الاختيار النهائي) ──
        Box(
            modifier = Modifier
                .offset(x = capsuleX.value.dp)
                .width(itemWidth)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, UgColors.Gold.copy(alpha = 0.16f))
                        ),
                        RoundedCornerShape(24.dp)
                    )
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val iconTint = if (active) UgColors.Gold else UgColors.TextDim
                val labelColor = if (active) UgColors.Gold else UgColors.TextDim
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onItemClick(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.labelRes),
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(item.labelRes),
                        color = labelColor,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ── مساعدات ──
private const val GB = 1024.0 * 1024.0 * 1024.0

/** أرقام لاتينية من غير ما اتجاه النص العربي يقلبها */
private fun ltr(value: String): String = "\u202A$value\u202C"

private fun formatGB(value: Double): String = String.format(Locale.US, "%.2f", value)

/** تحت ١ جيجا نعرض بالميجا، وفوق كده بالجيجا — عشان «5 ميجا» ماتبانش 0.00 */
private fun usedVsLimit(usedGB: Double, limitGB: Double): String =
    if (usedGB < 1.0) {
        val mb = (usedGB * 1024).let { if (it < 10) String.format(Locale.US, "%.1f", it) else String.format(Locale.US, "%.0f", it) }
        "$mb MB / ${formatGB(limitGB)} GB"
    } else {
        "${formatGB(usedGB)} / ${formatGB(limitGB)} GB"
    }

/** النسبة بدقة عشرية واحدة تحت ١٪ عشان ماتطلعش 0% */
private fun percentLabel(percent: Int): String = "$percent%"

private fun formatBytes(bytes: Double): String = DataSizeFormatter.format(bytes / GB)

@Composable
private fun cycleRangeText(state: DashboardState): String {
    if (state.currentCycleStart <= 0L) return ""
    val fmt = SimpleDateFormat("d/M", Locale.forLanguageTag("ar-EG-u-nu-latn"))
    val start = Date(state.currentCycleStart)
    val endCal = Calendar.getInstance().apply { timeInMillis = state.currentCycleStart }
    val cycleDays = (state.elapsedDays + state.daysRemaining).coerceAtLeast(1)
    endCal.add(Calendar.DAY_OF_YEAR, cycleDays - 1)
    // المدى كله في مقطع LTR واحد عشان التواريخ ماتتقلبش في السياق العربي
    return stringResource(
        R.string.dash_cycle_range,
        "\u2066" + fmt.format(start) + " — " + fmt.format(endCal.time) + "\u2069"
    )
}
