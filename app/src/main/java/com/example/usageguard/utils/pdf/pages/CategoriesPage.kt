package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import android.graphics.RectF
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.charts.DonutChart
import com.example.usageguard.utils.pdf.components.CategoryBar
import com.example.usageguard.utils.pdf.components.PageChrome

/**
 * 🍩 CategoriesPage - تحليل الفئات
 */
object CategoriesPage {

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
            title = "الفئات",
            subtitle = "تفصيل الاستهلاك حسب الفئة",
            fonts = fonts
        )

        var y = 100f

        // ═══ Donut Chart ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "توزيع الفئات",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        val chartRect = RectF(
            PdfStyleKit.MARGIN,
            y,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y + 220f
        )
        PdfStyleKit.drawCard(canvas = canvas, rect = chartRect, cornerRadius = 12f)

        val sortedCategories = data.categoryBreakdown.entries
            .sortedByDescending { it.value }
            .take(8)

        val slices = sortedCategories.map { (name, value) ->
            DonutChart.Slice(label = name, value = value)
        }

        DonutChart.draw(
            canvas = canvas,
            rect = RectF(
                chartRect.left + 10f,
                chartRect.top + 10f,
                chartRect.right - 10f,
                chartRect.bottom - 10f
            ),
            slices = slices,
            config = DonutChart.Config(
                centerLabel = "الإجمالي",
                centerValue = String.format(java.util.Locale.US, "%.1f GB", data.totalUsageGB),
                showLegend = true,
                showPercentages = true,
                strokeWidth = 32f
            )
        )
        y += 240f

        // ═══ Category Bars ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "تفصيل كامل",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        val maxValue = sortedCategories.firstOrNull()?.value ?: 1.0
        val palette = PdfStyleKit.Colors.CHART_PALETTE

        sortedCategories.take(6).forEachIndexed { index, (name, value) ->
            val percent = if (data.totalUsageGB > 0) value / data.totalUsageGB * 100 else 0.0
            val maxPercent = if (data.totalUsageGB > 0) maxValue / data.totalUsageGB * 100 else 100.0

            val height = CategoryBar.draw(
                canvas = canvas,
                x = PdfStyleKit.MARGIN,
                y = y,
                width = PdfStyleKit.CONTENT_WIDTH,
                config = CategoryBar.Config(
                    name = name,
                    usageGB = value,
                    percentage = percent,
                    color = palette[index % palette.size],
                    maxPercentage = maxPercent
                ),
                fonts = fonts
            )
            y += height + 8f

            if (y > PdfStyleKit.PAGE_HEIGHT - 60f) return@forEachIndexed
        }

        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }
}
