package com.example.usageguard.ui.statistcs

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import com.example.usageguard.data.repository.DailyUsageData
import com.example.usageguard.data.repository.MonthlyUsageData
import com.example.usageguard.ui.statistics.StatisticsState
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.utils.DataSizeFormatter
import java.util.Calendar
import com.example.usageguard.ui.design.UgLoadingCentered
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.example.usageguard.ui.design.UgColors

// ═══════════════════════════════════════════════
// ★★★ Statistics Screen - التصميم التاني ★★★
// ═══════════════════════════════════════════════

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit = {},
    previewState: StatisticsState? = null
) {
    val vmState by viewModel.state.collectAsState()
    val state = previewState ?: vmState
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasUsageAccess = com.example.usageguard.utils.PermissionUtils.hasUsageAccessPermission(context)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // ─── Header ───
            StatisticsHeader(onBack = onBack)

            Spacer(modifier = Modifier.height(16.dp))

            // ─── Month Selector ───
            MonthSelector(
                monthName = state.selectedMonthName,
                onPrevious = { viewModel.goToPreviousMonth() },
                onNext = { viewModel.goToNextMonth() }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ⭐ من غير صلاحية الاستخدام الأرقام مش حقيقية — نقولها بدل ما نعرض أصفار
            if (!hasUsageAccess) {
                com.example.usageguard.ui.components.UsageAccessNotice(
                    onOpenSettings = {
                        com.example.usageguard.utils.PermissionUtils.openUsageAccessSettings(context)
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // شهر مفيهوش بيانات: نقولها صريحة بدل ما الشاشة تبان كأن الزرار ماعملش حاجة
            if (!state.isLoading && state.monthTotalBytes <= 0L) {
                Text(
                    text = stringResource(R.string.stats_empty_month),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(12.dp))
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    UgLoadingCentered(stringResource(R.string.loading_data))
                }
            } else {
                // ─── Total Usage Card ───
                TotalUsageCard(
                    totalGB = state.monthTotalGB(),
                    wifiGB = state.monthWifiGB(),
                    mobileGB = state.monthMobileGB(),
                    wifiPercent = state.wifiPercentage(),
                    mobilePercent = state.mobilePercentage(),
                    // من غير صلاحية الأرقام مش حقيقية: نعرض «—» بدل أصفار مضلّلة
                    hasUsageAccess = hasUsageAccess
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Usage Trend Chart ───
                UsageTrendCard(
                    dailyData = state.dailyUsageList,
                    formatBytes = { viewModel.formatBytes(it) }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Top Usage Days ───
                // من غير صلاحية الوصول كل الأيام صفر، فمابنعرضش الكارت خالص
                if (hasUsageAccess) {
                    TopUsageDaysCard(
                        topDays = state.topUsageDays,
                        formatBytes = { viewModel.formatBytes(it) },
                        formatDate = { viewModel.formatDate(it) }
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // ─── Monthly Comparison ───
                    MonthlyComparisonCard(
                        months = state.last3Months,
                        changePercentage = state.changePercentage,
                        isIncrease = state.isIncrease,
                        formatBytes = { viewModel.formatBytes(it) },
                        getMonthName = { viewModel.getMonthShortName(it) }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────
// Header
// ─────────────────────────────────────────────
@Composable
private fun StatisticsHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(38.dp)
                .background(color = AppColors.CardBackground, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "رجوع",
                tint = AppColors.AccentGold,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.stats_title),
                color = AppColors.TextWhite,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.stats_subtitle),
                color = AppColors.TextGray,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────
// Month Selector (◀ April 2026 ▶)
// ─────────────────────────────────────────────
@Composable
private fun MonthSelector(
    monthName: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // في RTL أول عنصر بيقع على اليمين = الشهر السابق
            MonthArrow(onClick = onPrevious, pointsRight = true, tag = "month_prev")

            Text(
                text = monthName,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp).testTag("month_label"),
                color = AppColors.TextWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            MonthArrow(onClick = onNext, pointsRight = false, tag = "month_next")
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ Total Usage Card (الدايرة + WiFi/Mobile) ★★★
// ═══════════════════════════════════════════════
@Composable
private fun TotalUsageCard(
    totalGB: Double,
    wifiGB: Double,
    mobileGB: Double,
    wifiPercent: Float,
    mobilePercent: Float,
    hasUsageAccess: Boolean = true
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ─── الدايرة ───
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(110.dp)
            ) {
                // Animated ring
                val animatedProgress by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(1200),
                    label = "ring_anim"
                )

                Canvas(modifier = Modifier.size(100.dp)) {
                    val strokeWidth = 10.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                    val arcSize = Size(radius * 2, radius * 2)

                    // Track
                    drawArc(
                        color = AppColors.TrackGray,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )

                    // WiFi portion (ذهبي)
                    drawArc(
                        color = AppColors.AccentGold,
                        startAngle = -90f,
                        sweepAngle = 360f * wifiPercent * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )

                    // Mobile portion (برتقالي) - يبدأ بعد WiFi
                    drawArc(
                        color = AppColors.Orange,
                        startAngle = -90f + (360f * wifiPercent),
                        sweepAngle = 360f * mobilePercent * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )
                }

                // Center text — «—» لو مفيش صلاحية (الأرقام مش حقيقية)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (hasUsageAccess) DataSizeFormatter.formatValue(totalGB) else "—",
                        color = AppColors.TextWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasUsageAccess) DataSizeFormatter.formatUnit(totalGB) else "",
                        color = AppColors.AccentGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.width(22.dp))

            // ─── التفاصيل ───
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_total_month),
                    color = AppColors.TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // WiFi bar
                UsageSplitRow(
                    icon = Icons.Default.Wifi,
                    label = stringResource(R.string.stats_wifi),
                    value = if (hasUsageAccess) ltr(DataSizeFormatter.format(wifiGB)) else "—",
                    progress = wifiPercent,
                    color = AppColors.AccentGold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mobile bar
                UsageSplitRow(
                    icon = Icons.Default.SignalCellularAlt,
                    label = stringResource(R.string.stats_mobile),
                    value = if (hasUsageAccess) ltr(DataSizeFormatter.format(mobileGB)) else "—",
                    progress = mobilePercent,
                    color = AppColors.Orange
                )
            }
        }
    }
}

@Composable
private fun UsageSplitRow(
    icon: ImageVector,
    label: String,
    value: String,
    progress: Float,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
            }
            Text(
                text = value,
                color = color,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))

        // Progress bar
        val animatedProgress by animateFloatAsState(
            targetValue = progress,
            animationSpec = tween(1000),
            label = "progress_$label"
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            // Track
            drawRoundRect(
                color = AppColors.TrackGray,
                cornerRadius = CornerRadius(3.dp.toPx()),
                size = Size(size.width, size.height)
            )
            // Fill
            drawRoundRect(
                color = color,
                cornerRadius = CornerRadius(3.dp.toPx()),
                size = Size(size.width * animatedProgress, size.height)
            )
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ Usage Trend Line Chart ★★★
// ═══════════════════════════════════════════════
@Composable
private fun UsageTrendCard(
    dailyData: List<DailyUsageData>,
    formatBytes: (Long) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // العنوان لوحده، والمتوسط في سطر تحته — مفيش تراكب مع الرسم
            Text(
                text = stringResource(R.string.stats_usage_trend),
                color = AppColors.TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (dailyData.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.stats_avg, formatBytes(dailyData.map { it.totalBytes }.average().toLong())),
                    color = AppColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (dailyData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.stats_no_data),
                        color = AppColors.TextGray,
                        fontSize = 14.sp
                    )
                }
            } else {
                // ─── Line Chart ───
                var animProgress by remember { mutableFloatStateOf(0f) }
                val animatedProgress by animateFloatAsState(
                    targetValue = animProgress,
                    animationSpec = tween(1500),
                    label = "chart_anim"
                )
                LaunchedEffect(dailyData) {
                    animProgress = 0f
                    animProgress = 1f
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val maxBytes = dailyData.maxOf { it.totalBytes }.coerceAtLeast(1L)
                    val chartWidth = size.width
                    val chartHeight = size.height - 30.dp.toPx()
                    val stepX = if (dailyData.size > 1) chartWidth / (dailyData.size - 1) else chartWidth
                    val bottomY = chartHeight

                    // ─── Grid lines (3 horizontal) ───
                    for (i in 0..3) {
                        val y = bottomY - (bottomY * i / 3f)
                        drawLine(
                            color = AppColors.TrackGray,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    }

                    // ─── Build path ───
                    val points = dailyData.mapIndexed { index, data ->
                        val x = index * stepX
                        val y = bottomY - (data.totalBytes.toFloat() / maxBytes * bottomY)
                        Offset(x, y)
                    }

                    // ─── Gradient fill under curve ───
                    if (points.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(points.first().x, bottomY)
                            points.forEachIndexed { i, point ->
                                val animatedY = bottomY + (point.y - bottomY) * animatedProgress
                                if (i == 0) {
                                    lineTo(point.x, animatedY)
                                } else {
                                    val prev = points[i - 1]
                                    val prevAnimY = bottomY + (prev.y - bottomY) * animatedProgress
                                    val cpX1 = (prev.x + point.x) / 2
                                    cubicTo(cpX1, prevAnimY, cpX1, animatedY, point.x, animatedY)
                                }
                            }
                            lineTo(points.last().x, bottomY)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    AppColors.AccentGold.copy(alpha = 0.3f),
                                    AppColors.AccentGold.copy(alpha = 0.05f),
                                    Color.Transparent
                                )
                            )
                        )

                        // ─── Line curve ───
                        val linePath = Path().apply {
                            points.forEachIndexed { i, point ->
                                val animatedY = bottomY + (point.y - bottomY) * animatedProgress
                                if (i == 0) {
                                    moveTo(point.x, animatedY)
                                } else {
                                    val prev = points[i - 1]
                                    val prevAnimY = bottomY + (prev.y - bottomY) * animatedProgress
                                    val cpX1 = (prev.x + point.x) / 2
                                    cubicTo(cpX1, prevAnimY, cpX1, animatedY, point.x, animatedY)
                                }
                            }
                        }

                        drawPath(
                            path = linePath,
                            color = AppColors.AccentGold,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )

                        // ─── Dots on data points ───
                        points.forEach { point ->
                            val animatedY = bottomY + (point.y - bottomY) * animatedProgress
                            // Glow
                            drawCircle(
                                color = AppColors.AccentGold.copy(alpha = 0.2f),
                                radius = 6.dp.toPx(),
                                center = Offset(point.x, animatedY)
                            )
                            // Dot
                            drawCircle(
                                color = AppColors.AccentGold,
                                radius = 3.dp.toPx(),
                                center = Offset(point.x, animatedY)
                            )
                        }
                    }

                    // ─── Day labels at bottom ───
                    val labelPaint = Paint().apply {
                        color = android.graphics.Color.parseColor("#8E8E93")
                        textSize = 9.sp.toPx()
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }

                    val totalDays = dailyData.size
                    val labelInterval = when {
                        totalDays <= 7 -> 1
                        totalDays <= 15 -> 2
                        else -> 5
                    }

                    dailyData.forEachIndexed { index, data ->
                        if (index % labelInterval == 0 || index == totalDays - 1) {
                            val x = index * stepX
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = data.date
                            }
                            val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
                            drawContext.canvas.nativeCanvas.drawText(
                                dayNum,
                                x,
                                size.height,
                                labelPaint
                            )
                        }
                    }
                }

                // ─── Legend ───
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.stats_days),
                        color = AppColors.TextGray,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ Top Usage Days Card ★★★
