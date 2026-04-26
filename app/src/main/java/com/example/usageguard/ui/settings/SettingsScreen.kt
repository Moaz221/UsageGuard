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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.usageguard.R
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

        Text(
            text = stringResource(R.string.settings_title),
            color = AppColors.TextWhite,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.settings_subtitle),
            color = AppColors.TextGray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Data Management
        SettingsSectionHeader(
            title = stringResource(R.string.section_data_mgmt),
            icon = Icons.Default.Tune
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.limit_package_title),
                    color = AppColors.TextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.limit_package_desc),
                    color = AppColors.TextGray,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LimitChip("1 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_1) {
                            viewModel.selectLimitOption(LimitOption.GB_1)
                        }
                        LimitChip("2 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_2) {
                            viewModel.selectLimitOption(LimitOption.GB_2)
                        }
                        LimitChip("5 GB", Modifier.weight(1f), state.selectedLimitOption == LimitOption.GB_5) {
                            viewModel.selectLimitOption(LimitOption.GB_5)
                        }
                    }

                    LimitChip(
                        label = if (state.selectedLimitOption == LimitOption.CUSTOM) {
                            stringResource(R.string.limit_custom, state.dataLimitGB)
                        } else {
                            stringResource(R.string.limit_set_custom)
                        },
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
                    CustomLimitInput(state.dataLimitGB) { viewModel.setCustomLimit(it) }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.AccentBlue.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.limit_current, state.dataLimitGB),
                        color = AppColors.AccentBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Notifications
        SettingsSectionHeader(
            title = stringResource(R.string.section_notifications),
            icon = Icons.Default.NotificationsActive
        )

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
                            text = stringResource(R.string.alert_threshold_title),
                            color = AppColors.TextWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.alert_threshold_desc),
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
                        inactiveTrackColor = AppColors.TrackGray
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Security
        SettingsSectionHeader(
            title = stringResource(R.string.section_security),
            icon = Icons.Default.Security
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            SettingsToggleItem(
                title = stringResource(R.string.auto_block_title),
                description = stringResource(R.string.auto_block_desc),
                isChecked = state.autoBlockEnabled,
                onCheckedChange = { viewModel.toggleAutoBlock(it) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Guide
        SettingsSectionHeader(
            title = stringResource(R.string.section_guide),
            icon = Icons.Default.Info
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.guide_main_title),
                    color = AppColors.TextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.guide_main_desc),
                    color = AppColors.TextGray,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(18.dp))

                GuideStep("1", stringResource(R.string.guide_step_1_title), stringResource(R.string.guide_step_1_desc))
                GuideDivider()
                GuideStep("2", stringResource(R.string.guide_step_2_title), stringResource(R.string.guide_step_2_desc))
                GuideDivider()
                GuideStep("3", stringResource(R.string.guide_step_3_title), stringResource(R.string.guide_step_3_desc))
                GuideDivider()
                GuideStep("4", stringResource(R.string.guide_step_4_title), stringResource(R.string.guide_step_4_desc))
                GuideDivider()
                GuideStep("5", stringResource(R.string.guide_step_5_title), stringResource(R.string.guide_step_5_desc))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.TrackGray.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = AppColors.AccentBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.privacy_tip),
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
    Row(modifier = Modifier.padding(bottom = 12.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = AppColors.AccentBlue, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title.uppercase(), color = AppColors.TextGray, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun SettingsToggleItem(title: String, description: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = description, color = AppColors.TextGray, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Switch(checked = isChecked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedTrackColor = AppColors.AccentBlue))
    }
}

@Composable
private fun LimitChip(label: String, modifier: Modifier = Modifier, isSelected: Boolean, onClick: () -> Unit) {
    Box(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(if (isSelected) AppColors.AccentBlue else AppColors.TrackGray).clickable { onClick() }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        Text(text = label, color = if (isSelected) Color.White else AppColors.TextLightGray, fontSize = 14.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CustomLimitInput(currentValue: Double, onValueChange: (Double) -> Unit) {
    var textValue by remember { mutableStateOf(currentValue.toString()) }
    OutlinedTextField(
        value = textValue,
        onValueChange = { newValue ->
            if (newValue.all { it.isDigit() || it == '.' }) {
                textValue = newValue
                newValue.toDoubleOrNull()?.let { onValueChange(it) }
            }
        },
        label = { Text(stringResource(R.string.limit_input_label), color = AppColors.TextGray) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.AccentBlue, unfocusedBorderColor = AppColors.TrackGray),
        trailingIcon = { Icon(Icons.Default.Check, null, tint = AppColors.Green, modifier = Modifier.size(20.dp)) }
    )
}

@Composable
private fun GuideStep(number: String, title: String, description: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.size(30.dp).background(AppColors.AccentBlue.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
            Text(text = number, color = AppColors.AccentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = AppColors.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = description, color = AppColors.TextGray, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun GuideDivider() {
    Row(modifier = Modifier.padding(start = 15.dp)) {
        Box(modifier = Modifier.width(1.dp).height(18.dp).background(AppColors.TrackGray))
    }
    Spacer(modifier = Modifier.height(8.dp))
}
