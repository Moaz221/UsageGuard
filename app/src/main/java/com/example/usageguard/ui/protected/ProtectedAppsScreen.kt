package com.example.usageguard.ui.protected

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.R
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun ProtectedAppsScreen(
    onBack: () -> Unit,
    viewModel: ProtectedAppsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        // ─── Top Bar ───
        ProtectedTopBar(
            protectedCount = state.protectedCount,
            onBack = onBack,
            onClearAll = { viewModel.clearAll() }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            
            // ─── Info Banner ───
            InfoBanner()

            Spacer(modifier = Modifier.height(16.dp))

            // ─── Search Bar ───
            ProtectedSearchBar(
                query = state.searchQuery,
                onQueryChange = { viewModel.setSearchQuery(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ─── Stats ───
            if (state.protectedCount > 0) {
                ProtectedStatsCard(count = state.protectedCount)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // ─── Apps List ───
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
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(
                    items = state.filteredApps,
                    key = { it.packageName }
                ) { app ->
                    ProtectedAppRow(
                        app = app,
                        onToggle = { isProtected ->
                            viewModel.toggleProtection(app.packageName, isProtected)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// Top Bar
// ─────────────────────────────────────────────
@Composable
private fun ProtectedTopBar(
    protectedCount: Int,
    onBack: () -> Unit,
    onClearAll: () -> Unit
) {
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
        
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = stringResource(R.string.protected_title),
                color = AppColors.TextWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.protected_subtitle),
                color = AppColors.TextGray,
                fontSize = 12.sp
            )
        }
        
        if (protectedCount > 0) {
            TextButton(onClick = onClearAll) {
                Text(
                    text = stringResource(R.string.btn_clear),
                    color = AppColors.Red,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Info Banner
// ─────────────────────────────────────────────
@Composable
private fun InfoBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.Green.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        AppColors.Green.copy(alpha = 0.15f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = AppColors.Green,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.protected_how),
                    color = AppColors.Green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.protected_how_desc),
                    color = AppColors.TextWhite.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Stats Card
// ─────────────────────────────────────────────
@Composable
private fun ProtectedStatsCard(count: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.AccentGold.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = AppColors.AccentGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.protected_count, count),
                color = AppColors.AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ─────────────────────────────────────────────
// Search Bar
// ─────────────────────────────────────────────
@Composable
private fun ProtectedSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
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
                imageVector = Icons.Default.Search,
                contentDescription = "بحث",
                tint = AppColors.AccentGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(color = AppColors.TextWhite, fontSize = 15.sp),
                singleLine = true,
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_placeholder), color = AppColors.TextGray, fontSize = 15.sp)
                    }
                    innerTextField()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(R.string.btn_clear),
                        tint = AppColors.TextGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// App Row
// ─────────────────────────────────────────────
@Composable
private fun ProtectedAppRow(
    app: ProtectedAppItem,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (app.isProtected) 
                AppColors.AccentGold.copy(alpha = 0.08f)
            else 
                AppColors.CardBackground
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!app.isProtected) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        AppColors.Background,
                        RoundedCornerShape(12.dp)
                    )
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

            // App Info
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
                    if (app.isProtected) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = AppColors.Green,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.protected_state_on),
                            color = AppColors.Green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.protected_state_off),
                            color = AppColors.TextGray,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Switch
            Switch(
                checked = app.isProtected,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AppColors.Green,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TrackGray,
                    checkedBorderColor = AppColors.Green,
                    uncheckedBorderColor = AppColors.TrackGray
                )
            )
        }
    }
}
