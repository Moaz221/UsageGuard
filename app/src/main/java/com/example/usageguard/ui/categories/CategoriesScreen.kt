package com.example.usageguard.ui.categories

import com.example.usageguard.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.theme.AppColors
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    viewModel: CategoriesViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasUsageAccess = com.example.usageguard.utils.PermissionUtils.hasUsageAccessPermission(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        CategoriesTopBar(onBack = onBack)

        if (!hasUsageAccess) {
            com.example.usageguard.ui.components.UsageAccessNotice(
                onOpenSettings = {
                    com.example.usageguard.utils.PermissionUtils.openUsageAccessSettings(context)
                }
            )
        }

        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.AccentGold)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // ─── Total Summary ───
                item {
                    TotalSummaryCard(
                        totalGB = state.totalUsageBytes / (1024.0 * 1024.0 * 1024.0),
                        categoriesCount = state.categoryGroups.size
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // ─── Categories List ───
                items(
                    items = state.categoryGroups,
                    key = { it.category.name }
                ) { group ->
                    CategoryGroupCard(
                        group = group,
                        isExpanded = state.expandedCategory == group.category,
                        totalUsageBytes = state.totalUsageBytes,
                        onToggle = { viewModel.toggleExpanded(group.category) },
                        onAppCategoryChange = { pkg, newCat ->
                            viewModel.changeAppCategory(pkg, newCat)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// Top Bar
// ─────────────────────────────────────────────
@Composable
private fun CategoriesTopBar(onBack: () -> Unit) {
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
                text = stringResource(R.string.cat_title),
                color = AppColors.TextWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.cat_subtitle),
                color = AppColors.TextGray,
                fontSize = 12.sp
            )
        }
    }
}

// ─────────────────────────────────────────────
// Total Summary
// ─────────────────────────────────────────────
@Composable
private fun TotalSummaryCard(totalGB: Double, categoriesCount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.AccentGold.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cat_total),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.2f", totalGB),
                        color = AppColors.AccentGold,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "GB",
                        color = AppColors.AccentGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$categoriesCount",
                    color = AppColors.TextWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.cat_categories),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Category Group Card
// ─────────────────────────────────────────────
@Composable
private fun CategoryGroupCard(
    group: CategoryGroup,
    isExpanded: Boolean,
    totalUsageBytes: Long,
    onToggle: () -> Unit,
    onAppCategoryChange: (String, AppCategory) -> Unit
) {
    val percentage = if (totalUsageBytes > 0) {
        (group.totalUsageBytes.toFloat() / totalUsageBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(300)),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icon Box
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = group.category.color.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(UgRadius.card)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = group.category.icon,
                        contentDescription = null,
                        tint = group.category.color,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Title & Stats
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = group.category.displayName,
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    AppColors.Background,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${group.apps.size}",
                                color = AppColors.TextGray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatBytes(group.totalUsageBytes),
                        color = group.category.color,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Percentage
                Text(
                    text = "${(percentage * 100).toInt()}%",
                    color = AppColors.TextGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Expand Icon
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess
                    else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppColors.TextGray,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { percentage },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .padding(horizontal = 16.dp),
                color = group.category.color,
                trackColor = AppColors.TrackGray
            )

            // Expanded Apps List
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = AppColors.TrackGray
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (group.apps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.cat_empty),
                            color = AppColors.TextGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        group.apps.forEach { app ->
                            AppInCategoryRow(
                                app = app,
                                categoryColor = group.category.color,
                                onCategoryChange = { newCat ->
                                    onAppCategoryChange(app.packageName, newCat)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// App Row
// ─────────────────────────────────────────────
@Composable
private fun AppInCategoryRow(
    app: CategorizedApp,
    categoryColor: androidx.compose.ui.graphics.Color,
    onCategoryChange: (AppCategory) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(AppColors.Background, RoundedCornerShape(10.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                packageName = app.packageName,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 6
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.name,
                color = AppColors.TextWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (app.usageBytes > 0) {
                Text(
                    text = formatBytes(app.usageBytes),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
        }

        Text(
            text = stringResource(R.string.btn_change),
            color = categoryColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }

    if (showDialog) {
        ChangeCategoryDialog(
            currentCategory = app.category,
            appName = app.name,
            onDismiss = { showDialog = false },
            onCategorySelected = {
                onCategoryChange(it)
                showDialog = false
            }
        )
    }
}

// ─────────────────────────────────────────────
// Change Category Dialog
// ─────────────────────────────────────────────
@Composable
private fun ChangeCategoryDialog(
    currentCategory: AppCategory,
    appName: String,
    onDismiss: () -> Unit,
    onCategorySelected: (AppCategory) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = {
            Text(
                text = stringResource(R.string.cat_change_title),
                color = AppColors.TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = appName,
                    color = AppColors.AccentGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.heightIn(max = 350.dp)
                ) {
                    items(AppCategory.entries) { category ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCategorySelected(category) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        category.color.copy(alpha = 0.15f),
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
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = category.displayName,
                                color = AppColors.TextWhite,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (category == currentCategory) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            AppColors.AccentGold,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = AppColors.AccentGold)
            }
        }
    )
}

// ─────────────────────────────────────────────
// Helper
// ─────────────────────────────────────────────
private fun formatBytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    val mb = bytes / (1024.0 * 1024.0)
    return when {
        gb >= 1.0 -> String.format(java.util.Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(java.util.Locale.US, "%.0f MB", mb)
        else -> "${bytes / 1024} KB"
    }
}
