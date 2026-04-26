package com.example.usageguard.ui.apps

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.utils.PermissionUtils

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

    AnimatedVisibility(
        visible = saveMessage != null,
        enter = slideInVertically() + fadeIn(),
        exit = slideOutVertically() + fadeOut(),
        modifier = Modifier.fillMaxWidth()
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

    RefreshOnResume {
        viewModel.refreshPermissionAndData()
    }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.apps_title),
                color = AppColors.TextWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            if (blockedCount > 0) {
                Box(
                    modifier = Modifier
                        .background(AppColors.Red.copy(alpha = 0.2f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.blocked_count, blockedCount),
                        color = AppColors.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.apps_subtitle),
            color = AppColors.TextGray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        SearchBar(
            query = searchQuery,
            onQueryChange = { viewModel.onSearch(it) }
        )

        Spacer(modifier = Modifier.height(18.dp))

        TabRow(
            selectedTabIndex = AppsTab.entries.indexOf(selectedTab),
            containerColor = Color.Transparent,
            contentColor = AppColors.AccentBlue,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[AppsTab.entries.indexOf(selectedTab)]),
                    color = AppColors.AccentBlue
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
                            color = if (selectedTab == tab) AppColors.AccentBlue else AppColors.TextGray,
                            fontSize = 13.sp,
                            fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AppColors.AccentBlue, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = stringResource(R.string.loading_data), color = AppColors.TextGray, fontSize = 14.sp)
                }
            }
        } else if (!hasPermission) {
            UsagePermissionCard(onOpenSettings = { PermissionUtils.openUsageAccessSettings(context) })
        } else if (apps.isEmpty()) {
            EmptyAppsMessage()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(items = apps, key = { it.packageName }) { app ->
                    AppCard(
                        app = app,
                        onToggleBlock = { viewModel.toggleBlock(app.packageName) },
                        onSetLimit = { selectedAppForLimit = app }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun AppCard(app: AppItem, onToggleBlock: () -> Unit, onSetLimit: () -> Unit) {
    val usagePercent = if (app.customLimitGB > 0) (app.usageGB() / app.customLimitGB).toFloat().coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = if (app.isBlocked) AppColors.Red.copy(alpha = 0.15f) else AppColors.AccentBlue.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(packageName = app.packageName, modifier = Modifier.fillMaxSize(), cornerRadius = 12)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.name, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(text = "${app.formattedUsage()} · ${app.lastUsed}", color = AppColors.TextGray, fontSize = 12.sp)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (app.isBlocked) stringResource(R.string.app_blocked) else stringResource(R.string.app_allowed),
                        color = if (app.isBlocked) AppColors.Red else AppColors.Green,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = app.isBlocked,
                        onCheckedChange = { onToggleBlock() },
                        modifier = Modifier.height(24.dp),
                        colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Red)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(modifier = Modifier.fillMaxWidth().background(AppColors.Background, RoundedCornerShape(14.dp)).padding(12.dp)) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = stringResource(R.string.data_limit_label), color = AppColors.TextGray, fontSize = 12.sp)
                        if (app.hasCustomLimit && app.customLimitGB > 0) {
                            Text(
                                text = stringResource(R.string.usage_gauge_text, app.usageGB().format(2), app.customLimitGB.format(1)),
                                color = if (usagePercent >= 0.9f) AppColors.Red else AppColors.AccentBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(text = stringResource(R.string.no_limit_set), color = AppColors.TextGray, fontSize = 12.sp)
                        }
                    }

                    if (app.hasCustomLimit && app.customLimitGB > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50.dp)).background(AppColors.TrackGray)) {
                            Box(modifier = Modifier.fillMaxWidth(usagePercent).fillMaxHeight().background(if (usagePercent >= 0.9f) AppColors.Red else AppColors.AccentBlue))
                        }
                        if (usagePercent >= 0.9f) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = stringResource(R.string.limit_warning_text), color = AppColors.Red, fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSetLimit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (app.hasCustomLimit) AppColors.AccentBlue else AppColors.TrackGray)
                ) {
                    Text(
                        text = if (app.hasCustomLimit) stringResource(R.string.btn_edit_limit) else stringResource(R.string.btn_set_limit),
                        color = if (app.hasCustomLimit) Color.White else AppColors.TextGray,
                        fontSize = 12.sp
                    )
                }

                if (app.hasCustomLimit) {
                    Button(
                        onClick = { onSetLimit() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red.copy(alpha = 0.2f))
                    ) {
                        Text(text = stringResource(R.string.btn_remove), color = AppColors.Red, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SetLimitDialog(app: AppItem, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var limitText by remember { mutableStateOf(if (app.customLimitGB > 0) app.customLimitGB.toString() else "") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(text = stringResource(R.string.dialog_set_limit_title), color = AppColors.TextWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(text = stringResource(R.string.dialog_set_limit_for, app.name), color = AppColors.AccentBlue, fontSize = 14.sp)
            }
        },
        text = {
            Column {
                Text(text = stringResource(R.string.dialog_set_limit_desc), color = AppColors.TextGray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it; showError = false },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(stringResource(R.string.dialog_input_label)) },
                    placeholder = { Text(stringResource(R.string.dialog_input_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.AccentBlue)
                )
                if (showError) {
                    Text(text = stringResource(R.string.dialog_error_invalid), color = AppColors.Red, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = stringResource(R.string.dialog_quick_select), color = AppColors.TextGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.1, 0.5, 1.0, 2.0).forEach { value ->
                        QuickLimitChip(value = "${value}GB", isSelected = limitText == value.toString(), onClick = { limitText = value.toString() }, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val limit = limitText.toDoubleOrNull()
                if (limit != null && limit > 0) onConfirm(limit) else showError = true
            }, colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue)) {
                Text(stringResource(R.string.btn_save_limit), color = Color.White)
            }
        },
        dismissButton = {
            Row {
                if (app.hasCustomLimit) {
                    TextButton(onClick = { onConfirm(0.0) }) { Text(stringResource(R.string.btn_remove_limit), color = AppColors.Red) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel), color = AppColors.TextGray) }
            }
        }
    )
}

@Composable
private fun QuickLimitChip(value: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(10.dp)).background(if (isSelected) AppColors.AccentBlue else AppColors.TrackGray).clickable { onClick() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text = value, color = if (isSelected) Color.White else AppColors.TextGray, fontSize = 12.sp)
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().height(50.dp), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(14.dp)) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = AppColors.TextGray, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = AppColors.TextWhite, fontSize = 15.sp),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) Text(text = stringResource(R.string.search_placeholder), color = AppColors.TextGray, fontSize = 15.sp)
                    innerTextField()
                }
            )
        }
    }
}

@Composable
private fun UsagePermissionCard(onOpenSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "📊", fontSize = 48.sp)
            Text(text = stringResource(R.string.permission_required_title), color = AppColors.TextWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = stringResource(R.string.usage_access_needed_desc), color = AppColors.TextGray, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onOpenSettings, colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentBlue), modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.btn_open_settings), color = Color.White)
            }
        }
    }
}

@Composable
private fun EmptyAppsMessage() {
    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "📱", fontSize = 48.sp)
            Text(text = stringResource(R.string.empty_apps_title), color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = stringResource(R.string.empty_apps_desc), color = AppColors.TextGray, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RefreshOnResume(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) onResume() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

fun Double.format(decimals: Int): String = "%.${decimals}f".format(this)
