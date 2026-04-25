package com.example.usageguard.ui.permissions

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.utils.PermissionUtils

// ⭐ ألوان موحّدة
private val BgDark = Color(0xFF121212)
private val CardDark = Color(0xFF1E1E2E)
private val Blue = Color(0xFF00B4FF)
private val Green = Color(0xFF4CAF50)
private val Orange = Color(0xFFFF9800)
private val White = Color.White
private val Gray = Color(0xFF9E9E9E)

// ⭐ نموذج الصلاحية
data class PermissionItem(
    val title: String,
    val description: String,
    val emoji: String,
    val isGranted: Boolean
)

@Composable
fun PermissionScreen(
    onAllGranted: () -> Unit
) {
    val context = LocalContext.current

    // ⭐ حالة الصلاحيات
    var usageAccessGranted by remember {
        mutableStateOf(PermissionUtils.hasUsageAccessPermission(context))
    }

    var vpnPermissionGranted by remember { mutableStateOf(true) }

    // ⭐ طلب إذن Usage Access من الإعدادات
    val usageAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // لما المستخدم يرجع من الإعدادات، نتحقق تاني
        usageAccessGranted = PermissionUtils.hasUsageAccessPermission(context)

        if (usageAccessGranted) {
            onAllGranted()
        }
    }

    // ⭐ طلب إذن VPN
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        vpnPermissionGranted = result.resultCode == Activity.RESULT_OK
    }

    // ⭐ قائمة الصلاحيات
    val permissions = listOf(
        PermissionItem(
            title = "Usage Access",
            description = "Monitor how much data each app uses on your device",
            emoji = "📊",
            isGranted = usageAccessGranted
        ),
        PermissionItem(
            title = "VPN Access",
            description = "Block specific apps from using the internet (Kill Switch)",
            emoji = "🛡️",
            isGranted = vpnPermissionGranted
        )
    )

    // ⭐ هل كل الصلاحيات مقبولة؟
    val allGranted = permissions.all { it.isGranted }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(80.dp))

            // ⭐ الأيقونة العلوية
            Text(
                text = "🔐",
                fontSize = 64.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ⭐ العنوان
            Text(
                text = "Permissions Required",
                color = White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ⭐ الوصف
            Text(
                text = "To protect your data plan, we need access to monitor app usage and control internet access",
                color = Gray,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            // ⭐ كروت الصلاحيات
            permissions.forEach { permission ->
                PermissionCard(
                    permission = permission,
                    onGrantClick = {
                        when {
                            // لو Usage Access مش م granting
                            !permission.isGranted && permission.title == "Usage Access" -> {
                                val intent = Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                usageAccessLauncher.launch(intent)
                            }

                            // لو VPN Permission مش granted
                            !permission.isGranted && permission.title == "VPN Access" -> {
                                val intent = VpnService.prepare(context)
                                if (intent != null) {
                                    vpnPermissionLauncher.launch(intent)
                                }
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ⭐ زرار Skip (لو عايز يكمّل بدون صلاحيات)
            Button(
                onClick = { onAllGranted() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2A2A3E)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Skip for now",
                    color = Gray,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ⭐ زرار Continue (يظهر بس لما الصلاحيات تتفعّل)
            if (allGranted) {
                Button(
                    onClick = onAllGranted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Continue ✅",
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            } else {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// ⭐ كارت الصلاحية الواحدة
@Composable
private fun PermissionCard(
    permission: PermissionItem,
    onGrantClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = CardDark
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ⭐ الإيموجي
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = if (permission.isGranted)
                            Green.copy(alpha = 0.15f)
                        else
                            Orange.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = permission.emoji,
                    fontSize = 26.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // ⭐ النصوص
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = permission.title,
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = permission.description,
                    color = Gray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // ⭐ الحالة أو الزرار
            if (permission.isGranted) {
                Box(
                    modifier = Modifier
                        .background(
                            color = Green.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(50.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "✅ Granted",
                        color = Green,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onGrantClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue
                    ),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = "Grant",
                        color = White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}