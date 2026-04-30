package com.example.usageguard.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppCategory(
    val displayName: String,
    val emoji: String,
    val icon: ImageVector,
    val color: Color,
    val description: String
) {
    SOCIAL_MEDIA(
        "Social Media",
        "📱",
        Icons.Default.Group,
        Color(0xFFE91E63),
        "Instagram, TikTok, Facebook, etc."
    ),
    VIDEO_STREAMING(
        "Video & Streaming",
        "🎬",
        Icons.Default.PlayCircle,
        Color(0xFFFF5722),
        "YouTube, Netflix, Disney+"
    ),
    GAMES(
        "Games",
        "🎮",
        Icons.Default.SportsEsports,
        Color(0xFF9C27B0),
        "PUBG, Free Fire, Mobile games"
    ),
    COMMUNICATION(
        "Communication",
        "💬",
        Icons.Default.Chat,
        Color(0xFF4CAF50),
        "WhatsApp, Telegram, Messages"
    ),
    WORK(
        "Work & Productivity",
        "💼",
        Icons.Default.Work,
        Color(0xFF2196F3),
        "Teams, Slack, Office, Email"
    ),
    SHOPPING(
        "Shopping",
        "🛒",
        Icons.Default.ShoppingCart,
        Color(0xFFFF9800),
        "Amazon, Noon, AliExpress"
    ),
    BROWSER(
        "Browsers",
        "🌐",
        Icons.Default.Language,
        Color(0xFF00BCD4),
        "Chrome, Firefox, Opera"
    ),
    MUSIC(
        "Music & Audio",
        "🎵",
        Icons.Default.MusicNote,
        Color(0xFF673AB7),
        "Spotify, Anghami, SoundCloud"
    ),
    NEWS(
        "News & Reading",
        "📰",
        Icons.Default.Article,
        Color(0xFF795548),
        "News apps, RSS readers"
    ),
    EDUCATION(
        "Education",
        "📚",
        Icons.Default.School,
        Color(0xFF3F51B5),
        "Duolingo, Khan Academy, Coursera"
    ),
    FINANCE(
        "Finance & Banking",
        "🏦",
        Icons.Default.AccountBalance,
        Color(0xFF009688),
        "Banking apps, Wallet"
    ),
    NAVIGATION(
        "Maps & Navigation",
        "🗺️",
        Icons.Default.Map,
        Color(0xFF8BC34A),
        "Maps, Uber, Careem"
    ),
    PHOTO_VIDEO(
        "Photo & Video",
        "📷",
        Icons.Default.PhotoCamera,
        Color(0xFFFFC107),
        "Camera, Gallery, Editors"
    ),
    HEALTH(
        "Health & Fitness",
        "💪",
        Icons.Default.FitnessCenter,
        Color(0xFFF44336),
        "Fitness, Health trackers"
    ),
    SYSTEM(
        "System",
        "⚙️",
        Icons.Default.Settings,
        Color(0xFF607D8B),
        "System apps & services"
    ),
    OTHER(
        "Other",
        "📦",
        Icons.Default.Apps,
        Color(0xFF9E9E9E),
        "Uncategorized apps"
    );

    companion object {
        fun fromName(name: String): AppCategory {
            return entries.find { it.name == name } ?: OTHER
        }
    }
}
