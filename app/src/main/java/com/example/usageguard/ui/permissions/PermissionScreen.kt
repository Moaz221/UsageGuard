package com.example.usageguard.ui.permissions

import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.Icons
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.usageguard.R
import com.example.usageguard.utils.PermissionUtils
import androidx.compose.ui.text.style.TextOverflow

// 🎨 ألوان
private val BgGradient1 = Color(0xFF0F1729)
private val BgGradient2 = Color(0xFF0A0E1A)
private val CardDark    = Color(0xFF161B2E)
private val CardLight   = UgColors.Track
private val Blue        = UgColors.Gold
private val BlueLight   = UgColors.Gold
private val Purple      = UgColors.Gold
private val Green       = Color(0xFF10B981)
private val GreenLight  = UgColors.Green
private val Orange      = Color(0xFFF59E0B)
private val Red         = Color(0xFFEF4444)
private val White       = Color.White
private val Gray        = UgColors.TextDim

enum class PermissionKind { USAGE_ACCESS, VPN, NOTIFICATIONS, BATTERY_OPTIMIZATION }

enum class PermissionStatus { GRANTED, REQUIRED, OPTIONAL }

data class PermissionItem(
    val kind: PermissionKind,
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val status: PermissionStatus,
    val isGranted: Boolean,
    val accentColor: Color
)

/**
 * شاشة الصلاحيات.
 * - Usage Access هي الوحيدة المطلوبة (من غيرها مفيش أي بيانات حقيقية).
 * - الـVPN والإشعارات والبطارية اختيارية، والـVPN بيتطلب وقت تفعيل الحماية.
 */
