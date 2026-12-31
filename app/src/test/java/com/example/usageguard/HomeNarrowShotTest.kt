package com.example.usageguard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.dashboard.DashboardHome
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** الهوم على أضيق عرض معقول (320dp): بنتأكد إن مفيش كارت بيتقطع أو بيفيض */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w320dp-h1800dp-xhdpi")
class HomeNarrowShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun homeNarrow() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Box(Modifier.fillMaxSize().background(UgColors.Bg)) {
                        DashboardHome(
                            state = SampleData.dashboard(),
                            todaySummary = SampleData.todaySummary(),
                            hasPermission = true,
                            isOnMobileData = true,
                            onVpnToggle = {},
                            onBlockTopApp = {},
                            onRequestPermission = {},
                            onRefresh = {},
                            onOpenInsights = {},
                            onOpenAchievements = {},
                            onOpenApps = {}
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/workspace/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "62-home-narrow.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
