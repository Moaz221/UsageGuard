package com.example.usageguard.ui.background

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.data.repository.BackgroundUsageItem
import com.example.usageguard.ui.components.AppIcon
import com.example.usageguard.ui.design.UgBar
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType
import com.example.usageguard.utils.DataSizeFormatter
import androidx.compose.ui.res.stringResource
import com.example.usageguard.ui.design.UgLoadingCentered

/**
 * شاشة استهلاك الخلفية: مين بيستهلك نت وهو مقفول.
 * الأرقام من NetworkStatsManager (foreground/background حقيقي من النظام، مش تقدير).
 */
@Composable
fun BackgroundUsageScreen(
    onBack: () -> Unit,
    viewModel: BackgroundUsageViewModel = viewModel(),
    previewState: BackgroundUsageState? = null
) {
    val liveState by viewModel.state.collectAsState()
    val state = previewState ?: liveState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UgColors.Bg)
    ) {
        // ── الهيدر ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = UgColors.Gold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.bg_usage_title), style = UgType.title)
                Text(stringResource(R.string.bg_usage_subtitle), style = UgType.caption)
            }
        }

        // ── الفلاتر ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                text = stringResource(R.string.bg_mobile),
                selected = state.network == BackgroundNetwork.MOBILE,
                onClick = { viewModel.setNetwork(BackgroundNetwork.MOBILE) }
            )
            FilterChip(
                text = stringResource(R.string.bg_wifi),
                selected = state.network == BackgroundNetwork.WIFI,
                onClick = { viewModel.setNetwork(BackgroundNetwork.WIFI) }
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackgroundRange.entries.forEach { range ->
                FilterChip(
                    text = stringResource(
                        when (range) {
                            BackgroundRange.TODAY -> R.string.bg_today
                            BackgroundRange.WEEK -> R.string.bg_week
                            BackgroundRange.MONTH -> R.string.bg_month
                        }
                    ),
                    selected = state.range == range,
                    onClick = { viewModel.setRange(range) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            state.isLoading -> LoadingBlock()
            state.hasError -> MessageBlock(stringResource(R.string.bg_usage_error))
            state.isEmpty -> MessageBlock(stringResource(R.string.bg_usage_empty_hint))
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SummaryCard(
                        totalBackground = state.totalBackgroundBytes,
                        appsCount = state.items.size,
                        unknown = state.allUnknown
                    )
                }
                items(state.items, key = { it.uid }) { item ->
                    BackgroundRow(
                        item = item,
                        isBlocked = state.blockedPackages.contains(item.packageName),
                        onToggleBlock = { viewModel.toggleBlock(item.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(totalBackground: Long, appsCount: Int, unknown: Boolean) {
    UgCard {
        Text(stringResource(R.string.bg_total_label), style = UgType.label)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (unknown) "—" else ltr(formatBytes(totalBackground)),
            style = UgType.number.copy(fontSize = 24.sp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.bg_apps_count, appsCount),
            style = UgType.caption
        )
    }
}

@Composable
private fun BackgroundRow(
    item: BackgroundUsageItem,
    isBlocked: Boolean,
    onToggleBlock: () -> Unit
) {
    UgCard(padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(UgRadius.inner))
                    .background(UgColors.Bg),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(
                    packageName = item.packageName,
                    modifier = Modifier.size(28.dp),
                    circle = true
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    style = UgType.body.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                UgBar(progress = item.backgroundShare, height = 4.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ltr(formatBytes(item.backgroundBytes)),
                    style = UgType.label.copy(color = UgColors.Gold, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (!item.backgroundKnown) "" else "${(item.backgroundShare * 100).toInt()}%",
                    style = UgType.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(UgRadius.pill))
                        .background(
                            if (isBlocked) UgColors.Gold.copy(alpha = 0.18f) else UgColors.CardSurface
                        )
                        .clickable(onClick = onToggleBlock)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isBlocked) R.string.bg_unblock else R.string.bg_block
                        ),
                        color = if (isBlocked) UgColors.Gold else UgColors.TextDim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(if (selected) UgColors.Gold.copy(alpha = 0.18f) else UgColors.CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = UgType.label.copy(
                color = if (selected) UgColors.Gold else UgColors.TextDim,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LoadingBlock() {
    UgLoadingCentered(stringResource(R.string.bg_loading))
}

@Composable
private fun MessageBlock(message: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, style = UgType.body, color = UgColors.TextDim)
    }
}

/** التنسيق محلي: نفس أسلوب باقي الشاشات (أرقام لاتينية + عزل bidi) */
private fun formatBytes(bytes: Long): String = DataSizeFormatter.format(bytes / (1024.0 * 1024.0 * 1024.0))

private fun ltr(value: String): String = "\u202A$value\u202C"
