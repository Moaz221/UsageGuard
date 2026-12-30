package com.example.usageguard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.repository.DailyUsageData
import com.example.usageguard.data.repository.MonthlyUsageData
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.statistics.StatisticsState
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/**
 * نفس شاشة الإحصائيات بمقاس جهاز حقيقي (411×914dp) وبيانات مليانة:
 * ٣٠ يوم + ٣ شهور + أعلى ٣ أيام + أرقام كبيرة. measure + layout كامل.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h914dp-xxhdpi")
class StatisticsRealSizeTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun day(offsetDays: Int, mb: Long) = DailyUsageData(
        date = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offsetDays) }.timeInMillis,
        mobileBytes = mb * 1024 * 1024,
        wifiBytes = mb * 1024 * 1024 / 2,
        totalBytes = mb * 1024 * 1024 + mb * 1024 * 1024 / 2
    )

    @Test
    fun opensWithFullDataAtRealSize() {
        val vm = StatisticsViewModel(app)
        val today = Calendar.getInstance()
        val days = (0 until 30).map { day(it, 512L + it * 40L) }
        val state = StatisticsState(
            selectedYear = today.get(Calendar.YEAR),
            selectedMonth = today.get(Calendar.MONTH),
            selectedMonthName = "ديسمبر 2026",
            dailyUsageList = days,
            monthTotalBytes = days.sumOf { it.totalBytes },
            monthMobileBytes = days.sumOf { it.mobileBytes },
            monthWifiBytes = days.sumOf { it.wifiBytes },
            last3Months = listOf(
                MonthlyUsageData(2026, 9, 12_000_000_000, 4_000_000_000, 16_000_000_000, 30),
                MonthlyUsageData(2026, 10, 14_000_000_000, 5_000_000_000, 19_000_000_000, 31),
                MonthlyUsageData(2026, 11, 18_000_000_000, 7_000_000_000, 25_000_000_000, 30)
            ),
            topUsageDays = days.sortedByDescending { it.totalBytes }.take(3),
            changePercentage = 31.5,
            isIncrease = true,
            isLoading = false
        )

        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    StatisticsScreen(viewModel = vm, previewState = state)
                }
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        println("STATS-REAL-OK rendered")
    }
}
