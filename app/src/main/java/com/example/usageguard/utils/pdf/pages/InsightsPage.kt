package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.components.InsightCard
import com.example.usageguard.utils.pdf.components.PageChrome
import com.example.usageguard.utils.pdf.insights.InsightsGenerator

/**
 * 💡 InsightsPage - الصفحة الأخيرة بالرؤى والنصائح
 */
object InsightsPage {

    fun draw(
        canvas: Canvas,
        data: UsageReportData,
        fonts: PdfStyleKit.Fonts,
        currentPage: Int,
        totalPages: Int
    ) {
        PageChrome.drawHeader(
            canvas = canvas,
            title = "Smart Insights",
            subtitle = "Personalized analysis & tips",
            fonts = fonts
        )

        var y = 100f

        // ═══ Intro ═══
        val introRect = RectF(
            PdfStyleKit.MARGIN,
            y,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y + 50f
        )
        PdfStyleKit.drawGradientRect(
            canvas = canvas,
            rect = introRect,
            colors = intArrayOf(
                android.graphics.Color.parseColor("#FFF8E1"),
                android.graphics.Color.parseColor("#FFFBF0")
            ),
            cornerRadius = 10f
        )

        val introPaint = android.text.TextPaint(fonts.body).apply {
            color = PdfStyleKit.Colors.TEXT_SECONDARY
            textSize = 11f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Based on your usage patterns, here are personalized insights",
            introRect.centerX(),
            introRect.centerY() + 4f,
            introPaint
        )
        y += 70f

        // ═══ Insights ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "Key Findings",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        val insights = InsightsGenerator.generate(data)

        insights.forEach { insight ->
            if (y > PdfStyleKit.PAGE_HEIGHT - 100f) return@forEach

            val height = InsightCard.draw(
                canvas = canvas,
                x = PdfStyleKit.MARGIN,
                y = y,
                width = PdfStyleKit.CONTENT_WIDTH,
                config = insight,
                fonts = fonts
            )
            y += height + 12f
        }

        // ═══ Recommendation footer (if space) ═══
        if (y < PdfStyleKit.PAGE_HEIGHT - 80f) {
            val recRect = RectF(
                PdfStyleKit.MARGIN,
                y,
                PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
                y + 40f
            )
            PdfStyleKit.drawCard(
                canvas = canvas,
                rect = recRect,
                cornerRadius = 8f,
                backgroundColor = PdfStyleKit.Colors.BG_CREAM,
                borderColor = PdfStyleKit.Colors.GOLD
            )

            val tipPaint = android.text.TextPaint(fonts.caption).apply {
                color = PdfStyleKit.Colors.GOLD_DARK
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "★ Open UsageGuard app for real-time monitoring & smart blocking ★",
                recRect.centerX(),
                recRect.centerY() + 4f,
                tipPaint
            )
        }

        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }
}
