package com.example.usageguard

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.PreferenceManager
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** رندر شاشات الترحيب الأربعة بالعربي من التطبيق نفسه (مش mock) */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class OnboardingShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(400)
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val view = rule.activity.window.decorView
        val w = if (view.width > 0) view.width else 1233
        val h = if (view.height > 0) view.height else 2673
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        val dir = File("/workspace/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("SHOT $name ${w}x$h")
    }

    @Test
    fun onboardingPages() {
        runBlocking { PreferenceManager(app).resetIntro() }
        rule.activityRule.scenario.recreate()
        rule.mainClock.autoAdvance = false

        rule.mainClock.advanceTimeBy(1600)
        rule.waitForIdle()
        shot("10-onboarding-1")

        repeat(3) { i ->
            rule.onNodeWithText("التالي").performClick()
            rule.mainClock.advanceTimeBy(1000)
            rule.waitForIdle()
            shot("1${i + 1}-onboarding-${i + 2}")
        }
    }
}
