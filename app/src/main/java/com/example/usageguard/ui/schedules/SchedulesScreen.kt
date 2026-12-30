package com.example.usageguard.ui.schedules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.data.model.ScheduleRule
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.R
import androidx.compose.ui.res.pluralStringResource

@Composable
fun SchedulesScreen(
    onBack: () -> Unit,
    viewModel: SchedulesViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<ScheduleRule?>(null) }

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
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = AppColors.AccentGold
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    stringResource(R.string.sched_screen_title),
                    color = AppColors.TextWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.sched_screen_subtitle),
                    color = AppColors.TextGray,
                    fontSize = 12.sp
                )
            }
            FloatingActionButton(
                onClick = { editingRule = null; showEditor = true },
                modifier = Modifier.size(44.dp),
                containerColor = AppColors.AccentGold,
                contentColor = AppColors.Background
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة قاعدة")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Presets
            if (state.rules.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.sched_presets_title),
                        color = AppColors.AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                items(SchedulePreset.entries.toList()) { preset ->
                    PresetCard(
                        preset = preset,
                        onClick = { viewModel.addPreset(preset) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Active Rules
            if (state.rules.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "YOUR RULES (${state.rules.size})",
                        color = AppColors.AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                items(state.rules, key = { it.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        onToggle = { viewModel.toggleRule(rule.id, it) },
                        onClick = { editingRule = rule; showEditor = true },
                        onDelete = { viewModel.deleteRule(rule.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    if (showEditor) {
        ScheduleEditorDialog(
            existing = editingRule,
            onDismiss = { showEditor = false; editingRule = null },
            onSave = { rule ->
                if (editingRule == null) viewModel.addRule(rule)
                else viewModel.updateRule(rule)
                showEditor = false
                editingRule = null
            }
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun PresetCard(preset: SchedulePreset, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        AppColors.AccentGold.copy(alpha = 0.12f),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = ScheduleIcons.icon(preset.emoji),
                    contentDescription = null,
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(preset.nameRes),
                    color = AppColors.TextWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = timeRangeText(preset.startHour, preset.endHour),
                    color = AppColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.sched_blocks_categories_plural,
                        preset.categories.size,
                        preset.categories.size
                    ),
                    color = AppColors.TextGray,
                    fontSize = 11.sp
                )
            }
            Box(
                modifier = Modifier
                    .background(
                        AppColors.AccentGold.copy(alpha = 0.15f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.sched_add),
                    color = AppColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
@Composable
private fun RuleCard(
    rule: ScheduleRule,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = rule.isActiveNow()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive)
                AppColors.Green.copy(alpha = 0.10f)
            else
                AppColors.CardBackground
        ),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(16.dp)
        ) {
            // Top Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (rule.isEnabled)
                                AppColors.AccentGold.copy(alpha = 0.15f)
                            else
                                AppColors.TrackGray,
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = ScheduleIcons.icon(rule.emoji),
                        contentDescription = null,
                        tint = AppColors.AccentGold,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = rule.name,
                            color = AppColors.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        AppColors.Green,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.sched_active),
                                    color = AppColors.Background,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeRangeText(rule.startHour, rule.endHour),
                        color = AppColors.AccentGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AppColors.AccentGold,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = AppColors.TrackGray
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScheduleRule.DAYS_SHORT.forEachIndexed { index, day ->
                    val isSelected = rule.activeDays.contains(index)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (isSelected) AppColors.AccentGold
                                else AppColors.TrackGray,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day,
                            color = if (isSelected) AppColors.Background
                            else AppColors.TextGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            AppColors.Background,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✕",
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.sched_items, rule.blockedCategories.size + rule.blockedPackages.size),
                        color = AppColors.TextGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = AppColors.Red,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** «من 07:00 إلى 23:00» — الكلمات بتمنع أي قلب bidi، والأرقام معزولة LTR */
internal fun timeRangeText(startHour: Int, endHour: Int): String {
    // أرقام لاتينية + عزل LTR لكل وقت، والكلمات «من/إلى» بتمنع أي قلب
    val start = String.format(java.util.Locale.US, "%02d:00", startHour)
    val end = String.format(java.util.Locale.US, "%02d:00", endHour)
    val crossesMidnight = endHour <= startHour
    val suffix = if (crossesMidnight) " (بعد منتصف الليل)" else ""
    return "من \u2066$start\u2069 إلى \u2066$end\u2069$suffix"
}
