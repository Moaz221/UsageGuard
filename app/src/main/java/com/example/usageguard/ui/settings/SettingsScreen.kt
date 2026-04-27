package com.example.usageguard.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.ui.theme.AppColors

// ⭐ تعريف الـ Sub Screens
sealed class SettingsScreen(val title: String) {
    object Main : SettingsScreen("Settings")
    object DataLimit : SettingsScreen("Data Limit")
    object BillingCycle : SettingsScreen("Billing Cycle")
    object AlertThreshold : SettingsScreen("Alert Threshold")
    object BlockMode : SettingsScreen("Block Mode")
    object GracePeriod : SettingsScreen("Grace Period")
    object Performance : SettingsScreen("Performance")
    object UserGuide : SettingsScreen("User Guide & Privacy")
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var currentScreen by remember { mutableStateOf<SettingsScreen>(SettingsScreen.Main) }
    var searchQuery by remember { mutableStateOf("") }

    // ⭐ إصلاح مشكلة الخروج من التطبيق عند الضغط على Back
    BackHandler(enabled = currentScreen != SettingsScreen.Main) {
        currentScreen = SettingsScreen.Main
    }

    AnimatedVisibility(
        visible = currentScreen == SettingsScreen.Main,
        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
    ) {
        SettingsMainScreen(
            state = state,
            searchQuery = searchQuery,
            onSearchChange = { searchQuery = it },
            onItemClick = { currentScreen = it }
        )
    }

    AnimatedVisibility(
        visible = currentScreen != SettingsScreen.Main,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
    ) {
        when (currentScreen) {
            SettingsScreen.DataLimit -> DataLimitDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.BillingCycle -> BillingCycleDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.AlertThreshold -> AlertThresholdDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.BlockMode -> BlockModeDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.GracePeriod -> GracePeriodDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.Performance -> PerformanceDetailScreen(
                state = state,
                onBack = { currentScreen = SettingsScreen.Main },
                viewModel = viewModel
            )
            SettingsScreen.UserGuide -> UserGuideScreen(
                onBack = { currentScreen = SettingsScreen.Main }
            )
            else -> {}
        }
    }
}

// ============================================
// ⭐ الشاشة الرئيسية (iOS-Style List)
// ============================================
@Composable
private fun SettingsMainScreen(
    state: SettingsState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onItemClick: (SettingsScreen) -> Unit
) {
    // فلترة العناصر حسب البحث
    val allItems = remember(state) {
        listOf(
            SettingsListItem("Data Limit", "${state.dataLimitGB} GB · ${state.limitPeriod.displayName}", "📊", SettingsScreen.DataLimit),
            SettingsListItem("Billing Cycle", "${state.limitPeriod.displayName} · Day ${state.billingCycleStartDay}", "📅", SettingsScreen.BillingCycle),
            SettingsListItem("Alert Threshold", "${(state.alertThresholdPercent * 100).toInt()}%", "⚠️", SettingsScreen.AlertThreshold),
            SettingsListItem("Block Mode", state.blockMode.displayName, "🎯", SettingsScreen.BlockMode),
            SettingsListItem("Grace Period", if (state.gracePeriodEnabled) "${state.gracePeriodSeconds} sec" else "Off", "⏱️", SettingsScreen.GracePeriod),
            SettingsListItem("Performance", "Active: ${state.activeMonitorIntervalSeconds}s", "⚡", SettingsScreen.Performance),
            SettingsListItem("User Guide & Privacy", "Learn how it works", "📖", SettingsScreen.UserGuide)
        )
    }

    val filteredItems = if (searchQuery.isBlank()) {
        allItems
    } else {
        allItems.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                    it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Settings",
            color = AppColors.TextWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Customize your protection",
            color = AppColors.TextGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ⭐ Search Bar
        SearchBar(
            query = searchQuery,
            onQueryChange = onSearchChange
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ⭐ Toggles المباشرة (يدويتها بسرعة)
        SectionHeader("QUICK TOGGLES")
        QuickTogglesCard(
            autoBlockEnabled = state.autoBlockEnabled,
            blockOnlyOnMobile = state.blockOnlyOnMobileData,
            mobileDataWarning = state.mobileDataWarningEnabled,
            onAutoBlockChange = { /* viewModel.toggleAutoBlock(it) */ },
            onMobileBlockChange = { /* viewModel.toggleBlockOnlyOnMobileData(it) */ },
            onWarningChange = { /* viewModel.toggleMobileDataWarning(it) */ }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ⭐ القائمة الرئيسية
        SectionHeader("CONFIGURATION")
        SettingsListCard(
            items = filteredItems,
            onItemClick = onItemClick
        )

        Spacer(modifier = Modifier.height(40.dp))
    }
}

// ============================================
// ⭐ Search Bar
// ============================================
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = AppColors.TextGray,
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
                        Text("Search settings...", color = AppColors.TextGray, fontSize = 15.sp)
                    }
                    innerTextField()
                }
            )
        }
    }
}

