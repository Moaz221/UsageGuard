package com.example.usageguard.ui.networkpolicy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.data.model.NetworkPolicy
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.R
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun NetworkPolicyScreen(
    onBack: () -> Unit,
    viewModel: NetworkPolicyViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = AppColors.AccentGold
                )
            }
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    "Network Control",
                    color = AppColors.TextWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Set WiFi/Mobile rules per app",
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
            }
        }

        // ⭐⭐⭐ Smart Mode Banner
        if (state.smartModeEnabled) {
            SmartModeActiveBanner(
                onDisable = { viewModel.disableSmartMode() }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Stats - dim لو Smart Mode شغال
        Box(
            modifier = Modifier.alpha(if (state.smartModeEnabled) 0.4f else 1f)
        ) {
            StatsRow(stats = state.statsMap)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips - dim لو Smart Mode شغال
        Box(
            modifier = Modifier.alpha(if (state.smartModeEnabled) 0.4f else 1f)
        ) {
            FilterChips(
                selected = state.filterPolicy,
                onSelect = { viewModel.setFilter(it) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        Box(modifier = Modifier
            .padding(horizontal = 16.dp)
            .alpha(if (state.smartModeEnabled) 0.4f else 1f)
        ) {
            SearchBar(
                query = state.searchQuery,
                onQueryChange = { viewModel.setSearchQuery(it) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Apps List - dim لو Smart Mode شغال
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.AccentGold)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .alpha(if (state.smartModeEnabled) 0.5f else 1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.filteredApps, key = { it.packageName }) { app ->
                    AppPolicyRow(
                        app = app,
                        enabled = !state.smartModeEnabled, // ⭐ جديد
                        onPolicyChange = { viewModel.setPolicy(app.packageName, it) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// ⭐⭐⭐ Banner جديد
@Composable
private fun SmartModeActiveBanner(onDisable: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.ui.graphics.Color(0xFFFF9800).copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(UgRadius.card),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            androidx.compose.ui.graphics.Color(0xFFFF9800).copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            androidx.compose.ui.graphics.Color(0xFFFF9800).copy(alpha = 0.18f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color(0xFFFF9800),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.np_smart_active),
                        color = androidx.compose.ui.graphics.Color(0xFFFF9800),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.np_smart_paused),
                        color = AppColors.TextGray,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.np_smart_desc),
                color = AppColors.TextWhite.copy(alpha = 0.8f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(0xFFFF9800))
                    .clickable { onDisable() }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AppColors.Background,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.np_disable_smart),
                        color = AppColors.Background,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun StatsRow(stats: Map<NetworkPolicy, Int>) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(NetworkPolicy.entries.toList()) { policy ->
            val count = stats[policy] ?: 0
            Card(
                modifier = Modifier.width(110.dp),
                colors = CardDefaults.cardColors(
                    containerColor = policy.color.copy(alpha = 0.10f)
                ),
                shape = RoundedCornerShape(UgRadius.card)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = policy.icon,
                        contentDescription = null,
                        tint = policy.color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$count",
                        color = policy.color,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = policy.displayName,
                        color = AppColors.TextWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun FilterChips(
    selected: NetworkPolicy?,
    onSelect: (NetworkPolicy?) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                label = stringResource(R.string.np_all_apps),
                isSelected = selected == null,
                color = AppColors.AccentGold,
                onClick = { onSelect(null) }
            )
        }
        items(NetworkPolicy.entries.toList()) { policy ->
            FilterChip(
                label = policy.displayName,
                isSelected = selected == policy,
                color = policy.color,
                onClick = { onSelect(if (selected == policy) null else policy) }
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    isSelected: Boolean,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) color else AppColors.CardBackground)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) AppColors.Background else AppColors.TextGray,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.inner)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = AppColors.AccentGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                textStyle = TextStyle(color = AppColors.TextWhite, fontSize = 14.sp),
                singleLine = true,
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_placeholder), color = AppColors.TextGray, fontSize = 14.sp)
                    }
                    inner()
                }
            )
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun AppPolicyRow(
    app: AppPolicyItem,
    enabled: Boolean = true, // ⭐ جديد
    onPolicyChange: (NetworkPolicy) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (app.policy != NetworkPolicy.ALLOW_ALL)
                app.policy.color.copy(alpha = 0.08f)
            else AppColors.CardBackground
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { showDialog = true } // ⭐ enabled
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AppColors.Background, RoundedCornerShape(12.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    packageName = app.packageName,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 8
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    color = AppColors.TextWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = app.policy.icon,
                        contentDescription = null,
                        tint = app.policy.color,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = app.policy.displayName,
                        color = app.policy.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .background(
                        app.policy.color.copy(alpha = 0.15f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.btn_change),
                    color = app.policy.color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDialog && enabled) { // ⭐ enabled
        PolicyDialog(
            appName = app.name,
            currentPolicy = app.policy,
            onDismiss = { showDialog = false },
            onSelected = {
                onPolicyChange(it)
                showDialog = false
            }
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun PolicyDialog(
    appName: String,
    currentPolicy: NetworkPolicy,
    onDismiss: () -> Unit,
    onSelected: (NetworkPolicy) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.np_title),
                    color = AppColors.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = appName,
                    color = AppColors.AccentGold,
                    fontSize = 13.sp
                )
            }
        },
        text = {
            Column {
                NetworkPolicy.entries.forEach { policy ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (policy == currentPolicy)
                                    policy.color.copy(alpha = 0.15f)
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable { onSelected(policy) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    policy.color.copy(alpha = 0.15f),
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = policy.icon,
                                contentDescription = null,
                                tint = policy.color,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = policy.displayName,
                                color = AppColors.TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = policy.description,
                                color = AppColors.TextGray,
                                fontSize = 11.sp
                            )
                        }
                        if (policy == currentPolicy) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        policy.color,
                                        androidx.compose.foundation.shape.CircleShape
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = AppColors.AccentGold)
            }
        }
    )
}
