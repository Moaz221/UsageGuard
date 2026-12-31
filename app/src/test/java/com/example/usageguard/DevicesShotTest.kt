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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.ui.dashboard.UgFloatingNavBar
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

/** رندر تاب الأجهزة في وضع السيرفر */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class DevicesShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val MB = 1024L * 1024L

    private fun capture(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Box(Modifier.fillMaxSize().background(UgColors.Bg)) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(64)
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
    }

    private fun phone() = DeviceSummary(
        id = "SM-M336B|android", name = "SM-M336B", platform = "android", day = "2026-12-31",
        totalSeconds = 14_880, netBytes = 502L * MB,
        apps = listOf(DeviceAppUsage("Telegram", 3_000, 300L * MB))
    )

    private fun laptop() = DeviceSummary(
        id = "MOAZRAGAB|windows", name = "MOAZRAGAB", platform = "windows", day = "2026-12-31",
        totalSeconds = 10_800, netBytes = 1_200L * MB,
        apps = listOf(
            DeviceAppUsage("Chrome", 7_200, 900L * MB),
            DeviceAppUsage("Slack", 1_800, 220L * MB),
            DeviceAppUsage("Spotify", 1_200, 80L * MB)
        ),
        estimated = true
    )

    private fun serverState(
        enabled: Boolean = true,
        remotes: List<DeviceSummary> = listOf(laptop())
    ) = DevicesState(
        serverEnabled = enabled,
        serverRunning = enabled,
        code = "900487",
        codeSecondsLeft = 452,
        phoneAddress = "192.168.1.7:47821",
        localIp = "192.168.1.7",
        isOnWifi = true,
        thisPhone = phone(),
        remoteDevices = remotes,
        lastSyncMillis = System.currentTimeMillis() - 3 * 60_000L,
        hasUsageAccess = true
    )

    @Test
    fun serverCard() = capture("58-devices-server") { DevicesContent(state = serverState()) }

    @Test
    fun serverOff() = capture("59-devices-server-off") {
        DevicesContent(state = serverState(enabled = false).copy(code = "000000"))
    }

    @Test
    fun devicesLinked() = capture("40-devices") {
        DevicesContent(state = serverState(remotes = listOf(phone(), laptop(), laptop())))
    }

    @Test
    fun devicesWaitingForData() = capture("56-devices-waiting") {
        DevicesContent(
            state = serverState(
                remotes = listOf(
                    DeviceSummary("MOAZRAGAB|windows", "MOAZRAGAB", "windows", "2026-12-31", 0, 0, estimated = true)
                )
            )
        )
    }

    @Test
    fun devicesNoPerAppNet() = capture("61-devices-no-per-app-net") {
        DevicesContent(
            state = serverState(
                remotes = listOf(
                    DeviceSummary(
                        id = "MOAZRAGAB|windows", name = "MOAZRAGAB", platform = "windows",
                        day = "2026-12-31", totalSeconds = 10_800, netBytes = 1_200L * MB,
                        apps = listOf(
                            DeviceAppUsage("Chrome", 7_200, 0L),
                            DeviceAppUsage("Slack", 1_800, 0L),
                            DeviceAppUsage("Spotify", 1_200, 0L)
                        ),
                        estimated = false,
                        networkPerApp = false
                    )
                )
            )
        )
    }

    @Test
    fun devicesNoOthers() = capture("57-devices-no-others") {
        DevicesContent(state = serverState(remotes = listOf(phone())))
    }

    @Test
    fun navBarFiveItems() = capture("42-nav-five") {
        Box(Modifier.fillMaxSize()) {
            UgFloatingNavBar(
                selectedIndex = 3,
                onItemClick = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