// ============================================
// ⭐ Section Header
// ============================================
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = AppColors.TextGray,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )
}

// ============================================
// ⭐ Quick Toggles Card
// ============================================
@Composable
private fun QuickTogglesCard(
    autoBlockEnabled: Boolean,
    blockOnlyOnMobile: Boolean,
    mobileDataWarning: Boolean,
    onAutoBlockChange: (Boolean) -> Unit,
    onMobileBlockChange: (Boolean) -> Unit,
    onWarningChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            ToggleRow("🛡️", "Auto Block", autoBlockEnabled, onAutoBlockChange)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow("📱", "Block Mobile Only", blockOnlyOnMobile, onMobileBlockChange)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow("📶", "Mobile Data Warning", mobileDataWarning, onWarningChange)
        }
    }
}

@Composable
private fun ToggleRow(
    emoji: String,
    title: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = AppColors.TextWhite,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = isChecked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppColors.AccentBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = AppColors.TrackGray
            )
        )
    }
}

// ============================================
// ⭐ Settings List Item Model
// ============================================
data class SettingsListItem(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val screen: SettingsScreen
)

@Composable
private fun SettingsListCard(
    items: List<SettingsListItem>,
    onItemClick: (SettingsScreen) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            items.forEachIndexed { index, item ->
                SettingsListItemRow(
                    item = item,
                    onClick = { onItemClick(item.screen) }
                )
                if (index < items.size - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = AppColors.TrackGray
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsListItemRow(
    item: SettingsListItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    AppColors.AccentBlue.copy(alpha = 0.15f),
                    RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = item.emoji, fontSize = 18.sp)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = AppColors.TextWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                color = AppColors.TextGray,
                fontSize = 12.sp
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AppColors.TextGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ============================================
// ⭐ Top Bar (للشاشات الفرعية)
// ============================================
@Composable
private fun DetailTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = AppColors.TextWhite
            )
        }
        Text(
            text = title,
            color = AppColors.TextWhite,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 1: Data Limit
// ============================================
@Composable
private fun DataLimitDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    var showCustomInput by remember { mutableStateOf(state.selectedLimitOption == LimitOption.CUSTOM) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Data Limit", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Set your total data package limit",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // الكارت الكبير اللي بيعرض الليميت الحالي
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.AccentBlue.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "%.1f GB".format(state.dataLimitGB),
                        color = AppColors.AccentBlue,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Current Limit",
                        color = AppColors.TextGray,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("PRESETS", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LimitChipBig("1 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_1) {
                    viewModel.selectLimitOption(LimitOption.GB_1); showCustomInput = false
                }
                LimitChipBig("2 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_2) {
                    viewModel.selectLimitOption(LimitOption.GB_2); showCustomInput = false
                }
                LimitChipBig("5 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_5) {
                    viewModel.selectLimitOption(LimitOption.GB_5); showCustomInput = false
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LimitChipBig("10 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_10) {
                    viewModel.selectLimitOption(LimitOption.GB_10); showCustomInput = false
                }
                LimitChipBig("Custom", Modifier.weight(2f), state.selectedLimitOption == LimitOption.CUSTOM) {
                    viewModel.selectLimitOption(LimitOption.CUSTOM); showCustomInput = true
                }
            }

            if (showCustomInput) {
                Spacer(modifier = Modifier.height(20.dp))
                Text("CUSTOM VALUE", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                CustomLimitInput(state.dataLimitGB) { viewModel.setCustomLimit(it) }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 2: Billing Cycle
// ============================================
@Composable
private fun BillingCycleDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Billing Cycle", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Choose your billing period",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // اختيار الفترة
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    LimitPeriod.entries.forEach { period ->
                        RadioOption(
                            title = period.displayName,
                            subtitle = when (period) {
                                LimitPeriod.DAILY -> "Resets every day at midnight"
                                LimitPeriod.WEEKLY -> "Resets every Monday"
                                LimitPeriod.MONTHLY -> "Resets on day ${state.billingCycleStartDay}"
                            },
                            isSelected = state.limitPeriod == period,
                            onClick = { viewModel.setLimitPeriod(period) }
                        )
                        if (period != LimitPeriod.entries.last()) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
                        }
                    }
                }
            }

            // اختيار اليوم لو Monthly
            if (state.limitPeriod == LimitPeriod.MONTHLY) {
                Spacer(modifier = Modifier.height(20.dp))
                Text("START DAY", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (state.billingCycleStartDay > 1)
                                viewModel.setBillingCycleStartDay(state.billingCycleStartDay - 1)
                        }) {
                            Text("◀", color = AppColors.AccentBlue, fontSize = 24.sp)
                        }

                        Text(
                            text = "Day ${state.billingCycleStartDay}",
                            color = AppColors.TextWhite,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        IconButton(onClick = {
                            if (state.billingCycleStartDay < 31)
                                viewModel.setBillingCycleStartDay(state.billingCycleStartDay + 1)
                        }) {
                            Text("▶", color = AppColors.AccentBlue, fontSize = 24.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 3: Alert Threshold
// ============================================
@Composable
private fun AlertThresholdDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Alert Threshold", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${(state.alertThresholdPercent * 100).toInt()}%",
                            color = AppColors.AccentBlue,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = "Alert when usage reaches",
                        color = AppColors.TextGray,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Slider(
                        value = state.alertThresholdPercent.toFloat(),
                        onValueChange = { viewModel.setAlertThreshold(it.toDouble()) },
                        valueRange = 0.5f..0.95f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentBlue,
                            activeTrackColor = AppColors.AccentBlue,
                            inactiveTrackColor = AppColors.TrackGray
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("50%", color = AppColors.TextGray, fontSize = 12.sp)
                        Text("95%", color = AppColors.TextGray, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 4: Block Mode
// ============================================
@Composable
private fun BlockModeDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Block Mode", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Choose what to block when limit is reached",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    BlockMode.entries.forEachIndexed { index, mode ->
                        RadioOption(
                            title = mode.displayName,
                            subtitle = when (mode) {
                                BlockMode.TOP_3 -> "Block top 3 data-consuming apps"
                                BlockMode.VIDEO_ONLY -> "Block video apps (YouTube, TikTok, etc.)"
                                BlockMode.ALL_LIMITED -> "Block all apps with custom limits"
                            },
                            isSelected = state.blockMode == mode,
                            onClick = { viewModel.setBlockMode(mode) }
                        )
                        if (index < BlockMode.entries.size - 1) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 5: Grace Period
// ============================================
@Composable
private fun GracePeriodDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Grace Period", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Wait before blocking apps when limit is reached",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                ToggleRow("⏱️", "Enable Grace Period", state.gracePeriodEnabled) {
                    viewModel.toggleGracePeriod(it)
                }
            }

            if (state.gracePeriodEnabled) {
                Spacer(modifier = Modifier.height(20.dp))
                Text("DURATION", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(10, 30, 60).forEach { sec ->
                        LimitChipBig(
                            "${sec}s",
                            Modifier.weight(1f),
                            state.gracePeriodSeconds == sec
                        ) { viewModel.setGracePeriodSeconds(sec) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 6: Performance
// ============================================
@Composable
private fun PerformanceDetailScreen(
    state: SettingsState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("Performance", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                "Adjust monitoring frequency to save battery",
                color = AppColors.TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Active Monitor
            IntervalCard(
                title = "Active Monitor",
                description = "When app is open",
                value = state.activeMonitorIntervalSeconds,
                options = listOf(3, 5, 10, 15),
                onChange = { viewModel.setActiveMonitorInterval(it) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Background Monitor
            IntervalCard(
                title = "Background Monitor",
                description = "When app is closed",
                value = state.backgroundMonitorIntervalSeconds,
                options = listOf(15, 30, 60, 120),
                onChange = { viewModel.setBackgroundMonitorInterval(it) }
            )

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun IntervalCard(
    title: String,
    description: String,
    value: Int,
    options: List<Int>,
    onChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(description, color = AppColors.TextGray, fontSize = 12.sp)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { sec ->
                    LimitChipBig("${sec}s", Modifier.weight(1f), value == sec) {
                        onChange(sec)
                    }
                }
            }
        }
    }
}

// ============================================
// ⭐⭐⭐ Sub-Screen 7: User Guide & Privacy
// ============================================
@Composable
private fun UserGuideScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar("User Guide & Privacy", onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {

            // Hero Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.AccentBlue.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("🛡️", fontSize = 36.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Welcome to UsageGuard",
                        color = AppColors.TextWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Your data is safe. Everything works locally on your device.",
                        color = AppColors.TextGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // كيف يعمل التطبيق؟
            Text("HOW IT WORKS", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    GuideStep("1", "Set Your Limit", "Go to Data Limit and set your monthly package size.")
                    GuideDivider()
                    GuideStep("2", "Enable Permissions", "Grant Usage Access and VPN permissions.")
                    GuideDivider()
                    GuideStep("3", "Activate Data Shield", "Turn on the shield from the Dashboard.")
                    GuideDivider()
                    GuideStep("4", "Monitor & Block", "App tracks usage and blocks apps when needed.")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // الأمان والخصوصية
            Text("SECURITY & PRIVACY", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    PrivacyPoint("🔒", "100% Local Processing", "All data analysis happens on your device. Nothing is sent to external servers.")
                    Spacer(modifier = Modifier.height(16.dp))
                    PrivacyPoint("🌐", "No Internet Required", "The app works completely offline. Your data never leaves your phone.")
                    Spacer(modifier = Modifier.height(16.dp))
                    PrivacyPoint("👁️", "No Tracking", "We don't track your browsing history, websites visited, or app content.")
                    Spacer(modifier = Modifier.height(16.dp))
                    PrivacyPoint("🆓", "No Account Required", "No login, no email, no personal information needed.")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // عن الـ VPN
            Text("ABOUT THE VPN", color = AppColors.TextGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.Green.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✅", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "100% Local VPN",
                            color = AppColors.Green,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "The VPN runs entirely on your device:",
                        color = AppColors.TextWhite,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    BulletPoint("Does NOT connect to any external server")
                    BulletPoint("Does NOT change your IP address")
                    BulletPoint("Does NOT decrypt your traffic")
                    BulletPoint("Only used to selectively block apps")
                    BulletPoint("Can be disabled at any time")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Trust Badge
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🤝", fontSize = 32.sp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            "Trust & Transparency",
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "We respect your privacy. Your data stays yours.",
                            color = AppColors.TextGray,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PrivacyPoint(emoji: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(text = emoji, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, color = AppColors.TextGray, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun BulletPoint(text: String) {
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text("•", color = AppColors.Green, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = AppColors.TextWhite, fontSize = 13.sp)
    }
}

// ============================================
// ⭐ Helper Components
// ============================================
@Composable
private fun RadioOption(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(
                    if (isSelected) AppColors.AccentBlue else Color.Transparent,
                    CircleShape
                )
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color.White, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(Color.Transparent, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = AppColors.TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LimitChipBig(label: String, modifier: Modifier = Modifier, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) AppColors.AccentBlue else AppColors.CardBackground)
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else AppColors.TextLightGray,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun GuideStep(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(AppColors.AccentBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AppColors.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(description, color = AppColors.TextGray, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun GuideDivider() {
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun CustomLimitInput(currentValue: Double, onValueChange: (Double) -> Unit) {
    var textValue by remember { mutableStateOf(currentValue.toString()) }
    OutlinedTextField(
        value = textValue,
        onValueChange = { newValue ->
            if (newValue.all { it.isDigit() || it == '.' }) {
                textValue = newValue
                newValue.toDoubleOrNull()?.let { onValueChange(it) }
            }
        },
        label = { Text("Limit in GB", color = AppColors.TextGray) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppColors.AccentBlue,
            unfocusedBorderColor = AppColors.TrackGray,
            focusedTextColor = AppColors.TextWhite,
            unfocusedTextColor = AppColors.TextWhite
        ),
        trailingIcon = { Icon(Icons.Default.Check, null, tint = AppColors.Green, modifier = Modifier.size(20.dp)) }
    )
}
