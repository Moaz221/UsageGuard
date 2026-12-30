package com.example.usageguard.ui.settings

import androidx.compose.material.icons.filled.Delete
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.ui.achievements.AchievementsScreen
import com.example.usageguard.ui.categories.CategoriesScreen
import com.example.usageguard.data.PreferenceManager
import com.example.usageguard.ui.export.ExportScreen
import com.example.usageguard.ui.history.BlockHistoryScreen
import com.example.usageguard.ui.permissions.PermissionScreen
import com.example.usageguard.ui.insights.InsightsScreen
import com.example.usageguard.ui.networkpolicy.NetworkPolicyScreen
import com.example.usageguard.ui.protected.ProtectedAppsScreen
import com.example.usageguard.ui.schedules.SchedulesScreen
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.utils.AppLocale
import com.example.usageguard.utils.PermissionUtils
import androidx.compose.ui.text.style.TextOverflow
import com.example.usageguard.ui.background.BackgroundUsageScreen

sealed class SettingsScreen(val titleRes: Int) {
    object Main : SettingsScreen(R.string.settings_title)
    object DataLimit : SettingsScreen(R.string.setting_data_limit)
    object BillingCycle : SettingsScreen(R.string.setting_billing_cycle)
    object AlertThreshold : SettingsScreen(R.string.setting_alert_threshold)
    object BlockMode : SettingsScreen(R.string.setting_block_mode)
    object GracePeriod : SettingsScreen(R.string.setting_grace_period)
    object Performance : SettingsScreen(R.string.setting_performance)
    object ProtectedApps : SettingsScreen(R.string.setting_protected_apps)
    object Categories : SettingsScreen(R.string.setting_categories)
    object NetworkPolicy : SettingsScreen(R.string.setting_network_control)
    object Schedules : SettingsScreen(R.string.setting_schedules)
    object Insights : SettingsScreen(R.string.setting_insights)
    object Achievements : SettingsScreen(R.string.setting_achievements)
    object Export : SettingsScreen(R.string.setting_export)
    object UserGuide : SettingsScreen(R.string.setting_guide_privacy)
    object History : SettingsScreen(R.string.history_title)
    object Permissions : SettingsScreen(R.string.settings_review_permissions)
    object RerunIntro : SettingsScreen(R.string.settings_rerun_onboarding)
    object ResetTour : SettingsScreen(R.string.settings_tour_reset)
    object Language : SettingsScreen(R.string.lang_title)
    object BackgroundUsage : SettingsScreen(R.string.setting_background_usage)
    object Feedback : SettingsScreen(R.string.setting_feedback)
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    previewState: SettingsState? = null
) {
    val vmState by viewModel.state.collectAsState()
    val state = previewState ?: vmState
    var currentScreen by remember { mutableStateOf<SettingsScreen>(SettingsScreen.Main) }
    var searchQuery by remember { mutableStateOf("") }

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
            onItemClick = { currentScreen = it },
            viewModel = viewModel
        )
    }

    AnimatedVisibility(
        visible = currentScreen != SettingsScreen.Main,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
    ) {
        when (currentScreen) {
            SettingsScreen.DataLimit -> DataLimitDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.BillingCycle -> BillingCycleDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.AlertThreshold -> AlertThresholdDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.BlockMode -> BlockModeDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.GracePeriod -> GracePeriodDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.Performance -> PerformanceDetailScreen(state, { currentScreen = SettingsScreen.Main }, viewModel)
            SettingsScreen.ProtectedApps -> ProtectedAppsScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Categories -> CategoriesScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.NetworkPolicy -> NetworkPolicyScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Schedules -> SchedulesScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Insights -> InsightsScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Achievements -> AchievementsScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Export -> ExportScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.UserGuide -> UserGuideScreen { currentScreen = SettingsScreen.Main }
            SettingsScreen.History -> BlockHistoryScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Permissions -> PermissionScreen(onAllGranted = { currentScreen = SettingsScreen.Main })
            SettingsScreen.RerunIntro -> RerunIntroEffect(onDone = { currentScreen = SettingsScreen.Main })
            SettingsScreen.ResetTour -> ResetTourEffect(onDone = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Language -> LanguageScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.BackgroundUsage -> BackgroundUsageScreen(onBack = { currentScreen = SettingsScreen.Main })
            SettingsScreen.Feedback -> com.example.usageguard.ui.feedback.FeedbackScreen(onBack = { currentScreen = SettingsScreen.Main })
            else -> {}
        }
    }
}

