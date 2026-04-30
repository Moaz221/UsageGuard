package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.charts.BarChart
import com.example.usageguard.utils.pdf.charts.ProgressRing
import com.example.usageguard.utils.pdf.components.PageChrome
import com.example.usageguard.utils.pdf.components.StatCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 📊 SummaryPage - Dashboard بيلخص كل حاجة
 * - Header
 * - 4 KPI cards
 * - Progress ring (limit usage)
 * - WiFi vs Mobile chart
 */
object SummaryPage {

    fun draw(
        canvas: Canvas,
        data: UsageReportData,
        fonts: PdfStyleKit.Fonts,
        currentPage: Int,
        totalPages: Int
    ) {
        // Header
        PageChrome.drawHeader(
            canvas = canvas,
            title = "Executive Summary",
            subtitle = "${formatDate(data.periodStart)} - ${formatDate(data.periodEnd)}",
            fonts = fonts
        )

        var y = 100f

        // ═══ Section 1: KPI Cards ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "Key Metrics",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        drawKpiGrid(canvas, data, y, fonts)
        y += 180f

        // ═══ Section 2: Limit Usage Ring ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "Limit Status",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        drawLimitRing(canvas, data, y, fonts)
        y += 170f

        // ═══ Section 3: Network Split Chart ═══
        PdfStyleKit.drawSectionTitle(
            canvas = canvas,
            title = "Network Distribution",
            x = PdfStyleKit.MARGIN,
            y = y + 14f
        )
        y += 30f

        drawNetworkChart(canvas, data, y, fonts)

        // Footer
        PageChrome.drawFooter(canvas, currentPage, totalPages, fonts)
    }

    private fun drawKpiGrid(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val cardWidth = (PdfStyleKit.CONTENT_WIDTH - 30f) / 2f  // 2 columns
        val cardHeight = 80f
        val days = data.dailyUsage.size.coerceAtLeast(1)
        val avgPerDay = data.totalUsageGB / days
        val peakDay = data.dailyUsage.maxByOrNull { it.totalGB }
        val peakValue = peakDay?.totalGB ?: 0.0

        // Row 1
        StatCard.draw(
            canvas = canvas,
            rect = RectF(PdfStyleKit.MARGIN, y, PdfStyleKit.MARGIN + cardWidth, y + cardHeight),
            config = StatCard.Config(
                label = "Total Usage",
                value = "%.2f GB".format(data.totalUsageGB),
                subtitle = "across $days days",
                accentColor = PdfStyleKit.Colors.GOLD,
                iconChar = "▼"
            ),
            fonts = fonts
        )

        StatCard.draw(
            canvas = canvas,
            rect = RectF(
                PdfStyleKit.MARGIN + cardWidth + 30f, y,
                PdfStyleKit.MARGIN + cardWidth * 2 + 30f, y + cardHeight
            ),
            config = StatCard.Config(
                label = "Daily Average",
                value = "%.2f GB".format(avgPerDay),
                subtitle = "per day",
                accentColor = PdfStyleKit.Colors.INFO,
                iconChar = "≈"
            ),
            fonts = fonts
        )

        // Row 2
        val y2 = y + cardHeight + 15f
        StatCard.draw(
            canvas = canvas,
            rect = RectF(PdfStyleKit.MARGIN, y2, PdfStyleKit.MARGIN + cardWidth, y2 + cardHeight),
            config = StatCard.Config(
                label = "Peak Usage",
                value = "%.2f GB".format(peakValue),
                subtitle = peakDay?.let { formatDate(it.date) } ?: "—",
                accentColor = PdfStyleKit.Colors.WARNING,
                iconChar = "▲"
            ),
            fonts = fonts
        )

        StatCard.draw(
            canvas = canvas,
            rect = RectF(
                PdfStyleKit.MARGIN + cardWidth + 30f, y2,
                PdfStyleKit.MARGIN + cardWidth * 2 + 30f, y2 + cardHeight
            ),
            config = StatCard.Config(
                label = "Top App",
                value = data.topApps.firstOrNull()?.name?.take(15) ?: "—",
                subtitle = data.topApps.firstOrNull()?.let { "%.2f GB".format(it.usageGB) } ?: "",
                accentColor = PdfStyleKit.Colors.SUCCESS,
                iconChar = "★"
            ),
            fonts = fonts
        )
    }

    private fun drawLimitRing(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val cardRect = RectF(
            PdfStyleKit.MARGIN,
            y,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y + 150f
        )
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = cardRect,
            cornerRadius = 12f,
            shadowEnabled = true
        )

        // Ring on the left
        val ringX = cardRect.left + 80f
        val ringY = cardRect.centerY()
        val progress = if (data.limitGB > 0) {
            (data.totalUsageGB / data.limitGB).toFloat()
        } else 0f

        ProgressRing.draw(
            canvas = canvas,
            centerX = ringX,
            centerY = ringY,
            radius = 50f,
            progress = progress,
            config = ProgressRing.Config(
                strokeWidth = 12f,
                showPercentage = true,
                showLabel = true,
                label = "of limit"
            )
        )

