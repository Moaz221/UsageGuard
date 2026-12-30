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
        // خلفية الصفحة الداكنة (تتضمنها الـ PDF والـ preview)
        canvas.drawColor(PdfStyleKit.Colors.BG_WHITE)

        PageChrome.drawHeader(
            canvas = canvas,
            title = "أعلى التطبيقات",
            subtitle = "التطبيقات الأكتر استهلاكًا",
            fonts = fonts
        )

        var y = 100f

        // Section title
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "مرتبة حسب الاستهلاك",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        // Top apps list
        val maxPercent = data.topApps.firstOrNull()?.percentage ?: 100.0
        val appsToShow = data.topApps.take(15)
        // لو التطبيقات قليلة نوزّع المسافات عشان الصفحة متبقاش فاضية
        val available = PdfStyleKit.PAGE_HEIGHT - 90f - y
        val rowGap = ((available - appsToShow.size * 44f) / appsToShow.size.coerceAtLeast(1))
            .coerceIn(4f, 46f)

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
            y += height + rowGap

            // Stop if we're near the footer
            if (y > PdfStyleKit.PAGE_HEIGHT - 60f) return@forEach
        }

        // لو التطبيقات قليلة، نوضح إن دي القائمة الكاملة
        if (appsToShow.size < 8) {
            val notePaint = android.text.TextPaint(fonts.caption).apply {
                color = PdfStyleKit.Colors.TEXT_MUTED
                textSize = 10f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            canvas.drawText(
                PdfStyleKit.latinDigits(
                    String.format(
                        java.util.Locale.US,
                        "دي كل التطبيقات اللي استهلكت بيانات في الفترة (%d تطبيقات)",
                        appsToShow.size
                    )
                ),
                PdfStyleKit.PAGE_WIDTH / 2f,
                y + 30f,
                notePaint
            )
        }

        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }
}
