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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.usageguard.R
import com.example.usageguard.ui.apps.AppsScreen
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.settings.BlockMode
import com.example.usageguard.ui.settings.LimitPeriod
import com.example.usageguard.ui.settings.SettingsScreen
import com.example.usageguard.ui.theme.AppColors
import kotlinx.coroutines.delay

sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val labelRes: Int
) {
    data object Home : BottomNavItem("home", Icons.Default.Home, R.string.nav_home)
    data object Apps : BottomNavItem("apps", Icons.AutoMirrored.Filled.List, R.string.nav_apps)
    data object Settings : BottomNavItem("settings", Icons.Default.Settings, R.string.nav_settings)
}

@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {

    val state by viewModel.state.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val vpnNeedsPermission by viewModel.vpnNeedsPermission.collectAsState()
    val isOnMobileData by viewModel.isOnMobileData.collectAsState()

    var selectedNavItem by remember { mutableIntStateOf(0) }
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
            DashboardBottomNavBar(
                selectedIndex = selectedNavItem,
                onItemClick = { selectedNavItem = it }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppColors.Background)
        ) {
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
                        onRefresh = { viewModel.refreshDashboard() }
                    )
                }
                1 -> AppsScreen()
                2 -> SettingsScreen()
            }

            if (isLoading) {
                LoadingOverlay()
            }
        }
    }
}