@Composable
private fun SettingsMainScreen(
    state: SettingsState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onItemClick: (SettingsScreen) -> Unit,
    viewModel: SettingsViewModel
) {
    val periodName = when(state.limitPeriod) {
        LimitPeriod.DAILY -> stringResource(R.string.period_daily)
        LimitPeriod.WEEKLY -> stringResource(R.string.period_weekly)
        LimitPeriod.MONTHLY -> stringResource(R.string.period_monthly)
    }

    val blockName = when(state.blockMode) {
        BlockMode.TOP_3 -> stringResource(R.string.mode_top_3)
        BlockMode.VIDEO_ONLY -> stringResource(R.string.mode_video_only)
        BlockMode.ALL_LIMITED -> stringResource(R.string.mode_all_limited)
    }

    // قبل ما القيمة توصل من الستور مانعرضش default مضلّل
    val cycleSummary = if (!state.isLoaded) "…" else
        stringResource(R.string.settings_cycle_summary, periodName, java.lang.String.format(java.util.Locale.US, "%d", state.billingCycleStartDay))
    val graceSummary = if (state.gracePeriodEnabled) {
        stringResource(R.string.settings_seconds, state.gracePeriodSeconds)
    } else {
        stringResource(R.string.settings_off)
    }
    val perfSummary = stringResource(R.string.settings_perf_summary, state.activeMonitorIntervalSeconds)

    val allItems = remember(state, periodName, blockName, cycleSummary, graceSummary, perfSummary) {
        listOf(
            SettingsListItem(titleRes = R.string.setting_data_limit, subtitleString = String.format(java.util.Locale.US, "\u2066%.1f GB\u2069", state.dataLimitGB), icon = Icons.Default.DataUsage, screen = SettingsScreen.DataLimit),
            SettingsListItem(titleRes = R.string.setting_billing_cycle, subtitleString = cycleSummary, icon = Icons.Default.CalendarToday, screen = SettingsScreen.BillingCycle),
            SettingsListItem(titleRes = R.string.setting_alert_threshold, subtitleString = "${(state.alertThresholdPercent * 100).toInt()}%", icon = Icons.Default.NotificationsActive, screen = SettingsScreen.AlertThreshold),
            SettingsListItem(titleRes = R.string.setting_block_mode, subtitleString = blockName, icon = Icons.Default.Block, screen = SettingsScreen.BlockMode),
            SettingsListItem(titleRes = R.string.setting_protected_apps, subtitleRes = R.string.setting_protected_apps_desc, icon = Icons.Default.VerifiedUser, screen = SettingsScreen.ProtectedApps),
            SettingsListItem(titleRes = R.string.setting_categories, subtitleRes = R.string.setting_categories_desc, icon = Icons.Default.Category, screen = SettingsScreen.Categories),
            SettingsListItem(titleRes = R.string.setting_network_control, subtitleRes = R.string.setting_network_control_desc, icon = Icons.Default.Wifi, screen = SettingsScreen.NetworkPolicy),
            SettingsListItem(titleRes = R.string.setting_schedules, subtitleRes = R.string.setting_schedules_desc, icon = Icons.Default.Schedule, screen = SettingsScreen.Schedules),
            SettingsListItem(titleRes = R.string.setting_insights, subtitleRes = R.string.setting_insights_desc, icon = Icons.Default.AutoAwesome, screen = SettingsScreen.Insights),
            SettingsListItem(titleRes = R.string.setting_achievements, subtitleRes = R.string.setting_achievements_desc, icon = Icons.Default.EmojiEvents, screen = SettingsScreen.Achievements),
            SettingsListItem(titleRes = R.string.setting_export, subtitleRes = R.string.setting_export_desc, icon = Icons.Default.IosShare, screen = SettingsScreen.Export),
            SettingsListItem(titleRes = R.string.setting_grace_period, subtitleString = graceSummary, icon = Icons.Default.Timer, screen = SettingsScreen.GracePeriod),
            SettingsListItem(titleRes = R.string.setting_performance, subtitleString = perfSummary, icon = Icons.Default.Speed, screen = SettingsScreen.Performance),
            SettingsListItem(titleRes = R.string.settings_review_permissions, subtitleRes = R.string.settings_review_permissions_desc, icon = Icons.Default.VerifiedUser, screen = SettingsScreen.Permissions),
            SettingsListItem(titleRes = R.string.setting_background_usage, subtitleRes = R.string.setting_background_usage_desc, icon = Icons.Default.CloudDownload, screen = SettingsScreen.BackgroundUsage),
            SettingsListItem(titleRes = R.string.setting_feedback, subtitleRes = R.string.setting_feedback_desc, icon = Icons.Default.Feedback, screen = SettingsScreen.Feedback),
            SettingsListItem(titleRes = R.string.settings_history, subtitleRes = R.string.settings_history_desc, icon = Icons.Default.History, screen = SettingsScreen.History),
            SettingsListItem(titleRes = R.string.setting_guide_privacy, subtitleRes = R.string.setting_guide_privacy_desc, icon = Icons.AutoMirrored.Filled.MenuBook, screen = SettingsScreen.UserGuide),
            SettingsListItem(titleRes = R.string.lang_title, subtitleRes = R.string.lang_subtitle, icon = Icons.Default.Language, screen = SettingsScreen.Language),
            SettingsListItem(titleRes = R.string.settings_rerun_onboarding, subtitleRes = R.string.settings_rerun_onboarding_desc, icon = Icons.Default.Replay, screen = SettingsScreen.RerunIntro),
            SettingsListItem(titleRes = R.string.settings_tour_reset, subtitleRes = R.string.settings_tour_reset_desc, icon = Icons.Default.Info, screen = SettingsScreen.ResetTour)
        )
    }

    val filteredItems = if (searchQuery.isBlank()) allItems
    else allItems.filter {
        val title = it.titleRes?.let { id -> stringResource(id) } ?: it.titleString
        val subtitle = it.subtitleRes?.let { id -> stringResource(id) } ?: it.subtitleString
        title.contains(searchQuery, ignoreCase = true) ||
                subtitle.contains(searchQuery, ignoreCase = true)
    }

    val context = LocalContext.current
    val hasUsagePermission = remember { PermissionUtils.hasUsageAccessPermission(context) }
    var showSmartModeInfo by remember { mutableStateOf(false) }

    if (showSmartModeInfo) {
        AlertDialog(
            onDismissRequest = { showSmartModeInfo = false },
            title = { Text(stringResource(R.string.smart_mode_info_title), color = AppColors.AccentGold, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.smart_mode_info_desc), color = AppColors.TextWhite, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { showSmartModeInfo = false }) {
                    Text(stringResource(R.string.btn_got_it), color = AppColors.AccentGold, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = AppColors.CardBackground,
            shape = RoundedCornerShape(UgRadius.card)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(46.dp))
        Text(
            text = stringResource(R.string.settings_title),
            color = AppColors.TextWhite,
            fontSize = 32.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(text = stringResource(R.string.settings_subtitle), color = AppColors.TextGray, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(20.dp))

        if (state.smartModeEnabled && !hasUsagePermission) {
            SmartModePermissionWarning(onClick = { PermissionUtils.openUsageAccessSettings(context) })
            Spacer(modifier = Modifier.height(16.dp))
        }

        SearchBar(query = searchQuery, onQueryChange = onSearchChange)
        Spacer(modifier = Modifier.height(24.dp))

        SectionHeader(stringResource(R.string.section_quick_toggles))
        QuickTogglesCard(
            dataShieldAuto = state.dataShieldEnabled,
            onDataShieldChange = { viewModel.toggleDataShield(it) },
            autoBlockEnabled = state.autoBlockEnabled,
            blockOnlyOnMobile = state.blockOnlyOnMobileData,
            mobileDataWarning = state.mobileDataWarningEnabled,
            smartModeEnabled = state.smartModeEnabled,
            onAutoBlockChange = { viewModel.toggleAutoBlock(it) },
            onMobileBlockChange = { viewModel.toggleBlockOnlyOnMobileData(it) },
            onWarningChange = { viewModel.toggleMobileDataWarning(it) },
            onSmartModeChange = { viewModel.toggleSmartMode(it) },
            onSmartModeInfoClick = { showSmartModeInfo = true }
        )

        Spacer(modifier = Modifier.height(20.dp))
        SectionHeader(stringResource(R.string.section_configuration))
        SettingsListCard(items = filteredItems, onItemClick = onItemClick)

        Spacer(modifier = Modifier.height(28.dp))
        DeveloperCredit()
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(50.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = AppColors.TextWhite, fontSize = 15.sp),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) Text(stringResource(R.string.settings_search_placeholder), color = AppColors.TextGray, fontSize = 15.sp)
                    innerTextField()
                }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(text = title, color = AppColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
}

@Composable
private fun QuickTogglesCard(
    dataShieldAuto: Boolean,
    onDataShieldChange: (Boolean) -> Unit,
    autoBlockEnabled: Boolean,
    blockOnlyOnMobile: Boolean,
    mobileDataWarning: Boolean,
    smartModeEnabled: Boolean,
    onAutoBlockChange: (Boolean) -> Unit,
    onMobileBlockChange: (Boolean) -> Unit,
    onWarningChange: (Boolean) -> Unit,
    onSmartModeChange: (Boolean) -> Unit,
    onSmartModeInfoClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column {
            ToggleRow(
                icon = Icons.Default.Security,
                title = stringResource(R.string.data_shield),
                isChecked = dataShieldAuto,
                onChange = onDataShieldChange,
                description = stringResource(R.string.data_shield_auto_desc)
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow(Icons.Default.Shield, stringResource(R.string.auto_block_title), autoBlockEnabled, onAutoBlockChange)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow(
                icon = Icons.Default.AutoAwesome, 
                title = stringResource(R.string.toggle_smart_mode), 
                isChecked = smartModeEnabled, 
                onChange = onSmartModeChange,
                onInfoClick = onSmartModeInfoClick
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow(Icons.Default.PhoneAndroid, stringResource(R.string.toggle_block_mobile_only), blockOnlyOnMobile, onMobileBlockChange)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            ToggleRow(Icons.Default.SignalCellularAlt, stringResource(R.string.toggle_mobile_warning), mobileDataWarning, onWarningChange)
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    onInfoClick: (() -> Unit)? = null,
    description: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(32.dp).background(AppColors.AccentGold.copy(alpha = 0.12f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, color = AppColors.TextWhite, fontSize = 15.sp)
                if (onInfoClick != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "معلومات",
                        tint = AppColors.AccentGold.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(17.dp)
                            .clickable { onInfoClick() }
                    )
                }
            }
            if (description != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    color = AppColors.TextGray,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
        
        Switch(checked = isChecked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppColors.AccentGold, uncheckedThumbColor = Color.White, uncheckedTrackColor = AppColors.TrackGray))
    }
}

data class SettingsListItem(
    val titleRes: Int? = null,
    val titleString: String = "",
    val subtitleRes: Int? = null,
    val subtitleString: String = "",
    val icon: ImageVector,
    val screen: SettingsScreen
)

@Composable
private fun SettingsListCard(items: List<SettingsListItem>, onItemClick: (SettingsScreen) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column {
            items.forEachIndexed { index, item ->
                SettingsListItemRow(item = item, onClick = { onItemClick(item.screen) })
                if (index < items.size - 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
            }
        }
    }
}

@Composable
private fun SettingsListItemRow(item: SettingsListItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(36.dp).background(AppColors.AccentGold.copy(alpha = 0.12f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(imageVector = item.icon, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            val title = item.titleRes?.let { stringResource(it) } ?: item.titleString
            val subtitle = item.subtitleRes?.let { stringResource(it) } ?: item.subtitleString
            Text(
                text = title, color = AppColors.TextWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle, color = AppColors.TextGray, fontSize = 12.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AppColors.AccentGold.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DetailTopBar(title: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = AppColors.AccentGold) }
        Text(text = title, color = AppColors.TextWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun DataLimitDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    var showCustomInput by remember { mutableStateOf(state.selectedLimitOption == LimitOption.CUSTOM) }
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.setting_data_limit), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.limit_package_desc), color = AppColors.TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.AccentGold.copy(alpha = 0.12f)), shape = RoundedCornerShape(UgRadius.card)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.DataUsage, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(32.dp))
                    Text(text = stringResource(R.string.limit_current_val, state.dataLimitGB), color = AppColors.AccentGold, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
                    Text(text = stringResource(R.string.limit_current_label), color = AppColors.TextGray, fontSize = 13.sp)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(stringResource(R.string.presets_label), color = AppColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LimitChipBig("1 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_1) { viewModel.selectLimitOption(LimitOption.GB_1); showCustomInput = false }
                LimitChipBig("2 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_2) { viewModel.selectLimitOption(LimitOption.GB_2); showCustomInput = false }
                LimitChipBig("5 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_5) { viewModel.selectLimitOption(LimitOption.GB_5); showCustomInput = false }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LimitChipBig("10 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_10) { viewModel.selectLimitOption(LimitOption.GB_10); showCustomInput = false }
                LimitChipBig(stringResource(R.string.limit_set_custom), Modifier.weight(2f), state.selectedLimitOption == LimitOption.CUSTOM) { viewModel.selectLimitOption(LimitOption.CUSTOM); showCustomInput = true }
            }
            if (showCustomInput) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(stringResource(R.string.custom_value_label), color = AppColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                CustomLimitInput(state.dataLimitGB) { viewModel.setCustomLimit(it) }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun BillingCycleDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.setting_billing_cycle), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.billing_cycle_desc), color = AppColors.TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
                Column {
                    LimitPeriod.entries.forEach { period ->
                        val title = when(period) {
                            LimitPeriod.DAILY -> stringResource(R.string.period_daily)
                            LimitPeriod.WEEKLY -> stringResource(R.string.period_weekly)
                            LimitPeriod.MONTHLY -> stringResource(R.string.period_monthly)
                        }
                        val subtitle = when (period) {
                            LimitPeriod.DAILY -> stringResource(R.string.resets_daily)
                            LimitPeriod.WEEKLY -> stringResource(R.string.resets_weekly)
                            LimitPeriod.MONTHLY -> stringResource(R.string.resets_monthly, state.billingCycleStartDay)
                        }
                        RadioOption(title = title, subtitle = subtitle, isSelected = state.limitPeriod == period, onClick = { viewModel.setLimitPeriod(period) })
                        if (period != LimitPeriod.entries.last()) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
                    }
                }
            }
            if (state.limitPeriod == LimitPeriod.MONTHLY) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(stringResource(R.string.start_day), color = AppColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { if (state.billingCycleStartDay > 1) viewModel.setBillingCycleStartDay(state.billingCycleStartDay - 1) }) { Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "يوم أقل", tint = AppColors.AccentGold, modifier = Modifier.size(28.dp)) }
                        Text(text = stringResource(R.string.day_val, state.billingCycleStartDay), color = AppColors.TextWhite, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { if (state.billingCycleStartDay < 31) viewModel.setBillingCycleStartDay(state.billingCycleStartDay + 1) }) { Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "يوم أكثر", tint = AppColors.AccentGold, modifier = Modifier.size(28.dp)) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun AlertThresholdDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.setting_alert_threshold), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(32.dp))
                        Text(text = "${(state.alertThresholdPercent * 100).toInt()}%", color = AppColors.AccentGold, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(text = stringResource(R.string.threshold_alert_text), color = AppColors.TextGray, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Slider(value = state.alertThresholdPercent.toFloat(), onValueChange = { viewModel.setAlertThreshold(it.toDouble()) }, valueRange = 0.5f..0.95f, steps = 8, colors = SliderDefaults.colors(thumbColor = AppColors.AccentGold, activeTrackColor = AppColors.AccentGold, inactiveTrackColor = AppColors.TrackGray))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("50%", color = AppColors.TextGray, fontSize = 12.sp); Text("95%", color = AppColors.TextGray, fontSize = 12.sp) }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun BlockModeDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.setting_block_mode), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.block_mode_selection), color = AppColors.TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
                Column {
                    BlockMode.entries.forEachIndexed { index, mode ->
                        val title = when(mode) {
                            BlockMode.TOP_3 -> stringResource(R.string.mode_top_3)
                            BlockMode.VIDEO_ONLY -> stringResource(R.string.mode_video_only)
                            BlockMode.ALL_LIMITED -> stringResource(R.string.mode_all_limited)
                        }
                        val subtitle = title // In original it was duplicated
                        RadioOption(title = title, subtitle = subtitle, isSelected = state.blockMode == mode, onClick = { viewModel.setBlockMode(mode) })
                        if (index < BlockMode.entries.size - 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = AppColors.TrackGray)
                    }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun GracePeriodDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.grace_period_title), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.grace_period_desc), color = AppColors.TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
                ToggleRow(Icons.Default.Timer, stringResource(R.string.grace_period_enable), state.gracePeriodEnabled, { viewModel.toggleGracePeriod(it) })
            }
            if (state.gracePeriodEnabled) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(stringResource(R.string.duration_label), color = AppColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(10, 30, 60).forEach { sec -> LimitChipBig(stringResource(R.string.unit_seconds_short, sec), Modifier.weight(1f), state.gracePeriodSeconds == sec) { viewModel.setGracePeriodSeconds(sec) } }
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PerformanceDetailScreen(state: SettingsState, onBack: () -> Unit, viewModel: SettingsViewModel) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Background).verticalScroll(rememberScrollState())) {
        DetailTopBar(stringResource(R.string.setting_performance), onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.performance_desc), color = AppColors.TextGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            IntervalCard(stringResource(R.string.active_monitor), stringResource(R.string.active_monitor_desc), Icons.Default.Visibility, state.activeMonitorIntervalSeconds, listOf(15, 30, 60, 120)) { viewModel.setActiveMonitorInterval(it) }
            Spacer(modifier = Modifier.height(20.dp))
            IntervalCard(stringResource(R.string.bg_monitor), stringResource(R.string.bg_monitor_desc), Icons.Default.VisibilityOff, state.backgroundMonitorIntervalSeconds, listOf(15, 30, 60, 120)) { viewModel.setBackgroundMonitorInterval(it) }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun IntervalCard(title: String, description: String, icon: ImageVector, value: Int, options: List<Int>, onChange: (Int) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(UgRadius.card)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text(description, color = AppColors.TextGray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { sec -> LimitChipBig(stringResource(R.string.unit_seconds_short, sec), Modifier.weight(1f), value == sec) { onChange(sec) } } }
        }
    }
}

