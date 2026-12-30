package com.example.usageguard.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.usageguard.ui.design.UgColors

/**
 * أسماء الألوان القديمة — بقت كلها بتشاور على الـ design system (UgColors)
 * عشان مفيش لونين مختلفين في التطبيق.
 */
object AppColors {

    // ── الخلفيات ──
    val Background get() = UgColors.Bg
    val CardBackground get() = UgColors.CardSurface
    val TrackGray get() = UgColors.Track

    // ── الأزرق القديم: اتشال، بقى ذهبي ──
    val AccentBlue get() = UgColors.Gold
    val AccentBlueDark get() = UgColors.Gold
    val NeonBlue get() = UgColors.Gold
    val NeonBlueGlow get() = UgColors.GoldGlow
    val TextLightGray get() = UgColors.TextDim

    // ── النصوص ──
    val TextWhite get() = UgColors.Text
    val TextGray get() = UgColors.TextDim

    // ── الذهبي ──
    val AccentGold get() = UgColors.Gold
    val AccentLight get() = UgColors.GoldLight
    val AccentDark get() = UgColors.Gold

    // ── الحالات ──
    val Green get() = UgColors.Green
    val Orange get() = UgColors.Amber
    val Red get() = UgColors.Red
}
