package com.example.usageguard.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.usageguard.ui.design.CairoFamily
import com.example.usageguard.ui.design.UgColors

/** سكيم واحد للتطبيق: دارك + ذهبي. مفيش dynamic color. */
private val UsageGuardColorScheme = darkColorScheme(
    primary = UgColors.Gold,
    onPrimary = UgColors.OnStatus,
    primaryContainer = UgColors.GoldSoft,
    onPrimaryContainer = UgColors.GoldLight,

    secondary = UgColors.Gold,
    onSecondary = UgColors.OnStatus,
    secondaryContainer = UgColors.GoldSoft,
    onSecondaryContainer = UgColors.GoldLight,

    tertiary = UgColors.GoldLight,
    onTertiary = UgColors.OnStatus,

    background = UgColors.Bg,
    onBackground = UgColors.Text,
    surface = UgColors.CardSurface,
    onSurface = UgColors.Text,
    surfaceVariant = UgColors.Track,
    onSurfaceVariant = UgColors.TextDim,

    error = UgColors.Red,
    onError = UgColors.Text,

    outline = UgColors.Line,
    outlineVariant = UgColors.Line
)

/** تايبوغرافي واحد: Cairo في كل حاجة */
private fun cairo(size: Int, weight: FontWeight, line: Int) = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

val Typography = Typography(
    displayLarge = cairo(40, FontWeight.Bold, 46),
    displayMedium = cairo(34, FontWeight.Bold, 40),
    displaySmall = cairo(28, FontWeight.Bold, 34),
    headlineLarge = cairo(24, FontWeight.Bold, 30),
    headlineMedium = cairo(22, FontWeight.Bold, 28),
    headlineSmall = cairo(20, FontWeight.Bold, 26),
    titleLarge = cairo(18, FontWeight.Bold, 24),
    titleMedium = cairo(15, FontWeight.SemiBold, 21),
    titleSmall = cairo(13, FontWeight.SemiBold, 18),
    bodyLarge = cairo(14, FontWeight.Normal, 21),
    bodyMedium = cairo(12, FontWeight.Normal, 18),
    bodySmall = cairo(11, FontWeight.Normal, 16),
    labelLarge = cairo(13, FontWeight.Bold, 18),
    labelMedium = cairo(11, FontWeight.SemiBold, 16),
    labelSmall = cairo(10, FontWeight.Medium, 14)
)

@Composable
fun UsageGuardTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = UgColors.Bg.toArgb()
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = UsageGuardColorScheme,
        typography = Typography,
        content = content
    )
}
