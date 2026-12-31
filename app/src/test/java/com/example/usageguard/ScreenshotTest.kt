package com.example.usageguard

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.apps.AppsScreen
import com.example.usageguard.ui.apps.AppsViewModel
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.permissions.PermissionScreen
import com.example.usageguard.ui.settings.SettingsScreen
import com.example.usageguard.ui.settings.SettingsViewModel
import com.example.usageguard.ui.statistcs.StatisticsScreen
import com.example.usageguard.ui.statistics.StatisticsViewModel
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app: Application get() = RuntimeEnvironment.getApplication()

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

    @Test
    fun dashboard() = capture("01-dashboard") { ShotDashboard() }

    @Test
    fun dashboardToday() = capture("51-dashboard-after") { ShotDashboard() }

    @Test
    fun homeNew() = capture("54-home-new") { ShotDashboard() }

    @Test
    fun homeWifiTab() = capture("60-home-wifi") { ShotDashboard(initialNetworkTab = 1) }

    @Test
    fun notifAr() {
        com.example.usageguard.utils.AppLocale.set(app, com.example.usageguard.utils.AppLocale.ARABIC)
        com.example.usageguard.utils.NotificationHelper(app)
            .showLimitWarningNotification(usedGB = 1.7, limitGB = 2.0, threshold = 85)
        val nm = app.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val n = org.robolectric.Shadows.shadowOf(nm).allNotifications.last()
        val title = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        val big = n.extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT)?.toString() ?: text
        capture("notif-ar-card") { ShotNotifCard(title, text, big) }
    }

    @Test
    fun statistics() = capture("02-statistics") {
        StatisticsScreen(viewModel = StatisticsViewModel(app), onBack = {})
    }

    @Test
    fun apps() = capture("03-apps") { AppsScreen(viewModel = AppsViewModel(app)) }

    @Test
    fun settings() = capture("04-settings") { SettingsScreen(viewModel = SettingsViewModel(app)) }

    @Test
    fun achievements() = capture("06-achievements") {
        com.example.usageguard.ui.achievements.AchievementsScreen(onBack = {})
    }

    @Test
    fun backgroundUsage() = capture("14-background-usage") {
        com.example.usageguard.ui.background.BackgroundUsageScreen(
            onBack = {},
            previewState = com.example.usageguard.ui.background.BackgroundUsageState(
                items = listOf(
                    com.example.usageguard.data.repository.BackgroundUsageItem(1, "com.example.usageguard", "ENDURE FLOW", 412_000_000L, 900_000_000L),
                    com.example.usageguard.data.repository.BackgroundUsageItem(2, "com.instagram.android", "Instagram", 268_000_000L, 1_400_000_000L),
                    com.example.usageguard.data.repository.BackgroundUsageItem(3, "com.google.android.youtube", "YouTube", 121_000_000L, 2_100_000_000L)
                ),
                isLoading = false
            )
        )
    }

    @Test
    fun exportShot() = capture("08-export") {
        com.example.usageguard.ui.export.ExportScreen(
            onBack = {},
            viewModel = com.example.usageguard.ui.export.ExportViewModel(app)
        )
    }

    @Test
    fun schedulesShot() = capture("20-schedules") {
        com.example.usageguard.ui.schedules.SchedulesScreen(onBack = {})
    }

    @Test
    fun navBar() = capture("19-navbar") { ShotNavBar(0) }

    @Test
    fun feedbackShot() = capture("17-feedback") {
        com.example.usageguard.ui.feedback.FeedbackScreen(onBack = {})
    }

    @Test
    fun developerCredit() = capture("16-developer-credit") {
        androidx.compose.foundation.layout.Column(
            modifier = androidx.compose.ui.Modifier
                .fillMaxSize()
                .background(com.example.usageguard.ui.theme.AppColors.Background)
                .padding(16.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(300.dp))
            com.example.usageguard.ui.settings.DeveloperCredit()
        }
    }

    @Test
    fun loadingShot() = capture("15-loading") {
        androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier
                .fillMaxSize()
                .background(com.example.usageguard.ui.design.UgColors.Bg)
        ) {
            com.example.usageguard.ui.design.UgLoadingCentered(
                androidx.compose.ui.res.stringResource(com.example.usageguard.R.string.loading_data)
            )
        }
    }

    @Test
    fun permStyle1() = capture("28-perm-1") { ShotPermissionStyle("1", com.example.usageguard.ui.permissions.PermissionStyle.SIMPLE_ROWS) }

    @Test
    fun permStyle2() = capture("28-perm-2") { ShotPermissionStyle("2", com.example.usageguard.ui.permissions.PermissionStyle.FLAT_CARDS) }

    @Test
    fun permStyle3() = capture("28-perm-3") { ShotPermissionStyle("3", com.example.usageguard.ui.permissions.PermissionStyle.SWITCHES) }

    @Test
    fun permStyle4() = capture("28-perm-4") { ShotPermissionStyle("4", com.example.usageguard.ui.permissions.PermissionStyle.HERO) }

    @Test
    fun permNewA() = capture("29-perm-A") { ShotPermissionStyle("A", com.example.usageguard.ui.permissions.PermissionStyle.GROUPED) }

    @Test
    fun permNewB() = capture("29-perm-B") { ShotPermissionStyle("B", com.example.usageguard.ui.permissions.PermissionStyle.STEPPER) }

    @Test
    fun permNewC() = capture("29-perm-C") { ShotPermissionStyle("C", com.example.usageguard.ui.permissions.PermissionStyle.GRID) }

    @Test
    fun permNewD() = capture("29-perm-D") { ShotPermissionStyle("D", com.example.usageguard.ui.permissions.PermissionStyle.MINIMAL) }

    @Test
    fun statsFull() = capture("30-stats-fixed") { ShotStatsFull() }

    @Test
    fun permissions() = capture("05-permissions") { PermissionScreen(onAllGranted = {}) }
}