@Composable
private fun DashboardHomeContent(
    state: DashboardState,
    hasPermission: Boolean,
    isOnMobileData: Boolean,
    onVpnToggle: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onRefresh: () -> Unit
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

        UsageSummaryCard(
            usedGB = state.totalUsedGB,
            limitGB = state.limitGB
        )

        Spacer(modifier = Modifier.height(18.dp))

        CircularUsageGauge(
            usedGB = state.totalUsedGB,
            limitGB = state.limitGB
        )

        Spacer(modifier = Modifier.height(26.dp))

        DataShieldCard(
            isEnabled = state.isVpnEnabled,
            onToggle = onVpnToggle
        )

        Spacer(modifier = Modifier.height(18.dp))

        RecentAlertsCard(alerts = state.recentAlerts)

        Spacer(modifier = Modifier.height(18.dp))

        NetworkUsageSplitCard(
            mobileUsed = state.todayUseGB * 0.4,
            wifiUsed = state.todayUseGB * 0.6
        )

        Spacer(modifier = Modifier.height(18.dp))

        QuickStatsRow(
            todayUse = state.todayUseGB,
            videoUse = state.videoUseGB,
            otherUse = state.otherUseGB
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ─────────────────────────────────────────────
// BillingCycleInfoCard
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
                        tint = AppColors.AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${limitPeriod.displayName} Cycle",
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
                                AppColors.AccentBlue.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "$daysRemaining days left",
                        color = if (daysRemaining <= 3) AppColors.Red else AppColors.AccentBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = AppColors.Background, shape = RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // SVG-style block icon using Canvas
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
                    text = "Auto Block: ${blockMode.displayName}",
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// NetworkUsageSplitCard
// ─────────────────────────────────────────────
@Composable
private fun NetworkUsageSplitCard(
    mobileUsed: Double,
    wifiUsed: Double
) {
    val total = mobileUsed + wifiUsed
    val mobileProgress = if (total > 0) (mobileUsed / total).toFloat() else 0f
    val wifiProgress   = if (total > 0) (wifiUsed   / total).toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {

            Text(
                text = "Network Usage Split",
                color = AppColors.TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Mobile row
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
                // Mobile icon (SVG path via Canvas)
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
                        painter = painterResource(id = R.drawable.ic_mobile_data),
                        contentDescription = null,
                        tint = AppColors.Orange,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mobile Data",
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
                    text = "${"%.1f".format(mobileUsed)} GB",
                    color = AppColors.Orange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // WiFi row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = AppColors.AccentBlue.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = AppColors.AccentBlue.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_wifi),
                        contentDescription = null,
                        tint = AppColors.AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WiFi",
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
                        color = AppColors.AccentBlue,
                        trackColor = AppColors.TrackGray
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${"%.1f".format(wifiUsed)} GB",
                    color = AppColors.AccentBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// DashboardHeader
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
                    tint = AppColors.AccentBlue,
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
    val bgColor   = if (isVpnEnabled) AppColors.Green.copy(alpha = 0.13f) else AppColors.TrackGray
    val textColor = if (isVpnEnabled) AppColors.Green else AppColors.TextGray

    Row(
        modifier = Modifier
            .background(color = bgColor, shape = RoundedCornerShape(50.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Dot indicator
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(
                    color = if (isVpnEnabled) AppColors.Green else AppColors.TextGray,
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
// MobileDataWarningBanner
// ─────────────────────────────────────────────
@Composable
private fun MobileDataWarningBanner(
    usagePercent: Double,
    usedGB: Double,
    limitGB: Double
) {
    val safeUsagePercent = if (usagePercent.isNaN() || usagePercent.isInfinite()) 0.0 else usagePercent
    val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)
    val percentInt  = (safeUsagePercent * 100).toInt().coerceIn(0, 100)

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
                    text = stringResource(R.string.mobile_data_warning_desc, percentInt, remainingGB),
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
                    drawPath(path, color = Color(0xFFF97316), style = Stroke(width = stroke, cap = StrokeCap.Round))
                    drawLine(
                        color = Color(0xFFF97316),
                        start = Offset(size.width / 2f, size.height * 0.35f),
                        end   = Offset(size.width / 2f, size.height * 0.65f),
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
                imageVector = Icons.AutoMirrored.Filled.List,   // placeholder — replace with your arrow icon
                contentDescription = null,
                tint = AppColors.Orange,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────
// UsageSummaryCard
// ─────────────────────────────────────────────
@Composable
private fun UsageSummaryCard(usedGB: Double, limitGB: Double) {
    val percent     = if (limitGB > 0.0) ((usedGB / limitGB) * 100).coerceIn(0.0, 100.0) else 0.0
    val safePercent = if (percent.isNaN()) 0.0 else percent

    Card(
        modifier = Modifier.fillMaxWidth(),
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
            Column {
                Text(
                    text = stringResource(R.string.today_consumption),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "%.1f GB".format(usedGB),
                    color = AppColors.TextWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${safePercent.toInt()}%",
                    color = when {
                        safePercent >= 80 -> AppColors.Red
                        safePercent >= 60 -> AppColors.Orange
                        else              -> AppColors.AccentBlue
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.of_limit, limitGB),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// CircularUsageGauge
// ─────────────────────────────────────────────
@Composable
private fun CircularUsageGauge(usedGB: Double, limitGB: Double) {
    val percentage     = if (limitGB > 0) (usedGB / limitGB).toFloat().coerceIn(0f, 1f) else 0f
    val safePercentage = if (percentage.isNaN()) 0f else percentage

    val animatedPercentage by animateFloatAsState(
        targetValue    = safePercentage,
        animationSpec  = tween(durationMillis = 1400),
        label          = "gauge_animation"
    )
    val gaugeColor by animateColorAsState(
        targetValue   = when {
            safePercentage > 0.8f -> AppColors.Red
            safePercentage > 0.6f -> AppColors.Orange
            else                  -> AppColors.AccentBlue
        },
        animationSpec = tween(500),
        label         = "gauge_color"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {

        // Outer glow layer (kept subtle — no blur import needed here)
        Canvas(modifier = Modifier.size(260.dp)) {
            val strokeWidth = 22.dp.toPx()
            val radius      = (size.minDimension - strokeWidth) / 2
            drawArc(
                color      = gaugeColor.copy(alpha = 0.12f),
                startAngle = 135f,
                sweepAngle = 270f * animatedPercentage,
                useCenter  = false,
                style      = Stroke(width = strokeWidth + 10.dp.toPx(), cap = StrokeCap.Round),
                topLeft    = Offset(strokeWidth / 2, strokeWidth / 2),
                size       = Size(radius * 2, radius * 2)
            )
        }

        // Main arc
        Canvas(modifier = Modifier.size(260.dp)) {
            val strokeWidth = 18.dp.toPx()
            val radius      = (size.minDimension - strokeWidth) / 2
            val topLeft     = Offset(strokeWidth / 2, strokeWidth / 2)
            val arcSize     = Size(radius * 2, radius * 2)

            // Track
            drawArc(
                color      = AppColors.TrackGray,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter  = false,
                style      = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft    = topLeft,
                size       = arcSize
            )

            // Fill
            drawArc(
                brush      = Brush.sweepGradient(
                    colors = listOf(AppColors.AccentBlue, Color(0xFF00E5FF), gaugeColor)
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedPercentage,
                useCenter  = false,
                style      = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft    = topLeft,
                size       = arcSize
            )

            // Dashed inner ring
            val innerRadius = radius - strokeWidth * 0.9f
            val dashCount   = 48
            val dashAngle   = 360f / dashCount
            for (i in 0 until dashCount) {
                val angle = Math.toRadians((135f + i * dashAngle).toDouble())
                val cx    = center.x + innerRadius * kotlin.math.cos(angle).toFloat()
                val cy    = center.y + innerRadius * kotlin.math.sin(angle).toFloat()
                drawCircle(
                    color  = AppColors.TrackGray.copy(alpha = 0.4f),
                    radius = 1.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        // Center text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text       = "%.1f".format(usedGB),
                color      = AppColors.TextWhite,
                fontSize   = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp
            )
            Text(
                text  = "GB",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text     = stringResource(R.string.used_today),
                color    = AppColors.TextGray,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(
                        color = when {
                            safePercentage > 0.8f -> AppColors.Red.copy(alpha = 0.13f)
                            safePercentage > 0.6f -> AppColors.Orange.copy(alpha = 0.13f)
                            else                  -> AppColors.AccentBlue.copy(alpha = 0.13f)
                        },
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${(safePercentage * 100).toInt()}%",
                    color = when {
                        safePercentage > 0.8f -> AppColors.Red
                        safePercentage > 0.6f -> AppColors.Orange
                        else                  -> AppColors.AccentBlue
                    },
                    fontSize   = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text     = stringResource(R.string.of_limit_gauge, limitGB),
                color    = AppColors.TextGray,
                fontSize = 12.sp
            )
        }
    }
}

// ─────────────────────────────────────────────
// DataShieldCard
// ─────────────────────────────────────────────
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
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = if (isEnabled)
                                AppColors.AccentBlue.copy(alpha = 0.14f)
                            else
                                AppColors.TrackGray,
                            shape = RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.datashield1),
                        contentDescription = null,
                        tint = if (isEnabled) AppColors.AccentBlue else AppColors.TextGray,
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
                        Icon(
                            painter = painterResource(id = R.drawable.datashield1),
                            contentDescription = null,
                            tint = if (isEnabled) AppColors.AccentBlue else AppColors.TextGray,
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
                    checkedThumbColor   = Color.White,
                    checkedTrackColor   = AppColors.AccentBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TrackGray,
                    checkedBorderColor  = AppColors.AccentBlue,
                    uncheckedBorderColor = AppColors.TrackGray
                )
            )
        }
    }
}

// ─────────────────────────────────────────────
// RecentAlertsCard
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
                            color = AppColors.AccentBlue.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${alerts.size}",
                        color = AppColors.AccentBlue,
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
                        AlertSeverity.WARNING  -> AppColors.Orange.copy(alpha = 0.12f)
                        AlertSeverity.CRITICAL -> AppColors.Red.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                packageName = alert.packageName,
                modifier    = Modifier.fillMaxSize(),
                cornerRadius = 7
            )
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text       = alert.appName,
                color      = AppColors.TextWhite,
                fontSize   = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text     = "${alert.alertMessage} • ${alert.timeAgo}",
                color    = AppColors.TextGray,
                fontSize = 11.sp
            )
        }
        // Severity icon — SVG drawn via Canvas, no emoji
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
                    drawPath(path, color = Color(0xFFF59E0B), style = Stroke(width = stroke, cap = StrokeCap.Round))
                    drawLine(Color(0xFFF59E0B), Offset(size.width / 2f, size.height * 0.4f), Offset(size.width / 2f, size.height * 0.65f), stroke, cap = StrokeCap.Round)
                    drawCircle(Color(0xFFF59E0B), stroke * 0.7f, Offset(size.width / 2f, size.height * 0.78f))
                }
                AlertSeverity.CRITICAL -> {
                    val stroke = 1.5.dp.toPx()
                    drawCircle(color = Color(0xFFF87171), style = Stroke(width = stroke))
                    drawLine(Color(0xFFF87171), Offset(size.width * 0.3f, size.height * 0.3f), Offset(size.width * 0.7f, size.height * 0.7f), stroke, cap = StrokeCap.Round)
                    drawLine(Color(0xFFF87171), Offset(size.width * 0.7f, size.height * 0.3f), Offset(size.width * 0.3f, size.height * 0.7f), stroke, cap = StrokeCap.Round)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// QuickStatsRow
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
                value = "%.1f GB".format(todayUse),
                color = AppColors.AccentBlue
            )
            DividerVertical()
            StatItem(
                label = stringResource(R.string.stat_video),
                value = "%.1f GB".format(videoUse),
                color = AppColors.Orange
            )
            DividerVertical()
            StatItem(
                label = stringResource(R.string.stat_other),
                value = "%.1f GB".format(otherUse),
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
            text       = value,
            color      = color,
            fontSize   = 18.sp,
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
            shape  = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 34.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LottieAnimation(
                    composition = composition,
                    iterations  = LottieConstants.IterateForever,
                    modifier    = Modifier.size(120.dp)
                )
                Text(
                    text       = stringResource(R.string.loading_data),
                    color      = AppColors.TextWhite,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// DashboardBottomNavBar  ← زي ما هو بالظبط
// ─────────────────────────────────────────────
@Composable
private fun DashboardBottomNavBar(selectedIndex: Int, onItemClick: (Int) -> Unit) {
    val items = listOf(BottomNavItem.Home, BottomNavItem.Apps, BottomNavItem.Settings)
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
                    selectedIconColor   = AppColors.AccentBlue,
                    selectedTextColor   = AppColors.AccentBlue,
                    unselectedIconColor = AppColors.TextGray,
                    unselectedTextColor = AppColors.TextGray,
                    indicatorColor      = AppColors.AccentBlue.copy(alpha = 0.12f)
                )
            )
        }
    }
}