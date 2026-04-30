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
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.utils.PermissionUtils

// 🎨 ألوان احترافية
private val BgDark      = Color(0xFF0A0E1A)
private val BgGradient1 = Color(0xFF0F1729)
private val BgGradient2 = Color(0xFF0A0E1A)
private val CardDark    = Color(0xFF161B2E)
private val CardLight   = Color(0xFF1F2541)
private val Blue        = Color(0xFF3B82F6)
private val BlueLight   = Color(0xFF60A5FA)
private val Purple      = Color(0xFF8B5CF6)
private val Green       = Color(0xFF10B981)
private val GreenLight  = Color(0xFF34D399)
private val Orange      = Color(0xFFF59E0B)
private val Red         = Color(0xFFEF4444)
private val White       = Color.White
private val Gray        = Color(0xFF94A3B8)
private val GrayDark    = Color(0xFF475569)

enum class PermissionStatus { GRANTED, REQUIRED, OPTIONAL }

data class PermissionItem(
    val title: String,
    val description: String,
    val emoji: String,
    val status: PermissionStatus,
    val isGranted: Boolean,
    val accentColor: Color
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

    val usageAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        usageAccessGranted = PermissionUtils.hasUsageAccessPermission(context)
    }
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vpnPermissionGranted = result.resultCode == Activity.RESULT_OK
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }
    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        batteryOptimizationDisabled = checkBatteryOptimization(context)
    }

    val permissions = listOf(
        PermissionItem(
            title = "Usage Access",
            description = "Read app data usage statistics. Core feature of the app.",
            emoji = "📊",
            status = PermissionStatus.REQUIRED,
            isGranted = usageAccessGranted,
            accentColor = Blue
        ),
        PermissionItem(
            title = "VPN Access",
            description = "Block apps from internet using local VPN. No external servers.",
            emoji = "🛡️",
            status = PermissionStatus.REQUIRED,
            isGranted = vpnPermissionGranted,
            accentColor = Purple
        ),
        PermissionItem(
            title = "Notifications",
            description = "Get alerts when limits are reached or mobile data is active.",
            emoji = "🔔",
            status = PermissionStatus.REQUIRED,
            isGranted = notificationsGranted,
            accentColor = Orange
        ),
        PermissionItem(
            title = "Battery Optimization",
            description = "Keep monitoring active in background for instant alerts.",
            emoji = "🔋",
            status = PermissionStatus.OPTIONAL,
            isGranted = batteryOptimizationDisabled,
            accentColor = Green
        )
    )

    val requiredGranted = permissions
        .filter { it.status == PermissionStatus.REQUIRED }
        .all { it.isGranted }

    val grantedCount = permissions.count { it.isGranted }
    val totalCount = permissions.size
    val progress = grantedCount.toFloat() / totalCount

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BgGradient1, BgGradient2)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(50.dp))

            // ═══════════ HEADER ═══════════
            HeaderCard(
                grantedCount = grantedCount,
                totalCount = totalCount,
                animatedProgress = animatedProgress,
                allRequiredGranted = requiredGranted
            )

            Spacer(modifier = Modifier.height(28.dp))

            // ═══════════ SECTION TITLE ═══════════
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .background(Blue, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Required Permissions",
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ═══════════ PERMISSION CARDS ═══════════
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
                Spacer(modifier = Modifier.height(14.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ═══════════ CONTINUE BUTTON ═══════════
            ContinueButton(
                enabled = requiredGranted,
                onClick = onAllGranted
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ═══════════ SKIP BUTTON ═══════════
            TextButton(
                onClick = onAllGranted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Skip for now",
                    color = Gray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

// ═══════════════════════════════════════════════
// HEADER CARD
// ═══════════════════════════════════════════════
@Composable
private fun HeaderCard(
    grantedCount: Int,
    totalCount: Int,
    animatedProgress: Float,
    allRequiredGranted: Boolean
) {
    val percentage = (animatedProgress * 100).toInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(28.dp),
                spotColor = Blue.copy(alpha = 0.3f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Blue.copy(alpha = 0.18f),
                        Purple.copy(alpha = 0.12f),
                        CardDark
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Blue.copy(alpha = 0.4f),
                        Purple.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(24.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // أيقونة مع gradient
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Blue, Purple)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🔐", fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Setup Permissions",
                        color = White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Quick & Secure",
                        color = BlueLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Status badge
                if (allRequiredGranted) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Green.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "✓ Ready",
                            color = GreenLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Grant the following permissions to unlock full protection and monitoring.",
                color = Gray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Progress section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Progress",
                        color = Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$grantedCount",
                            color = White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = " / $totalCount",
                            color = Gray,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Text(
                    text = "$percentage%",
                    color = BlueLight,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Custom progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BgDark)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Blue, Purple, GreenLight)
                            )
                        )
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════
// PERMISSION CARD
// ═══════════════════════════════════════════════
@Composable
private fun EnhancedPermissionCard(
    permission: PermissionItem,
    onGrantClick: () -> Unit
) {
    val accent = if (permission.isGranted) Green else permission.accentColor

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                spotColor = accent.copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(CardDark)
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (permission.isGranted) 0.4f else 0.15f),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        // شريط جانبي ملون
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(4.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent,
                            accent.copy(alpha = 0.3f)
                        )
                    )
                )
        )

        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // أيقونة الكارت
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.25f),
                                    accent.copy(alpha = 0.1f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = accent.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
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

                        // Status badge محسّن
                        StatusBadge(
                            isGranted = permission.isGranted,
                            status = permission.status
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = permission.description,
                        color = Gray,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // الزر / الحالة بـ animation
            Crossfade(
                targetState = permission.isGranted,
                animationSpec = tween(300),
                label = "grant_state"
            ) { granted ->
                if (granted) {
                    GrantedIndicator()
                } else {
                    GrantButton(accent = permission.accentColor, onClick = onGrantClick)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════
// STATUS BADGE
// ═══════════════════════════════════════════════
@Composable
private fun StatusBadge(isGranted: Boolean, status: PermissionStatus) {
    val (text, color) = when {
        isGranted -> "GRANTED" to Green
        status == PermissionStatus.REQUIRED -> "REQUIRED" to Red
        else -> "OPTIONAL" to Orange
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .border(
                width = 0.5.dp,
                color = color.copy(alpha = 0.4f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

// ═══════════════════════════════════════════════
// GRANTED INDICATOR
// ═══════════════════════════════════════════════
@Composable
private fun GrantedIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Green.copy(alpha = 0.2f),
                        GreenLight.copy(alpha = 0.1f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Green.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Green),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✓", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Permission Granted",
                color = GreenLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ═══════════════════════════════════════════════
// GRANT BUTTON
// ═══════════════════════════════════════════════
@Composable
private fun GrantButton(accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(accent, accent.copy(alpha = 0.7f))
                )
            )
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Text(
                text = "Grant Permission",
                color = White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "→", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ═══════════════════════════════════════════════
// CONTINUE BUTTON
// ═══════════════════════════════════════════════
@Composable
private fun ContinueButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Blue.copy(alpha = 0.5f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (enabled) Brush.linearGradient(
                    colors = listOf(Blue, Purple)
                ) else Brush.linearGradient(
                    colors = listOf(CardLight, CardDark)
                )
            )
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            enabled = enabled,
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = if (enabled) "Continue" else "Grant required permissions",
                color = if (enabled) White else Gray,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            if (enabled) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "→", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ═══════════════════════════════════════════════
// HELPER FUNCTIONS
// ═══════════════════════════════════════════════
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