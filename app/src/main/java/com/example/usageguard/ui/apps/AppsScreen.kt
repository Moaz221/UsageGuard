package com.example.usageguard.ui.apps

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.utils.PermissionUtils
import androidx.compose.ui.text.style.TextOverflow

// ═══════════════════════════════════════════════
// Usage Category Model
// ═══════════════════════════════════════════════
private enum class UsageCategory(
    val title: String,
    val icon: ImageVector,
    val color: Color
) {
    HEAVY("HEAVY USAGE", Icons.Default.LocalFireDepartment, Color(0xFFEF4444)),
    MODERATE("MODERATE USAGE", Icons.Default.Speed, Color(0xFFF59E0B)),
    LOW("LOW USAGE", Icons.Default.TrendingDown, Color(0xFF34C759))
}

private fun categorizeApps(apps: List<AppItem>): Map<UsageCategory, List<AppItem>> {
    val sorted = apps.sortedByDescending { it.usageGB() }
    val result = mutableMapOf<UsageCategory, List<AppItem>>()

    val heavy = sorted.filter { it.usageGB() >= 0.5 }
    val moderate = sorted.filter { it.usageGB() in 0.1..0.499 }
    val low = sorted.filter { it.usageGB() < 0.1 }

    if (heavy.isNotEmpty()) result[UsageCategory.HEAVY] = heavy
    if (moderate.isNotEmpty()) result[UsageCategory.MODERATE] = moderate
    if (low.isNotEmpty()) result[UsageCategory.LOW] = low

    return result
}

