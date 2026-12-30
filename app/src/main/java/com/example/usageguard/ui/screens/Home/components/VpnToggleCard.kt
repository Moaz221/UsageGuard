package com.example.usageguard.ui.screens.Home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.design.UgRadius
import androidx.compose.ui.unit.sp

enum class VpnMode {
    OFF,
    SMART_MODE,
    NETWORK_CONTROL,
    MANUAL_BLOCK
}

@Composable
fun VpnToggleCard(
    isVpnActive: Boolean,
    smartModeEnabled: Boolean,
    networkControlActiveCount: Int,
    manualBlockedCount: Int,
    onVpnToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val mode = when {
        !isVpnActive -> VpnMode.OFF
        smartModeEnabled -> VpnMode.SMART_MODE
        networkControlActiveCount > 0 -> VpnMode.NETWORK_CONTROL
        manualBlockedCount > 0 -> VpnMode.MANUAL_BLOCK
        else -> VpnMode.OFF
    }

    val (title, subtitle, icon, color) = when (mode) {
        VpnMode.OFF -> Quad(
            "Shield Off",
            "Tap to activate protection",
            Icons.Default.PowerSettingsNew,
            Color(0xFF6B7280)
        )
        VpnMode.SMART_MODE -> Quad(
            "Smart Mode Active",
            "Blocking all except active app",
            Icons.Default.AutoAwesome,
            Color(0xFFFF9800)
        )
        VpnMode.NETWORK_CONTROL -> Quad(
            "Network Control Active",
            "$networkControlActiveCount apps with rules",
            Icons.Default.Wifi,
            UgColors.Gold
        )
        VpnMode.MANUAL_BLOCK -> Quad(
            "Shield Active",
            "$manualBlockedCount apps blocked",
            Icons.Default.Shield,
            Color(0xFF10B981)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isVpnActive) {
                    Brush.linearGradient(
                        colors = listOf(
                            color.copy(alpha = 0.18f),
                            color.copy(alpha = 0.08f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1F2937), Color(0xFF111827))
                    )
                }
            )
            .border(
                width = 1.dp,
                color = color.copy(alpha = if (isVpnActive) 0.4f else 0.15f),
                shape = RoundedCornerShape(UgRadius.card)
            ),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(UgRadius.card)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // أيقونة كبيرة
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isVpnActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            // Pulsing dot
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = UgColors.TextDim,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = isVpnActive,
                    onCheckedChange = onVpnToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = color,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF374151)
                    )
                )
            }

            // معلومات إضافية لما VPN شغال
            if (isVpnActive && mode != VpnMode.OFF) {
                Spacer(modifier = Modifier.height(14.dp))
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (mode) {
                            VpnMode.SMART_MODE -> "Auto-detecting current app"
                            VpnMode.NETWORK_CONTROL -> "Per-app WiFi/Mobile rules"
                            VpnMode.MANUAL_BLOCK -> "Manual block list active"
                            else -> ""
                        },
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// Helper data class
private data class Quad(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color
)
