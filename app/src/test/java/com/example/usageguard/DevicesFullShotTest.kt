package com.example.usageguard

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.devices.DevicesContent
import com.example.usageguard.ui.devices.DevicesState
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** تاب الأجهزة كامل بارتفاع كبير عشان يبان آخر الشاشة («أكتر حجات بتستهلك نت») */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h1500dp-xxhdpi")
class DevicesFullShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val MB = 1024L * 1024L

    @Test
    fun devicesFull() {
        val phone = DeviceSummary(
            id = "Pixel 8|android", name = "Pixel 8", platform = "android", day = "2026-12-31",
            totalSeconds = 7_320, netBytes = 845L * MB,
            apps = listOf(
                DeviceAppUsage("Instagram", 3_120, 410L * MB),
                DeviceAppUsage("YouTube", 1_980, 260L * MB),
                DeviceAppUsage("Chrome", 900, 120L * MB)
            )
        )
        val laptop = DeviceSummary(
            id = "MacBook Pro|macos", name = "MacBook Pro", platform = "macos", day = "2026-12-31",
            totalSeconds = 14_580, netBytes = 2_460L * MB,
            apps = listOf(
                DeviceAppUsage("Chrome", 7_200, 1_420L * MB),
                DeviceAppUsage("Slack", 1_800, 320L * MB, estimated = true),
                DeviceAppUsage("Spotify", 1_200, 180L * MB)
            ),
            estimated = true
        )
        val second = DeviceSummary(
            id = "Galaxy S23|android", name = "Galaxy S23", platform = "android", day = "2026-12-31",
            totalSeconds = 5_400, netBytes = 620L * MB,
            apps = listOf(
                DeviceAppUsage("TikTok", 2_400, 380L * MB),
                DeviceAppUsage("WhatsApp", 900, 90L * MB)
            )
        )
        val state = DevicesState(
            link = DevicesStore.Link("192.168.1.5", 47821, "tok", "Pixel 8|android", "Moaz-Laptop"),
            thisPhone = phone,
            remoteDevices = listOf(laptop, second),
            lastSyncMillis = System.currentTimeMillis() - 4 * 60_000L,
            hasUsageAccess = true
        )

        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Box(Modifier.fillMaxSize().background(UgColors.Bg)) { DevicesContent(state = state) }
                }
            }
        }
        rule.mainClock.advanceTimeBy(64)
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()

        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/workspace/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "43-devices-full.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