@Composable
fun PermissionScreen(
    onAllGranted: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var usageAccessGranted by remember { mutableStateOf(PermissionUtils.hasUsageAccessPermission(context)) }
    var vpnPermissionGranted by remember { mutableStateOf(VpnService.prepare(context) == null) }
    var notificationsGranted by remember { mutableStateOf(checkNotificationPermission(context)) }
    var batteryOptimizationDisabled by remember { mutableStateOf(checkBatteryOptimization(context)) }

    // ⭐ إعادة الفحص لما المستخدم يرجع من إعدادات النظام
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                usageAccessGranted = PermissionUtils.hasUsageAccessPermission(context)
                vpnPermissionGranted = VpnService.prepare(context) == null
                notificationsGranted = checkNotificationPermission(context)
                batteryOptimizationDisabled = checkBatteryOptimization(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    val requiredPermissions = listOf(
        PermissionItem(
            kind = PermissionKind.USAGE_ACCESS,
            title = stringResource(R.string.perm_usage_title),
            description = stringResource(R.string.perm_usage_desc),
            icon = Icons.Default.BarChart,
            status = PermissionStatus.REQUIRED,
            isGranted = usageAccessGranted,
            accentColor = Blue
        )
    )

    val optionalPermissions = listOf(
        PermissionItem(
            kind = PermissionKind.NOTIFICATIONS,
            title = stringResource(R.string.perm_notif_title),
            description = stringResource(R.string.perm_notif_desc),
            icon = Icons.Default.NotificationsActive,
            status = PermissionStatus.OPTIONAL,
            isGranted = notificationsGranted,
            accentColor = Orange
        ),
        PermissionItem(
            kind = PermissionKind.VPN,
            title = stringResource(R.string.perm_vpn_title),
            description = stringResource(R.string.perm_vpn_desc),
            icon = Icons.Default.Shield,
            status = PermissionStatus.OPTIONAL,
            isGranted = vpnPermissionGranted,
            accentColor = Purple
        ),
        PermissionItem(
            kind = PermissionKind.BATTERY_OPTIMIZATION,
            title = stringResource(R.string.perm_battery_title),
            description = stringResource(R.string.perm_battery_desc),
            icon = Icons.Default.BatteryFull,
            status = PermissionStatus.OPTIONAL,
            isGranted = batteryOptimizationDisabled,
            accentColor = Green
        )
    )

    val allPermissions = requiredPermissions + optionalPermissions
    val requiredGranted = requiredPermissions.all { it.isGranted }
    val grantedCount = allPermissions.count { it.isGranted }
    val totalCount = allPermissions.size
    val progress = grantedCount.toFloat() / totalCount

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "progress"
    )

    fun grant(permission: PermissionItem) {
        when (permission.kind) {
            PermissionKind.USAGE_ACCESS -> {
                usageAccessLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }

            PermissionKind.VPN -> {
                val intent = VpnService.prepare(context)
                if (intent != null) {
                    vpnPermissionLauncher.launch(intent)
                } else {
                    vpnPermissionGranted = true
                }
            }

            PermissionKind.NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notificationsGranted = true
                }
            }

            PermissionKind.BATTERY_OPTIMIZATION -> {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                try {
                    batteryOptimizationLauncher.launch(intent)
                } catch (e: Exception) {
                    batteryOptimizationLauncher.launch(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(BgGradient1, BgGradient2)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(50.dp))

            HeaderCard(
                grantedCount = grantedCount,
                totalCount = totalCount,
                animatedProgress = animatedProgress,
                allRequiredGranted = requiredGranted
            )

            Spacer(modifier = Modifier.height(24.dp))

            SectionTitle(text = stringResource(R.string.perm_section_required), color = Blue)

            Spacer(modifier = Modifier.height(12.dp))

            requiredPermissions.forEach { permission ->
                EnhancedPermissionCard(permission = permission, onGrantClick = { grant(permission) })
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            SectionTitle(text = stringResource(R.string.perm_section_optional), color = Orange)

            Spacer(modifier = Modifier.height(12.dp))

            optionalPermissions.forEach { permission ->
                EnhancedPermissionCard(permission = permission, onGrantClick = { grant(permission) })
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            ContinueButton(enabled = requiredGranted, onClick = onAllGranted)

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onAllGranted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.perm_skip),
                    color = Gray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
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
                shape = RoundedCornerShape(UgRadius.card),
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
                    colors = listOf(Blue.copy(alpha = 0.4f), Purple.copy(alpha = 0.2f))
                ),
                shape = RoundedCornerShape(UgRadius.card)
            )
            .padding(24.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(colors = listOf(Blue, Purple))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "!", fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.perm_screen_title),
                        color = White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        // ⭐ عزل اتجاه عشان الأرقام تترتب صح جوه نص عربي
                        text = "\u202A" + stringResource(
                            R.string.perm_progress,
                            String.format(java.util.Locale.US, "%d", grantedCount),
                            String.format(java.util.Locale.US, "%d", totalCount)
                        ) + "\u202C",
                        color = BlueLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (allRequiredGranted) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Green.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "✓",
                            color = GreenLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.perm_screen_subtitle),
                color = Gray,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // ⭐ الرقم الكبير كوحدة LTR واحدة عشان "1 / 4" مايتقلبش
                Text(
                    text = "\u202A${String.format(java.util.Locale.US, "%d", grantedCount)} / " +
                        "${String.format(java.util.Locale.US, "%d", totalCount)}\u202C",
                    color = White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = String.format(java.util.Locale.US, "%d%%", percentage),
                    color = Color(0xFFD4A017),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF2A2A33))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFFB8860B), Color(0xFFD4A017), Color(0xFFFFD54F))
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
                shape = RoundedCornerShape(UgRadius.card),
                spotColor = accent.copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(CardDark)
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (permission.isGranted) 0.4f else 0.15f),
                shape = RoundedCornerShape(UgRadius.card)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(4.dp)
                .background(
                    Brush.verticalGradient(colors = listOf(accent, accent.copy(alpha = 0.3f)))
                )
        )

        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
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
                            shape = RoundedCornerShape(UgRadius.card)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = permission.icon,
                        contentDescription = null,
                        tint = permission.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = permission.title,
                            color = White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))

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

@Composable
private fun StatusBadge(isGranted: Boolean, status: PermissionStatus) {
    val (text, color) = when {
        isGranted -> stringResource(R.string.perm_granted_badge) to Green
        status == PermissionStatus.REQUIRED -> stringResource(R.string.perm_required_badge) to Red
        else -> stringResource(R.string.perm_optional_badge) to Orange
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
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            softWrap = false
        )
    }
}

@Composable
private fun GrantedIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Green.copy(alpha = 0.2f), GreenLight.copy(alpha = 0.1f))
                )
            )
            .border(width = 1.dp, color = Green.copy(alpha = 0.3f), shape = RoundedCornerShape(UgRadius.card))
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
                text = stringResource(R.string.perm_granted_badge),
                color = GreenLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GrantButton(accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(colors = listOf(accent, accent.copy(alpha = 0.7f))))
    ) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(UgRadius.card),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.btn_open_settings),
                color = White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "→", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ContinueButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = RoundedCornerShape(UgRadius.card),
                spotColor = Blue.copy(alpha = 0.5f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (enabled) Brush.linearGradient(colors = listOf(Blue, Purple))
                else Brush.linearGradient(colors = listOf(CardLight, CardDark))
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
            shape = RoundedCornerShape(UgRadius.card)
        ) {
            Text(
                text = stringResource(R.string.perm_continue),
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
// HELPERS
// ═══════════════════════════════════════════════
private fun checkNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else true
}

private fun checkBatteryOptimization(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
