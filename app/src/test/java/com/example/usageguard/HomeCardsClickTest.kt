package com.example.usageguard

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.dashboard.DashboardHome
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** دوس حقيقي على كروت الرئيسية: هل الكارت بيدي أكشن ولا لأ؟ */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h1500dp-xxhdpi")
class HomeCardsClickTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(onApps: () -> Unit, onStats: () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Box(Modifier.fillMaxSize()) {
                        DashboardHome(
                            state = SampleData.dashboard(),
                            todaySummary = SampleData.todaySummary(),
                            hasPermission = true,
                            isOnMobileData = false,
                            onVpnToggle = {},
                            onBlockTopApp = {},
                            onRequestPermission = {},
                            onRefresh = {},
                            onOpenInsights = {},
                            onOpenAchievements = {},
                            onOpenApps = onApps,
                            onOpenStats = onStats
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun topAppsCardTakesATap() {
        var apps = 0
        render(onApps = { apps++ }, onStats = {})
        rule.onNodeWithText("مين بياكل الباقة").performScrollTo().performClick()
        rule.waitForIdle()
        println("HOME tap topApps -> onOpenApps calls=$apps")
        assertEquals("كارت «مين بياكل الباقة» مابيديش أكشن", 1, apps)
    }

    @Test
    fun weekChartCardTakesATap() {
        var stats = 0
        render(onApps = {}, onStats = { stats++ })
        rule.onNodeWithText("توزيع النت").performScrollTo().performClick()
        rule.waitForIdle()
        println("HOME tap split -> onOpenStats calls=$stats")
        assertEquals("كارت آخر 7 أيام مابيديش أكشن", 1, stats)
    }
}
