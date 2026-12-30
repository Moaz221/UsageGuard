package com.example.usageguard.ui.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R

private val GoldColor = Color(0xFFD4A017)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    onBack: () -> Unit,
    viewModel: ExportViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.successMessage, state.errorMessage) {
        state.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.export_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ═══ Period Selector ═══
            PeriodSelectorCard(
                selected = state.selectedPeriod,
                onSelect = viewModel::selectPeriod
            )

            // ═══ Page Options ═══
            PageOptionsCard(
                state = state,
                onToggle = viewModel::togglePage
            )

            // ═══ PDF Generate Card ═══
            PdfGenerateCard(
                isLoading = state.isLoading,
                pageCount = countSelectedPages(state),
                hasFile = state.lastGeneratedFile?.name?.endsWith(".pdf") == true,
                onGenerate = viewModel::generatePdf,
                onShare = viewModel::shareLastFile,
                onOpen = viewModel::openLastFile
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PeriodSelectorCard(
    selected: ExportPeriod,
    onSelect: (ExportPeriod) -> Unit
) {
    Card {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "📅 Time Period",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            ExportPeriod.values().forEach { period ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == period,
                        onClick = { onSelect(period) }
                    )
                    Text(period.label)
                }
            }
        }
    }
}

@Composable
private fun PageOptionsCard(
    state: ExportUiState,
    onToggle: (ReportPage) -> Unit
) {
    Card {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = null,
                    tint = GoldColor
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "PDF Pages",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "Choose which pages to include",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            PageToggle(stringResource(R.string.export_page_cover), state.includeCover) {
                onToggle(ReportPage.COVER)
            }
            PageToggle(stringResource(R.string.export_page_summary), state.includeSummary) {
                onToggle(ReportPage.SUMMARY)
            }
            PageToggle(stringResource(R.string.export_page_daily), state.includeDailyTrends) {
                onToggle(ReportPage.DAILY_TRENDS)
            }
            PageToggle(stringResource(R.string.export_page_top_apps), state.includeTopApps) {
                onToggle(ReportPage.TOP_APPS)
            }
            PageToggle(stringResource(R.string.export_page_categories), state.includeCategories) {
                onToggle(ReportPage.CATEGORIES)
            }
            PageToggle(stringResource(R.string.export_page_insights), state.includeInsights) {
                onToggle(ReportPage.INSIGHTS)
            }
        }
    }
}

@Composable
private fun PageToggle(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = GoldColor)
        )
        Text(label, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PdfGenerateCard(
    isLoading: Boolean,
    pageCount: Int,
    hasFile: Boolean,
    onGenerate: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    Card {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = GoldColor,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PDF Report",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Premium $pageCount-page report",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Generate button
            Button(
                onClick = onGenerate,
                enabled = !isLoading && pageCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = GoldColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.export_generating))
                } else {
                    Text(
                        if (hasFile) "Regenerate" else "Generate",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Action buttons (after generation)
            if (hasFile) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpen,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_open))
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_share))
                    }
                }
            }
        }
    }
}

private fun countSelectedPages(state: ExportUiState): Int {
    return listOf(
        state.includeCover, state.includeSummary, state.includeDailyTrends,
        state.includeTopApps, state.includeCategories, state.includeInsights
    ).count { it }
}