@Composable
private fun UserGuideScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        DetailTopBar(stringResource(R.string.privacy_security_title), onBack)
        
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            
            PrivacyHeroCard()
            
            Spacer(modifier = Modifier.height(28.dp))
            
            PrivacySectionHeader(stringResource(R.string.what_we_access), stringResource(R.string.full_transparency))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    PrivacyItem(
                        icon = Icons.Default.DataUsage,
                        iconColor = Color(0xFF34C759),
                        title = stringResource(R.string.usage_stats_title),
                        description = stringResource(R.string.usage_stats_desc)
                    )
                    PrivacyDivider()
                    PrivacyItem(
                        icon = Icons.Default.Apps,
                        iconColor = UgColors.Gold,
                        title = stringResource(R.string.installed_apps_title),
                        description = stringResource(R.string.installed_apps_desc)
                    )
                    PrivacyDivider()
                    PrivacyItem(
                        icon = Icons.Default.NetworkCheck,
                        iconColor = UgColors.Gold,
                        title = stringResource(R.string.network_type_title),
                        description = stringResource(R.string.network_type_desc)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrivacySectionHeader(stringResource(R.string.what_we_never_do), stringResource(R.string.privacy_protected))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF34C759).copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(UgRadius.card),
                border = BorderStroke(1.dp, Color(0xFF34C759).copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    NeverDoItem(stringResource(R.string.never_read_messages))
                    NeverDoItem(stringResource(R.string.never_collect_location))
                    NeverDoItem(stringResource(R.string.never_send_data))
                    NeverDoItem(stringResource(R.string.never_share_data))
                    NeverDoItem(stringResource(R.string.never_track_websites))
                    NeverDoItem(stringResource(R.string.never_see_traffic))
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrivacySectionHeader(stringResource(R.string.about_vpn), stringResource(R.string.why_how_vpn))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.AccentGold.copy(alpha = 0.08f)
                ),
                shape = RoundedCornerShape(UgRadius.card),
                border = BorderStroke(1.dp, AppColors.AccentGold.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    AppColors.AccentGold.copy(alpha = 0.15f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = AppColors.AccentGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                stringResource(R.string.local_vpn_title),
                                color = AppColors.TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                stringResource(R.string.stays_on_device),
                                color = Color(0xFF34C759),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        stringResource(R.string.what_this_means),
                        color = AppColors.TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.vpn_explanation),
                        color = AppColors.TextGray,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    VpnComparisonRow(label = stringResource(R.string.vpn_cmp_routes), traditional = false, ours = false)
                    VpnComparisonRow(label = stringResource(R.string.vpn_cmp_encrypts), traditional = true, ours = false)
                    VpnComparisonRow(label = stringResource(R.string.vpn_cmp_hides_ip), traditional = true, ours = false)
                    VpnComparisonRow(label = stringResource(R.string.vpn_cmp_blocks_apps), traditional = false, ours = true)
                    VpnComparisonRow(label = stringResource(R.string.vpn_cmp_offline), traditional = false, ours = true)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrivacySectionHeader(stringResource(R.string.permissions_we_use), stringResource(R.string.why_needed))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    PermissionDetail(
                        icon = Icons.Default.Visibility,
                        name = "Usage Access",
                        purpose = stringResource(R.string.usage_access_purpose),
                        scope = stringResource(R.string.usage_access_scope)
                    )
                    PrivacyDivider()
                    PermissionDetail(
                        icon = Icons.Default.VpnKey,
                        name = "VPN Service",
                        purpose = stringResource(R.string.vpn_purpose),
                        scope = stringResource(R.string.vpn_scope)
                    )
                    PrivacyDivider()
                    PermissionDetail(
                        icon = Icons.Default.Notifications,
                        name = "Notifications",
                        purpose = stringResource(R.string.notif_purpose),
                        scope = stringResource(R.string.notif_scope)
                    )
                    PrivacyDivider()
                    PermissionDetail(
                        icon = Icons.Default.BatteryFull,
                        name = "Battery Optimization",
                        purpose = stringResource(R.string.battery_purpose),
                        scope = stringResource(R.string.battery_scope)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrivacySectionHeader(stringResource(R.string.where_data_lives), stringResource(R.string.stored_locally))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    DataLocationItem(
                        icon = Icons.Default.PhoneAndroid,
                        title = stringResource(R.string.on_device_only),
                        description = stringResource(R.string.on_device_desc)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    DataLocationItem(
                        icon = Icons.Default.Block,
                        title = stringResource(R.string.no_cloud_title),
                        description = stringResource(R.string.no_cloud_desc)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    DataLocationItem(
                        icon = Icons.Default.Delete,
                        title = stringResource(R.string.uninstall_gone),
                        description = stringResource(R.string.uninstall_desc)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            PrivacySectionHeader(stringResource(R.string.how_to_use), stringResource(R.string.quick_start_guide))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    GuideStep("1", stringResource(R.string.guide_step_1), stringResource(R.string.guide_step_1_short))
                    GuideStep("2", stringResource(R.string.guide_step_2), stringResource(R.string.guide_step_2_short))
                    GuideStep("3", stringResource(R.string.guide_step_3), stringResource(R.string.guide_step_3_short))
                    GuideStep("4", stringResource(R.string.guide_step_4), stringResource(R.string.guide_step_4_short))
                }
            }
            
            Spacer(modifier = Modifier.height(28.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.AccentGold.copy(alpha = 0.05f)
                ),
                shape = RoundedCornerShape(UgRadius.card),
                border = BorderStroke(1.dp, AppColors.AccentGold.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.privacy_footer_title),
                        color = AppColors.TextWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.privacy_footer_desc),
                        color = AppColors.TextGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun PrivacyHeroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.AccentGold.copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            AppColors.AccentGold.copy(alpha = 0.15f),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        stringResource(R.string.privacy_hero_title),
                        color = AppColors.TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF34C759), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.privacy_hero_badge),
                            color = Color(0xFF34C759),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                stringResource(R.string.privacy_hero_desc),
                color = AppColors.TextGray,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun PrivacySectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = title,
            color = AppColors.AccentGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Text(
            text = subtitle,
            color = AppColors.TextGray,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun PrivacyItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    description: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AppColors.TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = AppColors.TextGray,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun PrivacyDivider() {
    HorizontalDivider(
        color = AppColors.TextGray.copy(alpha = 0.1f),
        thickness = 0.5.dp,
        modifier = Modifier.padding(vertical = 14.dp)
    )
}

@Composable
private fun NeverDoItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(Color(0xFF34C759).copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF34C759),
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = AppColors.TextWhite,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun VpnComparisonRow(
    label: String,
    traditional: Boolean,
    ours: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = AppColors.TextGray,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier.width(70.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (traditional) "Yes" else "No",
                color = if (traditional) Color(0xFFF59E0B) else AppColors.TextGray.copy(alpha = 0.5f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier.width(70.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (ours) "Yes" else "No",
                color = if (ours) Color(0xFF34C759) else AppColors.TextGray.copy(alpha = 0.5f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PermissionDetail(
    icon: ImageVector,
    name: String,
    purpose: String,
    scope: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.AccentGold,
            modifier = Modifier
                .size(24.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = AppColors.TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = purpose,
                color = AppColors.TextGray,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF34C759), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = scope,
                    color = Color(0xFF34C759),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DataLocationItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Row(verticalAlignment = Alignment.Top) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.AccentGold,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AppColors.TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = AppColors.TextGray,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun GuideStep(number: String, title: String, description: String) {
    Row(modifier = Modifier.padding(vertical = 8.dp)) {
        Box(modifier = Modifier.size(28.dp).background(AppColors.AccentGold, CircleShape), contentAlignment = Alignment.Center) { Text(number, color = AppColors.Background, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = AppColors.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(description, color = AppColors.TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RadioOption(title: String, subtitle: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = isSelected, onClick = onClick, colors = RadioButtonDefaults.colors(selectedColor = AppColors.AccentGold, unselectedColor = AppColors.TrackGray))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = title, color = AppColors.TextWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = AppColors.TextGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LimitChipBig(label: String, modifier: Modifier = Modifier, isSelected: Boolean, onClick: () -> Unit) {
    Box(modifier = modifier.clip(RoundedCornerShape(14.dp)).background(if (isSelected) AppColors.AccentGold else AppColors.CardBackground).clickable { onClick() }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text = label, color = if (isSelected) AppColors.Background else AppColors.TextLightGray, fontSize = 14.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CustomLimitInput(currentValue: Double, onValueChange: (Double) -> Unit) {
    var textValue by remember { mutableStateOf(currentValue.toString()) }
    OutlinedTextField(value = textValue, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) { textValue = it; it.toDoubleOrNull()?.let(onValueChange) } }, label = { Text(stringResource(R.string.limit_input_label), color = AppColors.TextGray) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(UgRadius.card), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.AccentGold, unfocusedBorderColor = AppColors.TrackGray, focusedTextColor = AppColors.TextWhite, unfocusedTextColor = AppColors.TextWhite))
}

@Composable
private fun SmartModePermissionWarning(onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }, colors = CardDefaults.cardColors(containerColor = AppColors.Orange.copy(alpha = 0.10f)), shape = RoundedCornerShape(UgRadius.card)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = AppColors.Orange)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(stringResource(R.string.smart_mode_warning), color = AppColors.Orange, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.smart_mode_grant), color = AppColors.TextWhite.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
    }
}

/** «اعرض التلميحات تاني»: نشيل علامة المشاهدة من كل الشاشات */
@Composable
private fun ResetTourEffect(onDone: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        com.example.usageguard.ui.tour.TourPrefs(context).resetAll()
        val toast = android.widget.Toast.makeText(
            context,
            context.getString(R.string.settings_tour_reset_done),
            android.widget.Toast.LENGTH_SHORT
        )
        toast.setGravity(android.view.Gravity.BOTTOM, 0, 220)   // فوق الـbottom nav
        toast.show()
        onDone()
        (context as? android.app.Activity)?.recreate()
    }
}

@Composable
private fun RerunIntroEffect(onDone: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        PreferenceManager(context).resetIntro()
        onDone()
        // إعادة بناء الشاشة عشان التطبيق يقرأ الفلاج من جديد ويفتح الترحيب فعلاً
        (context as? android.app.Activity)?.recreate()
    }
}

@Composable
private fun LanguageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(AppLocale.current(context)) }

    val options = listOf(
        AppLocale.SYSTEM to stringResource(R.string.lang_system),
        AppLocale.ARABIC to stringResource(R.string.lang_arabic),
        AppLocale.ENGLISH to stringResource(R.string.lang_english)
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = stringResource(R.string.lang_subtitle),
            color = AppColors.TextGray,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        options.forEach { (value, label) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable {
                        AppLocale.set(context, value)
                        selected = value
                        // ⭐ إشعارات قديمة بلغة تانية تتشال، والقنوات تتجدد باللغة الجديدة
                        runCatching { com.example.usageguard.utils.NotificationHelper(context).cancelAllNotifications() }
                        runCatching { com.example.usageguard.utils.SmartNotificationHelper(context) }
                        (context as? android.app.Activity)?.recreate()
                    },
                colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        color = AppColors.TextWhite,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected == value) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = AppColors.AccentGold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.btn_cancel), color = AppColors.TextGray)
        }
    }
}

/**
 * «عن المطور»: اسم ميزو كلينك يفتح البورتفوليو في المتصفح.
 * لو مفيش متصفح أو الـintent فشل، بنعرض رسالة بدل ما التطبيق يقع.
 */
@Composable
fun DeveloperCredit() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val portfolioUrl = "https://moaz221.github.io/portfolio/"

    fun openPortfolio() {
        try {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(portfolioUrl)
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.about_no_browser),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(UgRadius.card))
            .clickable { openPortfolio() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Code,
                contentDescription = null,
                tint = AppColors.AccentGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.about_made_by),
                color = AppColors.AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