// ═══════════════════════════════════════════════
// ★★★ Main Screen - كله في LazyColumn واحد ★★★
// ═══════════════════════════════════════════════
@Composable
fun AppsScreen(
    viewModel: AppsViewModel = viewModel()
) {
    val context = LocalContext.current

    val apps by viewModel.apps.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val saveMessage by viewModel.saveMessage.collectAsState()

    val totalAppsCount by viewModel.totalAppsCount.collectAsState()
    val blockedCount by viewModel.blockedCount.collectAsState()
    val videoAppsCount by viewModel.videoAppsCount.collectAsState()

    var selectedAppForLimit by remember { mutableStateOf<AppItem?>(null) }

    val categorized = remember(apps) { categorizeApps(apps) }

    val expandedCategories = remember {
        mutableStateMapOf<UsageCategory, Boolean>().apply {
            UsageCategory.entries.forEach { put(it, true) }
        }
    }

    // ── Save message toast ──
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = saveMessage != null,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Green.copy(alpha = 0.95f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = saveMessage ?: "",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    RefreshOnResume { viewModel.refreshPermissionAndData() }

    // ── Limit Dialog ──
    if (selectedAppForLimit != null) {
        SetLimitDialog(
            app = selectedAppForLimit!!,
            onDismiss = { selectedAppForLimit = null },
            onConfirm = { limit ->
                viewModel.setAppLimit(selectedAppForLimit!!.packageName, limit)
                selectedAppForLimit = null
            }
        )
    }

    // ★★★ كل حاجة في LazyColumn واحد عشان تتحرك مع الـ scroll ★★★
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {

        // ══════════════════════════════
        // ★ 1. Header (بدون blocked badge) ★
        // ══════════════════════════════
        item(key = "header") {
            Spacer(modifier = Modifier.height(24.dp))

            Column {
                Text(
                    text = stringResource(R.string.apps_title),
                    color = AppColors.TextWhite,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.apps_subtitle),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        // ══════════════════════════════
        // ★ 2. Stats Row ★
        // ══════════════════════════════
        item(key = "stats") {
            StatsRow(
                totalApps = totalAppsCount,
                blockedApps = blockedCount,
                overLimitApps = apps.count {
                    it.hasCustomLimit && it.customLimitGB > 0 && it.usageGB() >= it.customLimitGB
                }
            )
            Spacer(modifier = Modifier.height(18.dp))
        }

        // ══════════════════════════════
        // ★ 3. Search Bar ★
        // ══════════════════════════════
        item(key = "search") {
            SearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.onSearch(it) }
            )
            Spacer(modifier = Modifier.height(18.dp))
        }

        // ══════════════════════════════
        // ★ 4. Tabs ★
        // ══════════════════════════════
        item(key = "tabs") {
            TabRow(
                selectedTabIndex = AppsTab.entries.indexOf(selectedTab),
                containerColor = Color.Transparent,
                contentColor = AppColors.AccentGold,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(
                            tabPositions[AppsTab.entries.indexOf(selectedTab)]
                        ),
                        color = AppColors.AccentGold
                    )
                }
            ) {
                AppsTab.entries.forEach { tab ->
                    val count = when (tab) {
                        AppsTab.ALL -> totalAppsCount
                        AppsTab.BLOCKED -> blockedCount
                        AppsTab.VIDEO -> videoAppsCount
                    }
                    val tabTitle = when (tab) {
                        AppsTab.ALL -> stringResource(R.string.tab_all)
                        AppsTab.BLOCKED -> stringResource(R.string.tab_blocked)
                        AppsTab.VIDEO -> stringResource(R.string.tab_video)
                    }

                    Tab(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = {
                            Text(
                                text = "$tabTitle ($count)",
                                color = if (selectedTab == tab) AppColors.AccentGold
                                else AppColors.TextGray,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold
                                else FontWeight.Normal
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ══════════════════════════════
        // ★ 5. Content ★
        // ══════════════════════════════
        when {
            isLoading -> {
                item(key = "loading") { LoadingState() }
            }

            !hasPermission -> {
                item(key = "permission") {
                    UsagePermissionCard(
                        onOpenSettings = { PermissionUtils.openUsageAccessSettings(context) }
                    )
                }
            }

            apps.isEmpty() -> {
                item(key = "empty") { EmptyAppsMessage() }
            }

            else -> {
                // ── Grouped Apps (iOS Style) ──
                categorized.forEach { (category, categoryApps) ->

                    // Section Header
                    item(key = "header_${category.name}") {
                        CategoryHeader(
                            category = category,
                            appCount = categoryApps.size,
                            isExpanded = expandedCategories[category] ?: true,
                            onToggle = {
                                expandedCategories[category] =
                                    !(expandedCategories[category] ?: true)
                            }
                        )
                    }

                    // Apps Card
                    if (expandedCategories[category] == true) {
                        item(key = "spacer_start_${category.name}") {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        item(key = "group_${category.name}") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = AppColors.CardBackground
                                ),
                                shape = RoundedCornerShape(UgRadius.card)
                            ) {
                                Column {
                                    categoryApps.forEachIndexed { index, app ->
                                        GroupedAppRow(
                                            app = app,
                                            categoryColor = category.color,
                                            onToggleBlock = {
                                                viewModel.toggleBlock(app.packageName)
                                            },
                                            onTap = { selectedAppForLimit = app }
                                        )
                                        if (index < categoryApps.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(
                                                    start = 68.dp,
                                                    end = 16.dp
                                                ),
                                                color = AppColors.TrackGray,
                                                thickness = 0.5.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "spacer_end_${category.name}") {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }

                // Footer hint
                item(key = "footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.apps_hint),
                            color = AppColors.TextGray.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Bottom padding
        item(key = "bottom_space") {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// ═══════════════════════════════════════════════
// ★ Stats Summary Row ★
// ═══════════════════════════════════════════════
@Composable
private fun StatsRow(
    totalApps: Int,
    blockedApps: Int,
    overLimitApps: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(value = ltr("$totalApps"), label = stringResource(R.string.apps_stat_total), color = AppColors.AccentGold)
            StatDivider()
            StatItem(value = ltr("$blockedApps"), label = stringResource(R.string.apps_stat_blocked), color = AppColors.Red)
            StatDivider()
            StatItem(value = ltr("$overLimitApps"), label = stringResource(R.string.apps_stat_over), color = AppColors.Orange)
        }
    }
}

@Composable
private fun StatItem(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, color = AppColors.TextGray, fontSize = 11.sp)
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(AppColors.TrackGray)
    )
}

// ═══════════════════════════════════════════════
// ★ Category Header ★
// ═══════════════════════════════════════════════
@Composable
private fun CategoryHeader(
    category: UsageCategory,
    appCount: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        category.color.copy(alpha = 0.12f),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = category.color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = category.title,
                color = category.color,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(
                        category.color.copy(alpha = 0.10f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$appCount",
                    color = category.color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Icon(
            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp
            else Icons.Default.KeyboardArrowDown,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = AppColors.TextGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ═══════════════════════════════════════════════
// ★★★ Grouped App Row (iOS Style) ★★★
// ═══════════════════════════════════════════════
@Composable
private fun GroupedAppRow(
    app: AppItem,
    categoryColor: Color,
    onToggleBlock: () -> Unit,
    onTap: () -> Unit
) {
    val usagePercent = if (app.customLimitGB > 0)
        (app.usageGB() / app.customLimitGB).toFloat().coerceIn(0f, 1f)
    else 0f

    val isOverLimit = app.hasCustomLimit && app.customLimitGB > 0 &&
            app.usageGB() >= app.customLimitGB

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── App Icon ──
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = if (app.isBlocked) AppColors.Red.copy(alpha = 0.12f)
                    else categoryColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(UgRadius.inner)
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                packageName = app.packageName,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 10
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // ── App Info + Progress ──
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = app.name,
                    color = AppColors.TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = app.formattedUsage(),
                    color = if (isOverLimit) AppColors.Red else AppColors.TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (app.hasCustomLimit && app.customLimitGB > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .background(AppColors.TrackGray)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(usagePercent)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50.dp))
                                .background(
                                    when {
                                        usagePercent >= 0.9f -> AppColors.Red
                                        usagePercent >= 0.6f -> AppColors.Orange
                                        else -> categoryColor
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(usagePercent * 100).toInt()}%",
                        color = when {
                            usagePercent >= 0.9f -> AppColors.Red
                            usagePercent >= 0.6f -> AppColors.Orange
                            else -> AppColors.TextGray
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = app.lastUsed,
                    color = AppColors.TextGray,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // ★★★ Switch للـ Block/Unblock بدل النقطة ★★★
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 4.dp)
        ) {
            Text(
                text = stringResource(if (app.isBlocked) R.string.apps_state_blocked else R.string.apps_state_active),
                color = if (app.isBlocked) AppColors.Red else AppColors.Green,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Switch(
                checked = app.isBlocked,
                onCheckedChange = { onToggleBlock() },
                modifier = Modifier
                    .height(20.dp)
                    .width(36.dp),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = AppColors.Red,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TrackGray,
                    uncheckedThumbColor = Color.White
                )
            )
        }
    }
}

// ═══════════════════════════════════════════════
// Loading State
// ═══════════════════════════════════════════════
@Composable
private fun LoadingState() {
    // سكيليتون قريب من شكل القائمة بدل شاشة فاضية
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = AppColors.AccentGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.loading_data),
                color = AppColors.TextGray,
                fontSize = 13.sp
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        repeat(6) { i ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.CardBackground)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (i % 2 == 0) 0.55f else 0.42f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AppColors.CardBackground)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(AppColors.CardBackground)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppColors.CardBackground)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════
// Set Limit Dialog
// ═══════════════════════════════════════════════
@Composable
private fun SetLimitDialog(
    app: AppItem,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var limitText by remember {
        mutableStateOf(
            if (app.customLimitGB > 0) app.customLimitGB.toString() else ""
        )
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        shape = RoundedCornerShape(UgRadius.card),
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                AppColors.AccentGold.copy(alpha = 0.12f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(
                            packageName = app.packageName,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 8
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = app.name,
                            color = AppColors.TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.apps_current, app.formattedUsage()),
                            color = AppColors.AccentGold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.dialog_set_limit_desc),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it; showError = false },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(stringResource(R.string.dialog_input_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_input_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(UgRadius.card),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.AccentGold,
                        unfocusedBorderColor = AppColors.TrackGray,
                        focusedLabelColor = AppColors.AccentGold,
                        cursorColor = AppColors.AccentGold
                    )
                )

                if (showError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.dialog_error_invalid),
                        color = AppColors.Red,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.dialog_quick_select),
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.1, 0.5, 1.0, 2.0).forEach { value ->
                        QuickLimitChip(
                            value = "${value}GB",
                            isSelected = limitText == value.toString(),
                            onClick = { limitText = value.toString() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = AppColors.TrackGray)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = if (app.isBlocked) AppColors.Red else AppColors.TextGray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (app.isBlocked) stringResource(R.string.app_blocked)
                            else stringResource(R.string.app_allowed),
                            color = if (app.isBlocked) AppColors.Red else AppColors.Green,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (app.isBlocked) AppColors.Red else AppColors.Green,
                                CircleShape
                            )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = limitText.toDoubleOrNull()
                    if (limit != null && limit > 0) onConfirm(limit) else showError = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentGold),
                shape = RoundedCornerShape(UgRadius.inner)
            ) {
                Text(
                    stringResource(R.string.btn_save_limit),
                    color = AppColors.Background,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            Row {
                if (app.hasCustomLimit) {
                    TextButton(onClick = { onConfirm(0.0) }) {
                        Text(stringResource(R.string.btn_remove_limit), color = AppColors.Red)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_cancel), color = AppColors.TextGray)
                }
            }
        }
    )
}

// ═══════════════════════════════════════════════
// QuickLimitChip
// ═══════════════════════════════════════════════
@Composable
private fun QuickLimitChip(
    value: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) AppColors.AccentGold else AppColors.TrackGray)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            color = if (isSelected) AppColors.Background else AppColors.TextGray,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ═══════════════════════════════════════════════
// SearchBar
// ═══════════════════════════════════════════════
@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = AppColors.AccentGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = AppColors.TextWhite, fontSize = 15.sp),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            color = AppColors.TextGray,
                            fontSize = 15.sp
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
}

// ═══════════════════════════════════════════════
// UsagePermissionCard
// ═══════════════════════════════════════════════
@Composable
private fun UsagePermissionCard(onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = AppColors.AccentGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(UgRadius.card)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Usage Stats",
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.permission_required_title),
                color = AppColors.TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.usage_access_needed_desc),
                color = AppColors.TextGray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentGold),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Text(
                    text = stringResource(R.string.btn_open_settings),
                    color = AppColors.Background,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════
// EmptyAppsMessage
// ═══════════════════════════════════════════════
@Composable
private fun EmptyAppsMessage() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = AppColors.AccentGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(UgRadius.card)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneAndroid,
                    contentDescription = "No Apps",
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_apps_title),
                color = AppColors.TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_apps_desc),
                color = AppColors.TextGray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─────────────────────────────────────────────
// RefreshOnResume
// ─────────────────────────────────────────────
@Composable
private fun RefreshOnResume(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

fun Double.format(decimals: Int): String = String.format(java.util.Locale.US, "%.${decimals}f", this)


/** أرقام لاتينية باتجاه LTR جوه نص عربي */
private fun ltr(value: String): String = "\u202A$value\u202C"
