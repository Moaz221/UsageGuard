package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.components.AppRankItem
import com.example.usageguard.utils.pdf.components.PageChrome

/**
 * 🏆 TopAppsPage - قائمة بأكتر التطبيقات استهلاكاً
 */
object TopAppsPage {

    fun draw(
        canvas: Canvas,
        data: UsageReportData,
        fonts: PdfStyleKit.Fonts,
        currentPage: Int,
        totalPages: Int
    ) {
        PageChrome.drawHeader(
            canvas = canvas,
            title = "Top Apps",
            subtitle = "Apps consuming most data",
            fonts = fonts
        )

        var y = 100f

        // Section title
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "Ranked by Data Usage",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        // Top apps list
        val maxPercent = data.topApps.firstOrNull()?.percentage ?: 100.0
        val appsToShow = data.topApps.take(15)

        appsToShow.forEach { app ->
            val height = AppRankItem.draw(
                canvas = canvas,
                x = PdfStyleKit.MARGIN,
                y = y,
                width = PdfStyleKit.CONTENT_WIDTH,
                config = AppRankItem.Config(
                    rank = data.topApps.indexOf(app) + 1,
                    name = app.name,
                    category = app.category,
                    usageGB = app.usageGB,
                    percentage = app.percentage,
                    maxPercentage = maxPercent
                ),
                fonts = fonts
            )
            y += height + 4f

            // Stop if we're near the footer
            if (y > PdfStyleKit.PAGE_HEIGHT - 60f) return@forEach
        }

        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }
}
