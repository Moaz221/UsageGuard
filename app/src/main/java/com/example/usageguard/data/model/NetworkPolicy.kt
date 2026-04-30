package com.example.usageguard.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class NetworkPolicy(
    val displayName: String,
    val description: String,
    val icon: ImageVector,
    val color: Color
) {
    ALLOW_ALL(
        "Allow All",
        "Both WiFi and Mobile Data",
        Icons.Default.AllInclusive,
        Color(0xFF4CAF50)
    ),
    WIFI_ONLY(
        "WiFi Only",
        "Block on Mobile Data",
        Icons.Default.Wifi,
        Color(0xFF2196F3)
    ),
    MOBILE_ONLY(
        "Mobile Only",
        "Block on WiFi",
        Icons.Default.SignalCellularAlt,
        Color(0xFFFF9800)
    ),
    BLOCK_ALL(
        "Block All",
        "No internet at all",
        Icons.Default.SignalCellularAlt,
        Color(0xFFF44336)
    );

    companion object {
        fun fromName(name: String): NetworkPolicy {
            return entries.find { it.name == name } ?: ALLOW_ALL
        }
    }
}