// ═══════════════════════════════════════════════
@Composable
private fun TopUsageDaysCard(
    topDays: List<DailyUsageData>,
    formatBytes: (Long) -> String,
    formatDate: (Long) -> String
) {
    val medals = listOf("1", "2", "3")
    val colors = listOf(AppColors.AccentGold, AppColors.AccentLight, AppColors.Orange)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.stats_top_days),
                    color = AppColors.TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (topDays.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_no_data_yet),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            } else {
                val maxBytes = topDays.maxOfOrNull { it.totalBytes } ?: 1L

                topDays.forEachIndexed { index, day ->
                    val progress = (day.totalBytes.toFloat() / maxBytes).coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = tween(1000, delayMillis = index * 200),
                        label = "top_day_$index"
                    )
                    val color = colors.getOrElse(index) { AppColors.TextGray }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = medals.getOrElse(index) { "•" },
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDate(day.date),
                                    color = AppColors.TextWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = formatBytes(day.totalBytes),
                                    color = color,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))

                            // Progress bar
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            ) {
                                drawRoundRect(
                                    color = AppColors.TrackGray,
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                    size = Size(size.width, size.height)
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(color, color.copy(alpha = 0.6f))
                                    ),
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                    size = Size(size.width * animatedProgress, size.height)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════
// ★★★ Monthly Comparison Card (3 شهور) ★★★
// ═══════════════════════════════════════════════
@Composable
private fun MonthlyComparisonCard(
    months: List<MonthlyUsageData>,
    changePercentage: Double,
    isIncrease: Boolean,
    formatBytes: (Long) -> String,
    getMonthName: (Int) -> String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.stats_monthly_comparison),
                color = AppColors.TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (months.isEmpty()) {
                Text(
                    text = "—",
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            } else {
                val maxBytes = months.maxOf { it.totalBytes }.coerceAtLeast(1L)

                months.forEachIndexed { index, month ->
                    val progress = (month.totalBytes.toFloat() / maxBytes).coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = tween(1200, delayMillis = index * 250),
                        label = "month_bar_$index"
                    )

                    val barColor = when (index) {
                        months.lastIndex -> AppColors.AccentGold
                        months.lastIndex - 1 -> AppColors.AccentLight
                        else -> AppColors.AccentDark
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = getMonthName(month.month),
                            color = AppColors.TextGray,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.width(40.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))

                        // Bar
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        ) {
                            // Track
                            drawRoundRect(
                                color = AppColors.TrackGray,
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                size = Size(size.width, size.height)
                              )
                            // Fill
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        barColor.copy(alpha = 0.7f),
                                        barColor
                                    )
                                ),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                size = Size(
                                    size.width * animatedProgress,
                                    size.height
                                )
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = formatBytes(month.totalBytes),
                            color = AppColors.TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(60.dp)
                        )
                    }
                }

                // ─── Change percentage ───
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (isIncrease)
                                AppColors.Orange.copy(alpha = 0.08f)
                            else
                                AppColors.Green.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(UgRadius.inner)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isIncrease)
                            Icons.AutoMirrored.Filled.TrendingUp
                        else
                            Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        tint = if (isIncrease) AppColors.Orange else AppColors.Green,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isIncrease)
                            stringResource(R.string.stats_change_up, String.format(java.util.Locale.US, "%.1f", changePercentage))
                        else
                            stringResource(R.string.stats_change_down, String.format(java.util.Locale.US, "%.1f", changePercentage)),
                        color = if (isIncrease) AppColors.Orange else AppColors.Green,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}


/** رقم + وحدة باتجاه LTR جوه نص عربي */
private fun ltr(value: String): String = "\u202A$value\u202C"

/** سهم تنقّل الشهر: نفس الشكل للاتنين، والاتجاه بيتقلب مع RTL */
@Composable
private fun MonthArrow(onClick: () -> Unit, pointsRight: Boolean, tag: String = "") {
    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    // في RTL السهم اللي بيشاور يمين معناه «الشهر السابق»
    val icon = when {
        isRtl && pointsRight -> Icons.Default.ChevronRight
        isRtl -> Icons.Default.ChevronLeft
        pointsRight -> Icons.Default.ChevronRight
        else -> Icons.Default.ChevronLeft
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(UgColors.Gold.copy(alpha = 0.12f))
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = UgColors.Gold,
            modifier = Modifier.size(22.dp)
        )
    }
}
