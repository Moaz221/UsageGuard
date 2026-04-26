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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.blur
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.usageguard.R
import com.example.usageguard.ui.apps.AppsScreen
import com.example.usageguard.ui.apps.AppsViewModel
import com.example.usageguard.ui.components.AppIcon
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
                        onRefresh = { viewModel.refreshDashboard() },
                        onRequestUsagePermission = {
                            context.startActivity(
                                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            )
                        },
                        onVpnToggle = { viewModel.toggleVpn() }
                    )
                }

                1 -> {
                    val appsViewModel: AppsViewModel = viewModel()
                    AppsScreen(viewModel = appsViewModel)
                }

                2 -> {
                    SettingsScreen()
                }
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
    onRefresh: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onVpnToggle: () -> Unit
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
            PermissionWarningCard(
                onClick = onRequestUsagePermission
            )

            Spacer(modifier = Modifier.height(18.dp))
        }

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

        QuickStatsRow(
            todayUse = state.todayUseGB,
            videoUse = state.videoUseGB,
            otherUse = state.otherUseGB
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun MobileDataWarningBanner(
    usagePercent: Double,
    usedGB: Double,
    limitGB: Double
) {
    val remainingGB = (limitGB - usedGB).coerceAtLeast(0.0)
    val percentInt = ((usagePercent) * 100).toInt().coerceIn(0, 100)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Orange.copy(alpha = 0.15f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = AppColors.Orange.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = AppColors.Orange,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mobile_data_warning_title),
                    color = AppColors.Orange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.mobile_data_warning_desc, percentInt, remainingGB),
                    color = AppColors.TextWhite,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.mobile_data_warning_tip),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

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
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.dashboard_subtitle),
                color = AppColors.TextGray,
                fontSize = 13.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(isVpnEnabled = isVpnEnabled)

            Spacer(modifier = Modifier.width(10.dp))

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = AppColors.CardBackground,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = AppColors.AccentBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(isVpnEnabled: Boolean) {
    val bgColor = if (isVpnEnabled) {
        AppColors.Green.copy(alpha = 0.16f)
    } else {
        AppColors.TrackGray
    }

    val textColor = if (isVpnEnabled) {
        AppColors.Green
    } else {
        AppColors.TextGray
    }

    Box(
        modifier = Modifier
            .background(
                color = bgColor,
                shape = RoundedCornerShape(50.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (isVpnEnabled) stringResource(R.string.status_active) else stringResource(R.string.status_off),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PermissionWarningCard(
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Orange.copy(alpha = 0.15f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚠️",
                fontSize = 26.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.permission_required_title),
                    color = AppColors.Orange,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = stringResource(R.string.permission_required_desc),
                    color = AppColors.TextWhite.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }

            Text(
                text = "→",
                color = AppColors.Orange,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun UsageSummaryCard(
    usedGB: Double,
    limitGB: Double
) {
    val percent = if (limitGB > 0.0) {
        ((usedGB / limitGB) * 100).coerceIn(0.0, 100.0)
    } else {
        0.0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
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
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "%.1f GB".format(usedGB),
                    color = AppColors.TextWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${percent.toInt()}%",
                    color = when {
                        percent >= 80 -> AppColors.Red
                        percent >= 60 -> AppColors.Orange
                        else -> AppColors.AccentBlue
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.of_limit, limitGB),
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CircularUsageGauge(
    usedGB: Double,
    limitGB: Double
) {
    val percentage = if (limitGB > 0) {
        (usedGB / limitGB).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedPercentage by animateFloatAsState(
        targetValue = percentage,
        animationSpec = tween(durationMillis = 1400),
        label = "gauge_animation"
    )

    val gaugeColor by animateColorAsState(
        targetValue = when {
            percentage > 0.8f -> AppColors.Red
            percentage > 0.6f -> AppColors.Orange
            else -> AppColors.AccentBlue
        },
        animationSpec = tween(500),
        label = "gauge_color"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(280.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(260.dp)
                .blur(18.dp)
        ) {
            val strokeWidth = 22.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2

            drawArc(
                color = gaugeColor.copy(alpha = 0.35f),
                startAngle = 135f,
                sweepAngle = 270f * animatedPercentage,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                size = Size(radius * 2, radius * 2)
            )
        }

        Canvas(modifier = Modifier.size(260.dp)) {
            val strokeWidth = 20.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2

            drawArc(
                color = AppColors.TrackGray,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                size = Size(radius * 2, radius * 2)
            )

            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        AppColors.AccentBlue,
                        Color(0xFF00E5FF),
                        gaugeColor
                    )
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedPercentage,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                size = Size(radius * 2, radius * 2)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "%.1f GB".format(usedGB),
                color = AppColors.TextWhite,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(R.string.used_today),
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.of_limit_gauge, limitGB),
                color = AppColors.TextGray,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun DataShieldCard(
    isEnabled: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) {
                AppColors.CardBackground.copy(alpha = 0.98f)
            } else {
                AppColors.CardBackground
            }
        ),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = if (isEnabled) {
                                AppColors.AccentBlue.copy(alpha = 0.18f)
                            } else {
                                AppColors.TrackGray
                            },
                            shape = RoundedCornerShape(15.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.datashield1),
                        contentDescription = null,
                        tint = if (isEnabled) AppColors.AccentBlue else AppColors.TextGray,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.data_shield),
                            color = AppColors.TextWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            painter = painterResource(id = R.drawable.datashield1),
                            contentDescription = null,
                            tint = if (isEnabled) AppColors.AccentBlue else AppColors.TextGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = if (isEnabled) {
                            stringResource(R.string.vpn_active_desc)
                        } else {
                            stringResource(R.string.vpn_off_desc)
                        },
                        color = if (isEnabled) AppColors.Green else AppColors.TextGray,
                        fontSize = 12.sp
                    )
                }
            }

            Switch(
                checked = isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AppColors.AccentBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TrackGray,
                    checkedBorderColor = AppColors.AccentBlue,
                    uncheckedBorderColor = AppColors.TrackGray
                )
            )
        }
    }
}

