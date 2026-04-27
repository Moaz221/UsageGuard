package com.example.usageguard.ui.permissions

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.utils.PermissionUtils

private val BgDark = Color(0xFF121212)
private val CardDark = Color(0xFF1E1E2E)
private val Blue = Color(0xFF00B4FF)
private val Green = Color(0xFF4CAF50)
private val Orange = Color(0xFFFF9800)
private val Red = Color(0xFFF44336)
private val White = Color.White
private val Gray = Color(0xFF9E9E9E)

enum class PermissionStatus { GRANTED, REQUIRED, OPTIONAL }

data class PermissionItem(
    val title: String,
    val description: String,
    val emoji: String,
    val status: PermissionStatus,
    val isGranted: Boolean
)

@Composable
fun PermissionScreen(
    onAllGranted: () -> Unit
) {
    val context = LocalContext.current

    var usageAccessGranted by remember {
        mutableStateOf(PermissionUtils.hasUsageAccessPermission(context))
    }

    var vpnPermissionGranted by remember {
        mutableStateOf(VpnService.prepare(context) == null)
    }

    var notificationsGranted by remember {
        mutableStateOf(checkNotificationPermission(context))
    }

    var batteryOptimizationDisabled by remember {
        mutableStateOf(checkBatteryOptimization(context))
    }

    // طلب Usage Access
    val usageAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        usageAccessGranted = PermissionUtils.hasUsageAccessPermission(context)
    }

    // طلب VPN
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vpnPermissionGranted = result.resultCode == Activity.RESULT_OK
    }

    // طلب Notifications
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    // طلب Battery Optimization
    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        batteryOptimizationDisabled = checkBatteryOptimization(context)
    }

    // قائمة الصلاحيات
    val permissions = listOf(
        PermissionItem(
            title = "Usage Access",
            description = "Required to read app data usage statistics. Without this, the app cannot function.",
            emoji = "📊",
            status = PermissionStatus.REQUIRED,
            isGranted = usageAccessGranted
        ),
        PermissionItem(
            title = "VPN Access",
            description = "Required to block apps from using the internet (Local VPN, no external servers).",
            emoji = "🛡️",
            status = PermissionStatus.REQUIRED,
            isGranted = vpnPermissionGranted
        ),
        PermissionItem(
            title = "Notifications",
            description = "Required to alert you when limits are reached or mobile data is in use.",
            emoji = "🔔",
            status = PermissionStatus.REQUIRED,
            isGranted = notificationsGranted
        ),
        PermissionItem(
            title = "Battery Optimization",
            description = "Recommended to keep monitoring active in the background. Without this, alerts may be delayed.",
            emoji = "🔋",
            status = PermissionStatus.OPTIONAL,
            isGranted = batteryOptimizationDisabled
        )
    )

    val requiredGranted = permissions
        .filter { it.status == PermissionStatus.REQUIRED }
        .all { it.isGranted }

    val grantedCount = permissions.count { it.isGranted }
    val totalCount = permissions.size

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // العنوان مع Progress
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = Blue.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Text(text = "🔐", fontSize = 36.sp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Setup Permissions",
                        color = White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Grant these permissions for full protection",
                        color = Gray,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$grantedCount / $totalCount permissions",
                            color = White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${(grantedCount.toFloat() / totalCount * 100).toInt()}%",
                            color = Blue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { grantedCount.toFloat() / totalCount },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Blue,
                        trackColor = CardDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // كروت الصلاحيات
            permissions.forEach { permission ->
                EnhancedPermissionCard(
                    permission = permission,
                    onGrantClick = {
                        when (permission.title) {
                            "Usage Access" -> {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                usageAccessLauncher.launch(intent)
                            }
                            "VPN Access" -> {
                                val intent = VpnService.prepare(context)
                                if (intent != null) {
                                    vpnPermissionLauncher.launch(intent)
                                } else {
                                    vpnPermissionGranted = true
                                }
                            }
                            "Notifications" -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    notificationsGranted = true
                                }
                            }
                            "Battery Optimization" -> {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                try {
                                    batteryOptimizationLauncher.launch(intent)
                                } catch (e: Exception) {
                                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    batteryOptimizationLauncher.launch(fallback)
                                }
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // زرار Continue
            Button(
                onClick = onAllGranted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (requiredGranted) Blue else CardDark
                ),
                enabled = requiredGranted,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (requiredGranted) "Continue ✅" else "Grant required permissions to continue",
                    color = if (requiredGranted) White else Gray,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // زرار Skip
            TextButton(
                onClick = onAllGranted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Skip for now",
                    color = Gray,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun EnhancedPermissionCard(
    permission: PermissionItem,
    onGrantClick: () -> Unit
) {
    val borderColor = when {
        permission.isGranted -> Green
        permission.status == PermissionStatus.REQUIRED -> Red
        else -> Orange
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = borderColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = permission.emoji, fontSize = 24.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = permission.title,
                            color = White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // Badge للحالة
                        Box(
                            modifier = Modifier
                                .background(
                                    color = when (permission.status) {
                                        PermissionStatus.REQUIRED -> Red.copy(alpha = 0.2f)
                                        PermissionStatus.OPTIONAL -> Orange.copy(alpha = 0.2f)
                                        PermissionStatus.GRANTED -> Green.copy(alpha = 0.2f)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = when (permission.status) {
                                    PermissionStatus.REQUIRED -> "REQUIRED"
                                    PermissionStatus.OPTIONAL -> "OPTIONAL"
                                    PermissionStatus.GRANTED -> "GRANTED"
                                },
                                color = when (permission.status) {
                                    PermissionStatus.REQUIRED -> Red
                                    PermissionStatus.OPTIONAL -> Orange
                                    PermissionStatus.GRANTED -> Green
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = permission.description,
                        color = Gray,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // الزرار / Status
            if (permission.isGranted) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Green.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✅ Granted",
                        color = Green,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onGrantClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Grant Permission",
                        color = White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun checkNotificationPermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else true
}

private fun checkBatteryOptimization(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}