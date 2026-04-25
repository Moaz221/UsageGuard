package com.example.usageguard.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.ui.theme.AppColors

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var showCustomInput by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // ⭐ العنوان الرئيسي
        Text(
            text = "Settings",
            color = AppColors.TextWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = "Configure your data usage & protection",
            color = AppColors.TextGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // ⭐ قسم البيانات (Data Limit)
        SettingsSectionHeader(title = "Data Management", icon = Icons.Default.Tune)
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Data Package Limit",
                    color = AppColors.TextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose a preset or set a custom limit",
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // صف الاختيارات (Grid like)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LimitChip(
                            label = "1 GB",
                            modifier = Modifier.weight(1f),
                            isSelected = state.selectedLimitOption == LimitOption.GB_1,
                            onClick = { viewModel.selectLimitOption(LimitOption.GB_1) }
                        )
                        LimitChip(
                            label = "2 GB",
                            modifier = Modifier.weight(1f),
                            isSelected = state.selectedLimitOption == LimitOption.GB_2,
                            onClick = { viewModel.selectLimitOption(LimitOption.GB_2) }
                        )
                        LimitChip(
                            label = "5 GB",
                            modifier = Modifier.weight(1f),
                            isSelected = state.selectedLimitOption == LimitOption.GB_5,
                            onClick = { viewModel.selectLimitOption(LimitOption.GB_5) }
                        )
                    }
                    
                    LimitChip(
                        label = if (state.selectedLimitOption == LimitOption.CUSTOM) "Custom: %.1f GB".format(state.dataLimitGB) else "Set Custom Limit",
                        modifier = Modifier.fillMaxWidth(),
                        isSelected = state.selectedLimitOption == LimitOption.CUSTOM,
                        onClick = { 
                            viewModel.selectLimitOption(LimitOption.CUSTOM)
                            showCustomInput = !showCustomInput
                        }
                    )
                }

                if (state.selectedLimitOption == LimitOption.CUSTOM || showCustomInput) {
                    Spacer(modifier = Modifier.height(16.dp))
                    CustomLimitInput(
                        currentValue = state.dataLimitGB,
                        onValueChange = { viewModel.setCustomLimit(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ⭐ قسم التنبيهات (Alerts)
        SettingsSectionHeader(title = "Notifications", icon = Icons.Default.NotificationsActive)
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alert Threshold",
                            color = AppColors.TextWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Notify when usage reaches percentage",
                            color = AppColors.TextGray,
                            fontSize = 13.sp
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .background(AppColors.AccentBlue.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${(state.alertThresholdPercent * 100).toInt()}%",
                            color = AppColors.AccentBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Slider(
                    value = state.alertThresholdPercent.toFloat(),
                    onValueChange = { viewModel.setAlertThreshold(it.toDouble()) },
                    valueRange = 0.5f..0.95f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AppColors.AccentBlue,
                        activeTrackColor = AppColors.AccentBlue,
                        inactiveTrackColor = AppColors.TrackGray,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("50%", color = AppColors.TextGray, fontSize = 12.sp)
                    Text("95%", color = AppColors.TextGray, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ⭐ قسم الحماية (Security)
        SettingsSectionHeader(title = "Security & Protection", icon = Icons.Default.Security)
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column {
                SettingsToggleItem(
                    title = "Auto Block",
                    description = "Kill connection for video apps on limit",
                    isChecked = state.autoBlockEnabled,
                    onCheckedChange = { viewModel.toggleAutoBlock(it) }
                )
                
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 0.5.dp,
                    color = AppColors.TrackGray
                )
                
                SettingsClickItem(
                    title = "Protected Apps",
                    description = "Manage which apps are restricted",
                    onClick = { /* Navigate to apps */ }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // ⭐ Footer Tip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.TrackGray.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = AppColors.AccentBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Tip: High alert threshold (90%+) gives you more freedom but less reaction time.",
                    color = AppColors.TextGray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppColors.AccentBlue,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            color = AppColors.TextGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(text = description, color = AppColors.TextGray, fontSize = 12.sp)
        }
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppColors.AccentBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = AppColors.TrackGray,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SettingsClickItem(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(text = description, color = AppColors.TextGray, fontSize = 12.sp)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = AppColors.TextGray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LimitChip(
    label: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) AppColors.AccentBlue else AppColors.TrackGray)
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else AppColors.TextLightGray,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CustomLimitInput(
    currentValue: Double,
    onValueChange: (Double) -> Unit
) {
    var textValue by remember { mutableStateOf(currentValue.toString()) }

    OutlinedTextField(
        value = textValue,
        onValueChange = { newValue ->
            if (newValue.all { it.isDigit() || it == '.' }) {
                textValue = newValue
                newValue.toDoubleOrNull()?.let { onValueChange(it) }
            }
        },
        label = { Text("Enter Limit in GB", color = AppColors.TextGray) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AppColors.TextWhite,
            unfocusedTextColor = AppColors.TextWhite,
            focusedBorderColor = AppColors.AccentBlue,
            unfocusedBorderColor = AppColors.TrackGray,
            focusedContainerColor = AppColors.Background.copy(alpha = 0.5f),
            unfocusedContainerColor = AppColors.Background.copy(alpha = 0.3f)
        ),
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AppColors.Green,
                modifier = Modifier.size(20.dp)
            )
        }
    )
}