        // ═══ Text on the right ═══
        val textX = cardRect.left + 170f
        val rawPercent = (progress * 100).toInt()
        val isOverLimit = rawPercent > 100
        val statusColor = PdfStyleKit.getStatusColor(rawPercent.toDouble())

        // Status label (مع التحذير لو exceeded)
        val statusLabel = when {
            rawPercent >= 100 -> "● LIMIT EXCEEDED"
            rawPercent >= 90 -> "● CRITICAL"
            rawPercent >= 70 -> "● HIGH USAGE"
            rawPercent >= 50 -> "● MODERATE"
            else -> "● HEALTHY"
        }

        val statusPaint = android.text.TextPaint(fonts.label).apply {
            color = statusColor
            textSize = 10f
        }
        canvas.drawText(statusLabel, textX, cardRect.top + 35f, statusPaint)

        // ✅ النسبة الحقيقية واضحة جنب الكميات
        val titlePaint = android.text.TextPaint(fonts.title).apply {
            color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 18f
        }
        canvas.drawText(
            "%.2f / %.1f GB".format(data.totalUsageGB, data.limitGB),
            textX, cardRect.top + 60f, titlePaint
        )

        // ✅ تفاصيل ذكية حسب الحالة
        val descPaint = android.text.TextPaint(fonts.body).apply {
            color = if (isOverLimit) PdfStyleKit.Colors.DANGER 
                    else PdfStyleKit.Colors.TEXT_SECONDARY
            textSize = 11f
            if (isOverLimit) {
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
        }

        val detailsText = if (isOverLimit) {
            val overBy = data.totalUsageGB - data.limitGB
            "Over by %.2f GB ($rawPercent%% of limit)".format(overBy)
        } else {
            val remaining = (data.limitGB - data.totalUsageGB).coerceAtLeast(0.0)
            "Remaining: %.2f GB ($rawPercent%% used)".format(remaining)
        }
        canvas.drawText(detailsText, textX, cardRect.top + 80f, descPaint)

        // Recommendation message
        val msg = when {
            rawPercent >= 200 -> "⚠ Severely exceeded — review usage immediately"
            rawPercent >= 100 -> "⚠ You have exceeded your limit"
            rawPercent >= 90 -> "⚠ You're about to exceed your limit"
            rawPercent >= 70 -> "Consider monitoring usage closely"
            rawPercent >= 50 -> "Usage is on track"
            else -> "Great job staying under your limit!"
        }
        val msgPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 10f
        }
        canvas.drawText(msg, textX, cardRect.top + 100f, msgPaint)
    }

    private fun drawNetworkChart(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val cardRect = RectF(
            PdfStyleKit.MARGIN,
            y,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y + 200f
        )
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = cardRect,
            cornerRadius = 12f,
            shadowEnabled = true
        )

        // WiFi vs Mobile bars
        val wifiPercent = if (data.totalUsageGB > 0) data.wifiUsageGB / data.totalUsageGB * 100 else 0.0
        val mobilePercent = if (data.totalUsageGB > 0) data.mobileUsageGB / data.totalUsageGB * 100 else 0.0

        // WiFi row
        var lineY = cardRect.top + 30f
        drawNetworkRow(
            canvas, "WiFi",
            data.wifiUsageGB, wifiPercent,
            PdfStyleKit.Colors.INFO,
            cardRect.left + 20f, lineY,
            cardRect.width() - 40f,
            fonts
        )

        // Mobile row
        lineY = cardRect.top + 110f
        drawNetworkRow(
            canvas, "Mobile",
            data.mobileUsageGB, mobilePercent,
            PdfStyleKit.Colors.WARNING,
            cardRect.left + 20f, lineY,
            cardRect.width() - 40f,
            fonts
        )
    }

    private fun drawNetworkRow(
        canvas: Canvas,
        name: String,
        valueGB: Double,
        percent: Double,
        color: Int,
        x: Float, y: Float,
        width: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        // Icon dot
        val dotPaint = Paint().apply {
            this.color = color
            isAntiAlias = true
        }
        canvas.drawCircle(x + 8f, y + 5f, 7f, dotPaint)

        // Name
        val namePaint = android.text.TextPaint(fonts.bodyBold).apply {
            this.color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 14f
        }
        canvas.drawText(name, x + 22f, y + 10f, namePaint)

        // Value
        val valuePaint = android.text.TextPaint(fonts.displayMedium).apply {
            this.color = color
            textAlign = Paint.Align.RIGHT
            textSize = 18f
        }
        canvas.drawText(
            "%.2f GB".format(valueGB),
            x + width,
            y + 12f,
            valuePaint
        )

        // Percent
        val percentPaint = android.text.TextPaint(fonts.caption).apply {
            this.color = PdfStyleKit.Colors.TEXT_MUTED
            textAlign = Paint.Align.RIGHT
            textSize = 10f
        }
        canvas.drawText(
            "%.1f%% of total".format(percent),
            x + width,
            y + 26f,
            percentPaint
        )

        // Big progress bar
        PdfStyleKit.drawProgressBar(
            canvas = canvas,
            x = x, y = y + 38f,
            width = width, height = 14f,
            progress = (percent / 100.0).toFloat(),
            fillColor = color,
            trackColor = PdfStyleKit.Colors.BG_GRAY
        )
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH).format(Date(timestamp))
    }
}
