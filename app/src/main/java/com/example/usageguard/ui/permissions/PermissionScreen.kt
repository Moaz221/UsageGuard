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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.clickable
import com.example.usageguard.ui.design.UgCard
import com.example.usageguard.ui.design.UgBar
import androidx.compose.material.icons.filled.ChevronRight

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
    onAllGranted: () -> Unit,
    style: PermissionStyle = PermissionStyle.FLAT_CARDS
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

            when (style) {
                PermissionStyle.HERO -> {
                    // ٤) الصلاحية المطلوبة في كارت بارز، والباقي صفوف صغيرة
                    requiredPermissions.firstOrNull()?.let { hero ->
                        HeroPermissionCard(permission = hero, onGrantClick = { grant(hero) })
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    val rest = requiredPermissions.drop(1) + optionalPermissions
                    if (rest.isNotEmpty()) {
                        SectionTitle(text = stringResource(R.string.perm_section_optional), color = UgColors.Gold)
                        Spacer(modifier = Modifier.height(8.dp))
                        rest.forEach { permission ->
                            CompactPermissionRow(permission = permission, onGrantClick = { grant(permission) })
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
                PermissionStyle.SWITCHES -> {
                    SectionTitle(text = stringResource(R.string.perm_section_required), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(8.dp))
                    UgCard(padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        requiredPermissions.forEachIndexed { index, permission ->
                            if (index > 0) HorizontalDivider(color = UgColors.Line, thickness = 0.6.dp)
                            SwitchPermissionRow(permission = permission, onToggle = { grant(permission) })
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionTitle(text = stringResource(R.string.perm_section_optional), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(8.dp))
                    UgCard(padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        optionalPermissions.forEachIndexed { index, permission ->
                            if (index > 0) HorizontalDivider(color = UgColors.Line, thickness = 0.6.dp)
                            SwitchPermissionRow(permission = permission, onToggle = { grant(permission) })
                        }
                    }
                }
                PermissionStyle.SIMPLE_ROWS -> {
                    SectionTitle(text = stringResource(R.string.perm_section_required), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(6.dp))
                    requiredPermissions.forEach { permission ->
                        SimplePermissionRow(permission = permission, onGrantClick = { grant(permission) })
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionTitle(text = stringResource(R.string.perm_section_optional), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(6.dp))
                    optionalPermissions.forEach { permission ->
                        SimplePermissionRow(permission = permission, onGrantClick = { grant(permission) })
                    }
                }
                PermissionStyle.GROUPED -> {
                    GroupedPermissionSection(
                        title = stringResource(R.string.perm_section_required),
                        permissions = requiredPermissions,
                        onGrant = { grant(it) }
                    )
                    Spacer(Modifier.height(18.dp))
                    GroupedPermissionSection(
                        title = stringResource(R.string.perm_section_optional),
                        permissions = optionalPermissions,
                        onGrant = { grant(it) }
                    )
                }
                PermissionStyle.STEPPER -> {
                    val all = requiredPermissions + optionalPermissions
                    all.forEachIndexed { index, permission ->
                        StepperPermissionRow(
                            number = index + 1,
                            permission = permission,
                            isLast = index == all.lastIndex,
                            onGrantClick = { grant(permission) }
                        )
                    }
                }
                PermissionStyle.GRID -> {
                    val all = requiredPermissions + optionalPermissions
                    all.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { permission ->
                                GridPermissionTile(
                                    permission = permission,
                                    modifier = Modifier.weight(1f),
                                    onGrantClick = { grant(permission) }
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                PermissionStyle.MINIMAL -> {
                    val all = requiredPermissions + optionalPermissions
                    all.forEach { permission ->
                        MinimalPermissionRow(permission = permission, onGrantClick = { grant(permission) })
                    }
                    Spacer(Modifier.height(16.dp))
                    val next = requiredPermissions.firstOrNull { !it.isGranted }
                    if (next != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(UgRadius.inner))
                                .background(UgColors.Gold)
                                .clickable { grant(next) }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.perm_next_cta, next.title),
                                color = UgColors.OnStatus,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                PermissionStyle.FLAT_CARDS -> {
                    SectionTitle(text = stringResource(R.string.perm_section_required), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(8.dp))
                    requiredPermissions.forEach { permission ->
                        EnhancedPermissionCard(permission = permission, onGrantClick = { grant(permission) })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionTitle(text = stringResource(R.string.perm_section_optional), color = UgColors.Gold)
                    Spacer(modifier = Modifier.height(8.dp))
                    optionalPermissions.forEach { permission ->
                        EnhancedPermissionCard(permission = permission, onGrantClick = { grant(permission) })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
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

@Composable
private fun HeaderCard(
    grantedCount: Int,
    totalCount: Int,
    animatedProgress: Float,
    allRequiredGranted: Boolean
) {
    UgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.perm_screen_title),
                color = UgColors.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                // عزل LTR عشان «1 / 4» مايتقلبش في العربي
                text = "\u2066$grantedCount / $totalCount\u2069",
                color = UgColors.Gold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.perm_screen_subtitle),
            color = UgColors.TextDim,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        UgBar(progress = animatedProgress, height = 6.dp)
    }
}


@Composable
private fun EnhancedPermissionCard(
    permission: PermissionItem,
    onGrantClick: () -> Unit
) {
    UgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (permission.isGranted) UgColors.Gold.copy(alpha = 0.12f)
                        else UgColors.Surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = permission.icon,
                    contentDescription = null,
                    tint = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = permission.title,
                    color = UgColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = permission.description,
                    color = UgColors.TextDim,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(UgRadius.pill))
                    .background(
                        if (permission.isGranted) UgColors.Gold.copy(alpha = 0.16f)
                        else UgColors.Surface
                    )
                    .then(
                        if (permission.isGranted) Modifier
                        else Modifier.clickable(onClick = onGrantClick)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (permission.isGranted)
                        stringResource(R.string.perm_granted_badge)
                    else
                        stringResource(R.string.perm_open_settings),
                    color = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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

/** أنماط شاشة الصلاحيات */
enum class PermissionStyle { SIMPLE_ROWS, FLAT_CARDS, SWITCHES, HERO, GROUPED, STEPPER, GRID, MINIMAL }

/** ١) صف بسيط: دايرة + عنوان + وصف + زرار صغير على الشمال، من غير كارت */
@Composable
private fun SimplePermissionRow(permission: PermissionItem, onGrantClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(UgColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = permission.icon,
                contentDescription = null,
                tint = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = permission.title,
                color = UgColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = permission.description,
                color = UgColors.TextDim,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        if (permission.isGranted) {
            Text(
                text = stringResource(R.string.perm_granted_badge),
                color = UgColors.Gold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(UgRadius.pill))
                    .background(UgColors.Gold)
                    .clickable(onClick = onGrantClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.perm_open_settings),
                    color = UgColors.OnStatus,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** ٣) صف بسويتش */
@Composable
private fun SwitchPermissionRow(permission: PermissionItem, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = permission.title,
                color = UgColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = permission.description,
                color = UgColors.TextDim,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(UgColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = permission.icon,
                contentDescription = null,
                tint = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = permission.isGranted,
            onCheckedChange = { if (it) onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = UgColors.OnStatus,
                checkedTrackColor = UgColors.Gold,
                uncheckedThumbColor = UgColors.TextDim,
                uncheckedTrackColor = UgColors.Surface
            )
        )
    }
}

/** ٤) كارت بارز للصلاحية المطلوبة */
@Composable
private fun HeroPermissionCard(permission: PermissionItem, onGrantClick: () -> Unit) {
    UgCard(padding = PaddingValues(18.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(UgColors.Gold.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = permission.icon,
                    contentDescription = null,
                    tint = UgColors.Gold,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = permission.title,
                color = UgColors.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = permission.description,
                color = UgColors.TextDim,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            if (permission.isGranted) {
                Text(
                    text = stringResource(R.string.perm_granted_badge),
                    color = UgColors.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(UgRadius.inner))
                        .background(UgColors.Gold)
                        .clickable(onClick = onGrantClick)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.perm_open_settings),
                        color = UgColors.OnStatus,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** صف صغير للصلاحيات التانية في نمط الكارت البارز */
@Composable
private fun CompactPermissionRow(permission: PermissionItem, onGrantClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(UgRadius.inner))
            .clickable(onClick = onGrantClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(UgColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = permission.icon,
                contentDescription = null,
                tint = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = permission.title,
            color = UgColors.Text,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (permission.isGranted) stringResource(R.string.perm_granted_badge)
            else stringResource(R.string.perm_open_settings),
            color = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** حالة الصلاحية بالعربي: ممنوحة / مطلوبة / غير مطلوبة */
@Composable
private fun permissionStateLabel(permission: PermissionItem): String = when {
    permission.isGranted -> stringResource(R.string.perm_state_granted)
    permission.status == PermissionStatus.REQUIRED -> stringResource(R.string.perm_state_required)
    else -> stringResource(R.string.perm_state_optional)
}

/** أ) قسم مجمّع بصفوف مضغوطة وسهم في الآخر */
@Composable
private fun GroupedPermissionSection(
    title: String,
    permissions: List<PermissionItem>,
    onGrant: (PermissionItem) -> Unit
) {
    Text(
        text = title,
        color = UgColors.Gold,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
    permissions.forEachIndexed { index, permission ->
        if (index > 0) HorizontalDivider(color = UgColors.Line, thickness = 0.6.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { if (!permission.isGranted) onGrant(permission) }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = permission.title,
                    color = UgColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = permission.description,
                    color = UgColors.TextDim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = permissionStateLabel(permission),
                color = if (permission.isGranted) UgColors.Gold else UgColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.material3.Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = UgColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** ب) ستِبر عمودي: أرقام متوصّلة بخط */
@Composable
private fun StepperPermissionRow(
    number: Int,
    permission: PermissionItem,
    isLast: Boolean,
    onGrantClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (permission.isGranted) UgColors.Gold.copy(alpha = 0.18f)
                        else UgColors.Surface
                    )
                    .border(
                        1.dp,
                        if (permission.isGranted) UgColors.Gold else UgColors.Line,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$number",
                    color = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(46.dp)
                        .background(UgColors.Line)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { if (!permission.isGranted) onGrantClick() }
                .padding(bottom = if (isLast) 0.dp else 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = permission.title,
                    color = UgColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = permissionStateLabel(permission),
                    color = if (permission.isGranted) UgColors.Gold else UgColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = permission.description,
                color = UgColors.TextDim,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** ج) شبكة مربعات ٢×٢ */
@Composable
private fun GridPermissionTile(
    permission: PermissionItem,
    modifier: Modifier = Modifier,
    onGrantClick: () -> Unit
) {
    UgCard(
        modifier = modifier.clickable { if (!permission.isGranted) onGrantClick() },
        padding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(UgColors.Surface),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    imageVector = permission.icon,
                    contentDescription = null,
                    tint = if (permission.isGranted) UgColors.Gold else UgColors.TextDim,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = permission.title,
                color = UgColors.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = permissionStateLabel(permission),
                color = if (permission.isGranted) UgColors.Gold else UgColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** د) قائمة بالحد الأدنى: نقطة حالة كبيرة + عنوان + سطر صغير */
@Composable
private fun MinimalPermissionRow(permission: PermissionItem, onGrantClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!permission.isGranted) onGrantClick() }
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (permission.isGranted) UgColors.Gold else UgColors.Line)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = permission.title,
                color = UgColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = permissionStateLabel(permission),
                color = UgColors.TextDim,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
