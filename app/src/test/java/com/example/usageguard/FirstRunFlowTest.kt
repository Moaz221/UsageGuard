package com.example.usageguard

import android.app.Application
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.PreferenceManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * المسار الحقيقي للتطبيق: ترحيب → زرار «التالي» × ٣ → «ابدأ الآن» → شاشة الصلاحيات،
 * والتأكد إن العلم اتحفظ فبالتالي التطبيق مش هيرجع للترحيب تاني.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class FirstRunFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun settle(ms: Long = 800) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    private fun exists(text: String): Boolean =
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun getStartedLeavesOnboarding() {
        runBlocking { PreferenceManager(app).resetIntro() }
        rule.activityRule.scenario.recreate()
        rule.mainClock.autoAdvance = false

        // سبلاش ٢٥٠ مللي + قراءة الإعدادات
        settle(1500)

        assertTrue("شاشة الترحيب مظهرتش", exists("اعرف بياناتك بتروح فين"))

        // ٣ صفحات «التالي» نوصل لآخر صفحة
        repeat(3) {
            rule.onNodeWithText("التالي").performClick()
            settle(900)
        }
        assertTrue("آخر صفحة ترحيب مظهرتش", exists("حماية البيانات"))

        // الزرار اللي كان ميت
        rule.onNodeWithText("ابدأ الآن").performClick()
        settle(1200)

        val saved = runBlocking { PreferenceManager(app).isOnboardingCompleted.first() }
        val texts = rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString("|") }
        println("AFTER-CLICK saved=$saved texts=$texts")
        java.io.File("/tmp/flow-diag.txt").writeText("saved=$saved\ntexts=$texts\n")

        assertTrue("الزرار مابعدّاش لشاشة الصلاحيات", exists("صلاحية استخدام التطبيقات"))
        assertTrue("علم الترحيب ماتحفظش", saved)
    }
    /** تشغيل تاني بعد ما الترحيب والصلاحيات خلصوا: لازم يفتح على الداشبورد مش الترحيب */
    @Test
    fun secondLaunchSkipsOnboarding() {
        runBlocking {
            val pm = PreferenceManager(app)
            pm.saveOnboardingCompleted()
            pm.savePermissionCompleted()
        }
        rule.mainClock.autoAdvance = false
        rule.activityRule.scenario.recreate()
        settle(1800)

        val texts = rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString("|") }
        java.io.File("/tmp/flow-diag2.txt").writeText("texts=$texts\n")

        assertTrue("الترحيب رجع تاني بعد ما اتعمل", !exists("اعرف بياناتك بتروح فين"))
        assertTrue("الداشبورد مظهرش", texts.any { it.contains("الباقة") || it.contains("حارس") || it.contains("الاستهلاك") })
    }

}
