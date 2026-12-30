package com.example.usageguard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** بيفتح شاشة الإحصائيات بالـViewModel الحقيقي عشان نمسك أي كراش بمسار استثناء كامل */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class StatisticsCrashTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun opensWithoutCrash() {
        val vm = StatisticsViewModel(app)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    StatisticsScreen(viewModel = vm)
                }
            }
        }
        rule.mainClock.advanceTimeBy(1200)
        rule.waitForIdle()
        println("STATS-OPENED state=${vm.state.value}")
    }
}
