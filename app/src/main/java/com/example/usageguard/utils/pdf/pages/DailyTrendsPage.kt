package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.charts.LineChart
import com.example.usageguard.utils.pdf.components.DataTable
import com.example.usageguard.utils.pdf.components.PageChrome
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 📈 DailyTrendsPage - ترندات الاستخدام اليومي
 * - Line chart بـ smooth curve
 * - Daily comparison (WiFi vs Mobile)
 * - Detailed table
 */
object DailyTrendsPage {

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
            title = "الاتجاه اليومي",
            subtitle = "تحليل الاستهلاك يوم بيوم",
            fonts = fonts
        )

        var y = 100f

        // ═══ Section 1: Line Chart ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "اتجاه الاستهلاك",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        val chartRect = RectF(
            PdfStyleKit.MARGIN,
            y,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y + 180f
        )
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = chartRect,
            cornerRadius = 12f,
            shadowEnabled = true
        )

        val lineData = data.dailyUsage.map { daily ->
            LineChart.DataPoint(
                label = SimpleDateFormat("dd", Locale.forLanguageTag("ar-EG-u-nu-latn")).format(Date(daily.date)),
                value = daily.totalGB
            )
        }

        LineChart.draw(
            canvas = canvas,
            rect = RectF(
                chartRect.left + 8f,
                chartRect.top + 8f,
                chartRect.right - 8f,
                chartRect.bottom - 8f
            ),
            data = lineData,
            config = LineChart.Config(
                lineColor = PdfStyleKit.Colors.GOLD,
                fillEnabled = true,
                showDots = true,
                showGrid = true,
                showPeakIndicator = true
            )
        )
        y += 200f

        // ═══ Section 2: Daily Stats Strip ═══
        drawTrendStats(canvas, data, y, fonts)
        y += 70f

        // ═══ Section 3: Detailed Table ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "تفاصيل الأيام",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 25f

        drawDailyTable(canvas, data, y, fonts)

        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }

    private fun drawTrendStats(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val days = data.dailyUsage
        if (days.isEmpty()) return

        // Calculate trend
        val firstHalf = days.take(days.size / 2)
        val secondHalf = days.drop(days.size / 2)
        val firstAvg = if (firstHalf.isNotEmpty()) firstHalf.sumOf { it.totalGB } / firstHalf.size else 0.0
        val secondAvg = if (secondHalf.isNotEmpty()) secondHalf.sumOf { it.totalGB } / secondHalf.size else 0.0
        val trendPercent = if (firstAvg > 0) ((secondAvg - firstAvg) / firstAvg * 100) else 0.0

        val trendIcon = if (trendPercent >= 0) "▲" else "▼"
        val trendColor = if (trendPercent >= 0) PdfStyleKit.Colors.WARNING else PdfStyleKit.Colors.SUCCESS

        val highest = days.maxByOrNull { it.totalGB }
        val lowest = days.minByOrNull { it.totalGB }

        val items = listOf(
            Triple("الاتجاه", String.format(java.util.Locale.US, "$trendIcon %.1f%%", kotlin.math.abs(trendPercent)), trendColor),
            Triple("الأعلى", highest?.let { String.format(java.util.Locale.US, "%.2f GB", it.totalGB) } ?: "—", PdfStyleKit.Colors.WARNING),
            Triple("الأقل", lowest?.let { String.format(java.util.Locale.US, "%.2f GB", it.totalGB) } ?: "—", PdfStyleKit.Colors.SUCCESS)
        )

        val cardWidth = (PdfStyleKit.CONTENT_WIDTH - 20f) / 3f
        items.forEachIndexed { index, (label, value, color) ->
            val x = PdfStyleKit.MARGIN + (cardWidth + 10f) * index
            val rect = RectF(x, y, x + cardWidth, y + 60f)
            PdfStyleKit.drawCard(canvas = canvas, rect = rect, cornerRadius = 8f)

            val labelPaint = android.text.TextPaint(fonts.label).apply {
                textAlign = Paint.Align.CENTER
                this.color = PdfStyleKit.Colors.TEXT_MUTED
                textSize = 9f
            }
            canvas.drawText(label, rect.centerX(), rect.top + 22f, labelPaint)

            val valuePaint = android.text.TextPaint(fonts.bodyBold).apply {
                textAlign = Paint.Align.CENTER
                this.color = color
                textSize = 16f
            }
            canvas.drawText(value, rect.centerX(), rect.top + 45f, valuePaint)
        }
    }

    private fun drawDailyTable(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val maxValue = data.dailyUsage.maxOfOrNull { it.totalGB } ?: 0.0
        val rows = data.dailyUsage.takeLast(13).map { daily ->
            DataTable.Row(
                cells = listOf(
                    SimpleDateFormat("d MMM", Locale.forLanguageTag("ar-EG-u-nu-latn")).format(Date(daily.date)),
                    String.format(java.util.Locale.US, "%.2f GB", daily.totalGB),
                    String.format(java.util.Locale.US, "%.2f GB", daily.wifiGB),
                    String.format(java.util.Locale.US, "%.2f GB", daily.mobileGB)
                ),
                highlight = daily.totalGB == maxValue
            )
        }

        DataTable.draw(
            canvas = canvas,
            x = PdfStyleKit.MARGIN,
            y = y,
            width = PdfStyleKit.CONTENT_WIDTH,
            columns = listOf(
                DataTable.Column("التاريخ", 0.3f, Paint.Align.LEFT),
                DataTable.Column("الإجمالي", 0.25f, Paint.Align.RIGHT),
                DataTable.Column("واي فاي", 0.225f, Paint.Align.RIGHT),
                DataTable.Column("موبايل", 0.225f, Paint.Align.RIGHT)
            ),
            rows = rows,
            fonts = fonts
        )
    }
}
