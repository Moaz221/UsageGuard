package com.example.usageguard

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.model.AppUsageEntry
import com.example.usageguard.data.model.DailyEntry
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.pages.CategoriesPage
import com.example.usageguard.utils.pdf.pages.CoverPage
import com.example.usageguard.utils.pdf.pages.DailyTrendsPage
import com.example.usageguard.utils.pdf.pages.InsightsPage
import com.example.usageguard.utils.pdf.pages.SummaryPage
import com.example.usageguard.utils.pdf.pages.TopAppsPage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class ReportShotTest {

    @Test
    fun report() {
        val app: Application = RuntimeEnvironment.getApplication()
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -29)
        val start = cal.timeInMillis

        val daily = (0 until 30).map { i ->
            DailyEntry(
                date = start + i * 24L * 60 * 60 * 1000,
                totalGB = 0.05 + (i % 7) * 0.03,
                mobileGB = 0.03 + (i % 5) * 0.02,
                wifiGB = 0.02 + (i % 4) * 0.015
            )
        }
        val apps = listOf(
            AppUsageEntry("YouTube", "com.google.android.youtube", 0.64, 38.0, "فيديو"),
            AppUsageEntry("Instagram", "com.instagram.android", 0.42, 25.0, "تواصل"),
            AppUsageEntry("Telegram", "org.telegram.messenger", 0.31, 18.0, "تواصل"),
            AppUsageEntry("Chrome", "com.android.chrome", 0.19, 11.0, "تصفح"),
            AppUsageEntry("Spotify", "com.spotify.music", 0.13, 8.0, "صوت")
        )
        val data = UsageReportData(
            periodStart = start,
            periodEnd = end,
            totalUsageGB = 1.62,
            mobileUsageGB = 1.12,
            wifiUsageGB = 0.50,
            limitGB = 2.0,
            dailyUsage = daily,
            topApps = apps,
            categoryBreakdown = mapOf("فيديو" to 0.64, "تواصل" to 0.73, "تصفح" to 0.19, "صوت" to 0.13)
        )

        val fonts = PdfStyleKit.Fonts(app)
        val dir = File("/workspace/shots").apply { mkdirs() }
        val scale = 2f
        val pages: List<Pair<String, (Canvas) -> Unit>> = listOf(
            "r1-cover" to { c: Canvas -> CoverPage.draw(c, data, fonts) },
            "r2-summary" to { c: Canvas -> SummaryPage.draw(c, data, fonts, 2, 6) },
            "r3-trends" to { c: Canvas -> DailyTrendsPage.draw(c, data, fonts, 3, 6) },
            "r4-apps" to { c: Canvas -> TopAppsPage.draw(c, data, fonts, 4, 6) },
            "r5-categories" to { c: Canvas -> CategoriesPage.draw(c, data, fonts, 5, 6) },
            "r6-insights" to { c: Canvas -> InsightsPage.draw(c, data, fonts, 6, 6) }
        )
        pages.forEach { (name, draw) ->
            val bmp = Bitmap.createBitmap(
                (PdfStyleKit.PAGE_WIDTH * scale).toInt(),
                (PdfStyleKit.PAGE_HEIGHT * scale).toInt(),
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            draw(canvas)
            FileOutputStream(File(dir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