@Composable
private fun RecentAlertsCard(alerts: List<AppAlert>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.recent_alerts),
                    color = AppColors.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${alerts.size}",
                    color = AppColors.AccentBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (alerts.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_alerts_yet),
                    color = AppColors.TextGray,
                    fontSize = 14.sp
                )
            } else {
                alerts.forEachIndexed { index, alert ->
                    AlertItem(alert = alert)

                    if (index != alerts.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertItem(alert: AppAlert) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = AppColors.Background,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = when (alert.severity) {
                        AlertSeverity.WARNING -> AppColors.Orange.copy(alpha = 0.15f)
                        AlertSeverity.CRITICAL -> AppColors.Red.copy(alpha = 0.15f)
                    },
                    shape = RoundedCornerShape(13.dp)
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                packageName = alert.packageName,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 8
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = alert.appName,
                color = AppColors.TextWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "${alert.alertMessage} • ${alert.timeAgo}",
                color = AppColors.TextGray,
                fontSize = 12.sp
            )
        }

        Text(
            text = when (alert.severity) {
                AlertSeverity.WARNING -> "⚠️"
                AlertSeverity.CRITICAL -> "🔥"
            },
            fontSize = 17.sp
        )
    }
}

@Composable
private fun QuickStatsRow(
    todayUse: Double,
    videoUse: Double,
    otherUse: Double
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp)),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.CardBackground
        ),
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
            .height(42.dp)
            .background(AppColors.TrackGray)
    )
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            color = AppColors.TextGray,
            fontSize = 12.sp
        )
    }
}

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
            colors = CardDefaults.cardColors(
                containerColor = AppColors.CardBackground
            ),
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

@Composable
private fun DashboardBottomNavBar(
    selectedIndex: Int,
    onItemClick: (Int) -> Unit
) {
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Apps,
        BottomNavItem.Settings
    )

    NavigationBar(
        containerColor = AppColors.CardBackground,
        modifier = Modifier.clip(
            RoundedCornerShape(
                topStart = 24.dp,
                topEnd = 24.dp
            )
        )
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
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        fontSize = 12.sp
                    )
                },
                selected = selectedIndex == index,
                onClick = { onItemClick(index) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AppColors.AccentBlue,
                    selectedTextColor = AppColors.AccentBlue,
                    unselectedIconColor = AppColors.TextGray,
                    unselectedTextColor = AppColors.TextGray,
                    indicatorColor = AppColors.AccentBlue.copy(alpha = 0.12f)
                )
            )
        }
    }
}
