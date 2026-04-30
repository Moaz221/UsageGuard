package com.example.usageguard.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ⭐ ColorScheme موحد للتطبيق - مش بيتأثر بـ wallpaper المستخدم
private val UsageGuardColorScheme = darkColorScheme(
    // الألوان الأساسية - الذهبي هو هوية التطبيق
    primary = AppColors.AccentGold,
    onPrimary = AppColors.Background,
    primaryContainer = AppColors.AccentDark,
    onPrimaryContainer = AppColors.TextWhite,

    // ألوان ثانوية
    secondary = AppColors.AccentBlue,
    onSecondary = AppColors.TextWhite,
    secondaryContainer = AppColors.AccentBlueDark,
    onSecondaryContainer = AppColors.TextWhite,

    // ألوان ثلاثية (للتنوع)
    tertiary = AppColors.AccentLight,
    onTertiary = AppColors.Background,

    // الخلفيات
    background = AppColors.Background,
    onBackground = AppColors.TextWhite,
    surface = AppColors.CardBackground,
    onSurface = AppColors.TextWhite,
    surfaceVariant = AppColors.TrackGray,
    onSurfaceVariant = AppColors.TextGray,

    // ألوان الحالات
    error = AppColors.Red,
    onError = AppColors.TextWhite,

    // الـ outline (للـ borders)
    outline = AppColors.TrackGray,
    outlineVariant = AppColors.TrackGray
)

@Composable
fun UsageGuardTheme(
    // ⭐ شيلنا darkTheme parameter لأن التطبيق dark دايماً
    // ⭐ شيلنا dynamicColor عشان نحافظ على هوية التطبيق
    content: @Composable () -> Unit
) {
    val colorScheme = UsageGuardColorScheme

    // ⭐ تظبيط الـ Status Bar ليكون بنفس لون الخلفية
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = AppColors.Background.toArgb()
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}