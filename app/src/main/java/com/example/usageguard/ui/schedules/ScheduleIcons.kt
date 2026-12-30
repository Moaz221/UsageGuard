package com.example.usageguard.ui.schedules

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * ⭐ أيقونات الجداول بدل الإيموجي.
 * الدالة بتفهم القيم القديمة (الإيموجي المحفوظ في بيانات المستخدم) والمفاتيح الجديدة،
 * فأي جدول قديم بيتعرض بأيقونة من غير أي ترحيل.
 */
object ScheduleIcons {

    /** المفاتيح اللي بتتخزن في ScheduleRule.emoji من النسخة الجديدة */
    val pickerKeys = listOf(
        "clock", "moon", "book", "work", "sleep", "games", "phone", "movie",
        "food", "car", "gym", "calm", "music", "read", "laptop", "run",
        "cafe", "target", "sunrise", "sunset", "night", "star", "fire", "cold"
    )

    fun icon(key: String): ImageVector = when (key) {
        // مفاتيح جديدة
        "clock" -> Icons.Default.AccessTime
        "moon", "night" -> Icons.Default.Bedtime
        "book", "read" -> Icons.Default.Book
        "work" -> Icons.Default.Work
        "sleep" -> Icons.Default.Bedtime
        "games" -> Icons.Default.SportsEsports
        "phone" -> Icons.Default.PhoneAndroid
        "movie" -> Icons.Default.Movie
        "food" -> Icons.Default.Restaurant
        "car" -> Icons.Default.DirectionsCar
        "gym" -> Icons.Default.FitnessCenter
        "calm" -> Icons.Default.SelfImprovement
        "music" -> Icons.Default.Headphones
        "laptop" -> Icons.Default.Laptop
        "run" -> Icons.Default.FitnessCenter
        "cafe" -> Icons.Default.LocalCafe
        "target" -> Icons.Default.CalendarToday
        "sunrise" -> Icons.Default.WbSunny
        "sunset" -> Icons.Default.Nightlight
        "star" -> Icons.Default.Star
        "fire" -> Icons.Default.Whatshot
        "cold" -> Icons.Default.AcUnit

        // إيموجي قديم محفوظ في بيانات المستخدم
        "⏰" -> Icons.Default.AccessTime
        "🌙", "🌃", "🛌" -> Icons.Default.Bedtime
        "📚", "📖" -> Icons.Default.Book
        "💼" -> Icons.Default.Work
        "🎮" -> Icons.Default.SportsEsports
        "📱" -> Icons.Default.PhoneAndroid
        "🎬" -> Icons.Default.Movie
        "🍽️", "☕" -> Icons.Default.Restaurant
        "🚗" -> Icons.Default.DirectionsCar
        "💪", "🏃" -> Icons.Default.FitnessCenter
        "🧘" -> Icons.Default.SelfImprovement
        "🎵" -> Icons.Default.Headphones
        "💻" -> Icons.Default.Laptop
        "🎯" -> Icons.Default.CalendarToday
        "🌅", "🌆" -> Icons.Default.WbSunny
        "⭐" -> Icons.Default.Star
        "🔥" -> Icons.Default.Whatshot
        "❄️" -> Icons.Default.AcUnit

        // أي حاجة غير معروفة
        else -> Icons.Default.AccessTime
    }
}
