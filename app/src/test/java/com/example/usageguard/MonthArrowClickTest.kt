package com.example.usageguard

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.statistics.StatisticsViewModel
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** دوس حقيقي على أسهم الشهر: هل الشهر المعروض بيتغير على الشاشة؟ */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class MonthArrowClickTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun labelText(): String =
        rule.onNodeWithTag("month_label")
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .joinToString("") { it.text }

    @Test
    fun tappingPreviousArrowChangesTheMonthOnScreen() {
        lateinit var vm: StatisticsViewModel
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    vm = androidx.lifecycle.viewmodel.compose.viewModel()
                    StatisticsScreen(viewModel = vm, onBack = {}, previewState = null)
                }
            }
        }
        rule.waitForIdle()
        val before = vm.state.value.selectedMonthName
        val shownBefore = labelText()
        rule.onNodeWithTag("month_prev").assertIsDisplayed()
        rule.onNodeWithTag("month_prev").performClick()
        rule.waitForIdle()
        val after = vm.state.value.selectedMonthName
        val shownAfter = labelText()
        println("CLICK state before=[$before] after=[$after] screen before=[$shownBefore] screen after=[$shownAfter]")
        assertNotEquals("دوس السهم ماغيرش حالة الشهر", before, after)
        assertNotEquals("الشهر اتغير في الحالة بس مش على الشاشة", shownBefore, shownAfter)
    }
}
