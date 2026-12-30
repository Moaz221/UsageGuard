package com.example.usageguard.ui.export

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import com.example.usageguard.ui.design.UgType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.pluralStringResource

/**
 * شاشة التصدير: مدى واضح، محتوى التقرير على شكل كروت، معاينة قبل التصدير،
 * مؤشر تقدم أثناء التوليد، وأزرار مشاركة/فتح/تفريغ بعد كده.
 */
@Composable
fun ExportScreen(
    onBack: () -> Unit,
    viewModel: ExportViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UgColors.Bg)
            .verticalScroll(rememberScrollState())
    ) {
        // ── الهيدر ──
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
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
                Text(
                    text = stringResource(R.string.export_title),
                    style = UgType.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.export_subtitle),
                    style = UgType.caption,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // ── المدى الزمني ──
            SectionTitle(stringResource(R.string.export_range_title))
            Spacer(Modifier.height(8.dp))
            ExportPeriod.entries.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { period ->
                        RangeChip(
                            text = stringResource(period.labelRes),
                            selected = state.selectedPeriod == period,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.selectPeriod(period) }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── محتوى التقرير ──
            SectionTitle(stringResource(R.string.export_content_title))
            Spacer(Modifier.height(8.dp))
            ReportPage.entries.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { page ->
                        PageCard(
                            page = page,
                            selected = isPageSelected(state, page),
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.togglePage(page) }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── معاينة قبل التصدير ──
            SectionTitle(stringResource(R.string.export_preview_title))
            Spacer(Modifier.height(8.dp))
            PreviewCard(state = state)

            Spacer(Modifier.height(16.dp))

            // ── زرار التصدير + التقدم ──
            ExportButton(
                enabled = !state.isLoading && countSelectedPages(state) > 0,
                isLoading = state.isLoading,
                onClick = viewModel::generatePdf
            )

            if (state.isLoading) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(UgRadius.pill)),
                    color = UgColors.Gold,
                    trackColor = UgColors.Line
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.export_progress_hint),
                    style = UgType.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // ── بعد التوليد ──
            val file = state.lastGeneratedFile
            if (file != null) {
                Spacer(Modifier.height(14.dp))
                UgCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = UgColors.Green,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.export_ready),
                                style = UgType.bodyStrong,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${file.name} · ${fileSizeKb(file.length())}",
                                style = UgType.caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionButton(
                            text = stringResource(R.string.export_share),
                            icon = Icons.Default.IosShare,
                            filled = true,
                            modifier = Modifier.weight(1f),
                            onClick = viewModel::shareLastFile
                        )
                        ActionButton(
                            text = stringResource(R.string.export_open),
                            icon = Icons.Default.OpenInNew,
                            filled = false,
                            modifier = Modifier.weight(1f),
                            onClick = viewModel::openLastFile
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ActionButton(
                        text = stringResource(R.string.export_clear),
                        icon = null,
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = viewModel::clearExport
                    )
                }
            }

            if (state.errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.export_failed),
                    style = UgType.caption.copy(color = UgColors.Red),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = UgType.section.copy(color = UgColors.Gold))
}

