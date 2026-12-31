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
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.model.DeviceAppUsage
import com.example.usageguard.data.model.DeviceSummary
import com.example.usageguard.data.repository.DeviceLinkError
import com.example.usageguard.data.repository.ProbeResult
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

/** رندر تاب الأجهزة وحالاته — نفس مقاس جهاز حقيقي */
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
        id = "Pixel 8|android",
        name = "Pixel 8",
        platform = "android",
        day = "2026-12-31",
        totalSeconds = 7_320,
        netBytes = 845L * MB,
        apps = listOf(
            DeviceAppUsage("Instagram", 3_120, 410L * MB),
            DeviceAppUsage("YouTube", 1_980, 260L * MB),
            DeviceAppUsage("Chrome", 900, 120L * MB)
        )
    )

    private fun laptop() = DeviceSummary(
        id = "MacBook Pro|macos",
        name = "MacBook Pro",
        platform = "macos",
        day = "2026-12-31",
        totalSeconds = 14_580,
        netBytes = 2_460L * MB,
        apps = listOf(
            DeviceAppUsage("Chrome", 7_200, 1_420L * MB),
            DeviceAppUsage("Slack", 1_800, 320L * MB),
            DeviceAppUsage("Spotify", 1_200, 180L * MB)
        ),
        estimated = true
    )

    private fun secondPhone() = DeviceSummary(
        id = "Galaxy S23|android",
        name = "Galaxy S23",
        platform = "android",
        day = "2026-12-31",
        totalSeconds = 5_400,
        netBytes = 620L * MB,
        apps = listOf(
            DeviceAppUsage("TikTok", 2_400, 380L * MB),
            DeviceAppUsage("WhatsApp", 900, 90L * MB)
        )
    )

    @Test
    fun devicesLinked() = capture("40-devices") {
        // اللابتوب بيرجّع كارت التليفون نفسه ضمن قايمته — لازم يتشال وميبانش مرتين
        DevicesContent(
            state = DevicesState(
                link = DevicesStore.Link("192.168.1.5", 47821, "tok", "Pixel 8|android", "Moaz-Laptop"),
                thisPhone = phone(),
                remoteDevices = listOf(phone(), laptop(), secondPhone()),
                lastSyncMillis = System.currentTimeMillis() - 4 * 60_000L,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesWaitingForData() = capture("56-devices-waiting") {
        DevicesContent(
            state = DevicesState(
                link = DevicesStore.Link("192.168.1.3", 47821, "tok", "SM-M336B|android", "MOAZRAGAB"),
                thisPhone = phone(),
                remoteDevices = listOf(
                    DeviceSummary(
                        id = "MOAZRAGAB|windows",
                        name = "MOAZRAGAB",
                        platform = "windows",
                        day = "2026-12-31",
                        totalSeconds = 0,
                        netBytes = 0,
                        apps = emptyList(),
                        estimated = true
                    )
                ),
                lastSyncMillis = System.currentTimeMillis() - 60_000L,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesNoOthers() = capture("57-devices-no-others") {
        DevicesContent(
            state = DevicesState(
                link = DevicesStore.Link("192.168.1.3", 47821, "tok", "SM-M336B|android", "MOAZRAGAB"),
                thisPhone = phone(),
                remoteDevices = listOf(phone()),
                lastSyncMillis = System.currentTimeMillis() - 60_000L,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesPairing() = capture("41-devices-pair") {
        DevicesContent(
            state = DevicesState(
                thisPhone = phone(),
                hostInput = "192.168.1.3",
                codeInput = "805197",
                pairError = DeviceLinkError.CONNECTION_REFUSED,
                pairErrorDetail = "ConnectException: Connection refused",
                pairErrorLocalIp = "192.168.1.7",
                pairErrorHostIp = "192.168.1.3",
                probe = ProbeResult(
                    reachable = false,
                    reason = DeviceLinkError.CONNECTION_REFUSED,
                    detail = "ConnectException: Connection refused"
                ),
                localIp = "192.168.1.7",
                isOnWifi = true,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesUsbLink() = capture("52-devices-usb") {
        DevicesContent(
            state = DevicesState(
                thisPhone = phone(),
                hostInput = "192.168.42.1",
                codeInput = "",
                localIp = "192.168.1.7",
                isOnWifi = true,
                usbTetherIp = "192.168.42.129",
                usbFoundHosts = listOf("192.168.42.1"),
                usbScanFinished = true,
                usbScanDone = 254,
                usbScanTotal = 254,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesProbeOk() = capture("44-devices-probe-ok") {
        DevicesContent(
            state = DevicesState(
                thisPhone = phone(),
                hostInput = "192.168.1.3",
                codeInput = "805197",
                probe = ProbeResult(reachable = true, httpStatus = 404, bodySnippet = "Not found"),
                localIp = "192.168.1.7",
                isOnWifi = true,
                hasUsageAccess = true
            )
        )
    }

    @Test
    fun devicesNotOnWifi() = capture("45-devices-not-on-wifi") {
        DevicesContent(
            state = DevicesState(
                thisPhone = phone(),
                hostInput = "192.168.1.3",
                codeInput = "805197",
                pairError = DeviceLinkError.NOT_ON_WIFI,
                localIp = null,
                isOnWifi = false,
                hasUsageAccess = true
            )
        )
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
