package com.example.usageguard.ui.schedules

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.data.model.ScheduleRule
import com.example.usageguard.ui.theme.AppColors
import com.example.usageguard.R

@Composable
fun ScheduleEditorDialog(
    existing: ScheduleRule?,
    onDismiss: () -> Unit,
    onSave: (ScheduleRule) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "New Rule") }
    var emoji by remember { mutableStateOf(existing?.emoji ?: "clock") }
    var startHour by remember { mutableIntStateOf(existing?.startHour ?: 22) }
    var startMinute by remember { mutableIntStateOf(existing?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(existing?.endHour ?: 7) }
    var endMinute by remember { mutableIntStateOf(existing?.endMinute ?: 0) }
    var activeDays by remember {
        mutableStateOf(existing?.activeDays ?: setOf(0, 1, 2, 3, 4, 5, 6))
    }
    var blockedCategories by remember {
        mutableStateOf(existing?.blockedCategories ?: emptySet())
    }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .heightIn(max = 700.dp),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(UgRadius.card)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (existing != null) "Edit Rule" else "New Rule",
                    color = AppColors.TextWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Emoji + Name ───
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                AppColors.AccentGold.copy(alpha = 0.12f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { showEmojiPicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(
                            containerColor = AppColors.Background
                        ),
                        shape = RoundedCornerShape(UgRadius.card)
                    ) {
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            textStyle = TextStyle(
                                color = AppColors.TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 16.dp),
                            decorationBox = { inner ->
                                if (name.isEmpty()) {
                                    Text(
                                        "Rule name...",
                                        color = AppColors.TextGray,
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Time ───
                Text(
                    text = stringResource(R.string.sched_time_range),
                    color = AppColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSelector(
                        label = stringResource(R.string.sched_start),
                        time = "%02d:%02d".format(startHour, startMinute),
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimeSelector(
                        label = stringResource(R.string.sched_end),
                        time = "%02d:%02d".format(endHour, endMinute),
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Days ───
                Text(
                    text = stringResource(R.string.sched_active_days),
                    color = AppColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ScheduleRule.DAYS_SHORT.forEachIndexed { index, day ->
                        val isSelected = activeDays.contains(index)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (isSelected) AppColors.AccentGold
                                    else AppColors.Background,
                                    CircleShape
                                )
                                .clickable {
                                    activeDays = if (isSelected) {
                                        if (activeDays.size > 1) activeDays - index else activeDays
                                    } else {
                                        activeDays + index
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day,
                                color = if (isSelected) AppColors.Background
                                else AppColors.TextGray,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ─── Categories ───
                Text(
                    text = stringResource(R.string.sched_block_categories),
                    color = AppColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppCategory.entries.forEach { category ->
                        val isSelected = blockedCategories.contains(category.name)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected)
                                        category.color.copy(alpha = 0.15f)
                                    else
                                        AppColors.Background,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    blockedCategories = if (isSelected)
                                        blockedCategories - category.name
                                    else
                                        blockedCategories + category.name
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = category.displayName,
                                color = AppColors.TextWhite,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(category.color, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✓",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ─── Actions ───
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(UgRadius.inner),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AppColors.TextGray
                        )
                    ) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                    Button(
                        onClick = {
                            val rule = ScheduleRule(
                                id = existing?.id ?: ScheduleRule.newId(),
                                name = name.ifBlank { "Untitled Rule" },
                                emoji = emoji,
                                startHour = startHour,
                                startMinute = startMinute,
                                endHour = endHour,
                                endMinute = endMinute,
                                activeDays = activeDays,
                                blockedCategories = blockedCategories,
                                blockedPackages = existing?.blockedPackages ?: emptySet(),
                                isEnabled = existing?.isEnabled ?: true
                            )
                            onSave(rule)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(UgRadius.inner),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.AccentGold,
                            contentColor = AppColors.Background
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.btn_save),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // ─── Time Pickers ───
    if (showStartPicker) {
        TimePickerDialog(
            initialHour = startHour,
            initialMinute = startMinute,
            onDismiss = { showStartPicker = false },
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        TimePickerDialog(
            initialHour = endHour,
            initialMinute = endMinute,
            onDismiss = { showEndPicker = false },
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                showEndPicker = false
            }
        )
    }
    if (showEmojiPicker) {
        EmojiPickerDialog(
            onDismiss = { showEmojiPicker = false },
            onSelected = {
                emoji = it
                showEmojiPicker = false
            }
        )
    }
}

// ─────────────────────────────────────────────
@Composable
private fun TimeSelector(
    label: String,
    time: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = AppColors.Background),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = AppColors.TextGray,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = AppColors.AccentGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = time,
                    color = AppColors.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = {
            Text(
                "Select Time",
                color = AppColors.TextWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    selectorColor = AppColors.AccentGold,
                    containerColor = AppColors.Background,
                    clockDialColor = AppColors.Background,
                    clockDialSelectedContentColor = AppColors.Background,
                    clockDialUnselectedContentColor = AppColors.TextWhite,
                    timeSelectorSelectedContainerColor = AppColors.AccentGold,
                    timeSelectorUnselectedContainerColor = AppColors.Background,
                    timeSelectorSelectedContentColor = AppColors.Background,
                    timeSelectorUnselectedContentColor = AppColors.TextWhite
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(stringResource(R.string.btn_ok), color = AppColors.AccentGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = AppColors.TextGray)
            }
        }
    )
}

// ─────────────────────────────────────────────
@Composable
private fun EmojiPickerDialog(
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    val emojis = ScheduleIcons.pickerKeys
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardBackground,
        title = {
            Text(
                stringResource(R.string.sched_pick_icon),
                color = AppColors.TextWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp)
            ) {
                items(emojis.chunked(6)) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { emj ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        AppColors.Background,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelected(emj) },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = ScheduleIcons.icon(emj),
                                    contentDescription = null,
                                    tint = AppColors.AccentGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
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