@Composable
private fun RangeChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(UgRadius.pill))
            .background(if (selected) UgColors.Gold.copy(alpha = 0.18f) else UgColors.CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) UgColors.Gold else UgColors.TextDim,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PageCard(
    page: ReportPage,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    UgCard(
        modifier = modifier.clickable(onClick = onClick),
        padding = PaddingValues(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = pageIcon(page),
                contentDescription = null,
                tint = if (selected) UgColors.Gold else UgColors.TextDim,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(pageTitleRes(page)),
                style = UgType.label.copy(color = if (selected) UgColors.Text else UgColors.TextDim),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) UgColors.Gold else UgColors.TextMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun PreviewCard(state: ExportUiState) {
    val pages = countSelectedPages(state)
    UgCard {
        Text(stringResource(R.string.export_preview_range), style = UgType.label)
        Spacer(Modifier.height(2.dp))
        Text(
            text = periodRangeLabel(state.selectedPeriod),
            style = UgType.bodyStrong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.export_preview_pages), style = UgType.label)
        Spacer(Modifier.height(2.dp))
        Text(
            text = pluralStringResource(R.plurals.export_pages_plural, pages, pages),
            style = UgType.bodyStrong,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = UgColors.Gold,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.export_preview_format),
                style = UgType.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExportButton(enabled: Boolean, isLoading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(UgRadius.inner))
            .background(if (enabled) UgColors.Gold else UgColors.Line)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = UgColors.OnStatus,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = stringResource(
                    if (isLoading) R.string.export_generating else R.string.export_generate
                ),
                color = if (enabled) UgColors.OnStatus else UgColors.TextDim,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(UgRadius.inner))
            .background(if (filled) UgColors.Gold else UgColors.CardSurface)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filled) UgColors.OnStatus else UgColors.Gold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = if (filled) UgColors.OnStatus else UgColors.Gold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ── مساعدات ──

private fun isPageSelected(state: ExportUiState, page: ReportPage): Boolean = when (page) {
    ReportPage.COVER -> state.includeCover
    ReportPage.SUMMARY -> state.includeSummary
    ReportPage.DAILY_TRENDS -> state.includeDailyTrends
    ReportPage.TOP_APPS -> state.includeTopApps
    ReportPage.CATEGORIES -> state.includeCategories
    ReportPage.INSIGHTS -> state.includeInsights
}

private fun pageTitleRes(page: ReportPage): Int = when (page) {
    ReportPage.COVER -> R.string.export_page_cover
    ReportPage.SUMMARY -> R.string.export_page_summary
    ReportPage.DAILY_TRENDS -> R.string.export_page_trends
    ReportPage.TOP_APPS -> R.string.export_page_top_apps
    ReportPage.CATEGORIES -> R.string.export_page_categories
    ReportPage.INSIGHTS -> R.string.export_page_insights
}

private fun pageIcon(page: ReportPage) = when (page) {
    ReportPage.COVER -> Icons.Default.Description
    ReportPage.SUMMARY -> Icons.Default.Summarize
    ReportPage.DAILY_TRENDS -> Icons.Default.BarChart
    ReportPage.TOP_APPS -> Icons.Default.TrendingUp
    ReportPage.CATEGORIES -> Icons.Default.Category
    ReportPage.INSIGHTS -> Icons.Default.AutoAwesome
}

private fun countSelectedPages(state: ExportUiState): Int = ReportPage.entries.count { isPageSelected(state, it) }

private fun periodRangeLabel(period: ExportPeriod): String {
    val fmt = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ar-EG-u-nu-latn"))
    val now = System.currentTimeMillis()
    val dayMs = 24L * 60L * 60L * 1000L
    return when (period) {
        ExportPeriod.LAST_7_DAYS -> "${fmt.format(Date(now - 7 * dayMs))} — ${fmt.format(Date(now))}"
        ExportPeriod.LAST_30_DAYS -> "${fmt.format(Date(now - 30 * dayMs))} — ${fmt.format(Date(now))}"
        ExportPeriod.LAST_90_DAYS -> "${fmt.format(Date(now - 90 * dayMs))} — ${fmt.format(Date(now))}"
        ExportPeriod.THIS_MONTH -> {
            val cal = java.util.Calendar.getInstance().apply { set(java.util.Calendar.DAY_OF_MONTH, 1) }
            "${fmt.format(Date(cal.timeInMillis))} — ${fmt.format(Date(now))}"
        }
        ExportPeriod.LAST_MONTH -> {
            val cal = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.MONTH, -1)
                set(java.util.Calendar.DAY_OF_MONTH, 1)
            }
            val start = cal.timeInMillis
            cal.add(java.util.Calendar.MONTH, 1)
            "${fmt.format(Date(start))} — ${fmt.format(Date(cal.timeInMillis - dayMs))}"
        }
    }
}

private fun fileSizeKb(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb < 1024) String.format(Locale.US, "%.0f KB", kb)
    else String.format(Locale.US, "%.1f MB", kb / 1024.0)
}
