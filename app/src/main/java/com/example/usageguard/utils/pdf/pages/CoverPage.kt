package com.example.usageguard.utils.pdf.pages

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.data.model.UsageReportData
import com.example.usageguard.utils.pdf.PdfStyleKit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 📄 صفحة الغلاف الفخمة
 * - Logo كبير + branding
 * - Period
 * - Big total number
 * - Decorative elements
 */
object CoverPage {

    fun draw(
        canvas: Canvas,
        data: UsageReportData,
        fonts: PdfStyleKit.Fonts
    ) {
        // خلفية الصفحة الداكنة (تتضمنها الـ PDF والـ preview)
        canvas.drawColor(PdfStyleKit.Colors.BG_WHITE)

        // ═══ خلفية كاملة (gradient ذهبي خفيف) ═══
        PdfStyleKit.drawGradientRect(
            canvas = canvas,
            rect = RectF(0f, 0f, PdfStyleKit.PAGE_WIDTH.toFloat(), PdfStyleKit.PAGE_HEIGHT.toFloat()),
            colors = intArrayOf(
                Color.parseColor("#0B0B10"),
                Color.parseColor("#0E0E14"),
                Color.parseColor("#0B0B10")
            ),
            vertical = true
        )

        // ═══ Decorative shapes (top) ═══
        drawDecorations(canvas)

        // ═══ Logo (كبير في المنتصف العلوي) ═══
        val logoSize = 90f
        val logoX = (PdfStyleKit.PAGE_WIDTH - logoSize) / 2f
        val logoY = 130f
        PdfStyleKit.drawLogo(canvas, logoX, logoY, logoSize)

        // ═══ Brand name ═══
        val brandPaint = android.text.TextPaint(fonts.brand).apply {
            textAlign = Paint.Align.CENTER
            textSize = 40f
        }
        canvas.drawText(
            "حارس الاستهلاك",
            PdfStyleKit.PAGE_WIDTH / 2f,
            logoY + logoSize + 50f,
            brandPaint
        )

        // ═══ Tagline divider ═══
        val dividerY = logoY + logoSize + 70f
        val dividerPaint = Paint().apply {
            color = PdfStyleKit.Colors.GOLD
            strokeWidth = 1.5f
            isAntiAlias = true
        }
        canvas.drawLine(
            PdfStyleKit.PAGE_WIDTH / 2f - 60f, dividerY,
            PdfStyleKit.PAGE_WIDTH / 2f + 60f, dividerY,
            dividerPaint
        )

        // ═══ Subtitle ═══
        val subtitlePaint = android.text.TextPaint(fonts.subtitle).apply {
            color = PdfStyleKit.Colors.TEXT_SECONDARY
            textAlign = Paint.Align.CENTER
            textSize = 14f
            letterSpacing = 0.2f
        }
        canvas.drawText(
            "تقرير استهلاك البيانات",
            PdfStyleKit.PAGE_WIDTH / 2f,
            dividerY + 22f,
            subtitlePaint
        )

        // ═══ Big Stats Card (المنتصف) ═══
        val cardY = dividerY + 60f
        val cardHeight = 220f
        val cardRect = RectF(
            PdfStyleKit.MARGIN + 30f,
            cardY,
            PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN - 30f,
            cardY + cardHeight
        )

        // Card with gradient
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = cardRect,
            cornerRadius = 16f,
            backgroundColor = PdfStyleKit.Colors.BG_LIGHT,
            shadowEnabled = true,
            borderColor = PdfStyleKit.Colors.GOLD
        )

        // Top accent (gradient bar)
        PdfStyleKit.drawGradientRect(
            canvas = canvas,
            rect = RectF(cardRect.left, cardRect.top, cardRect.right, cardRect.top + 5f),
            colors = intArrayOf(
                PdfStyleKit.Colors.GOLD_LIGHT,
                PdfStyleKit.Colors.GOLD,
                PdfStyleKit.Colors.GOLD_DARK
            ),
            cornerRadius = 16f
        )

        // Period label
        val periodLabelPaint = android.text.TextPaint(fonts.label).apply {
            textAlign = Paint.Align.CENTER
            color = PdfStyleKit.Colors.TEXT_MUTED
        }
        canvas.drawText(
            "فترة التقرير",
            cardRect.centerX(),
            cardRect.top + 35f,
            periodLabelPaint
        )

        // Period value
        val periodPaint = android.text.TextPaint(fonts.subtitle).apply {
            textAlign = Paint.Align.CENTER
            color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 14f
        }
        val periodText = "${formatDate(data.periodStart)}  →  ${formatDate(data.periodEnd)}"
        canvas.drawText(
            periodText,
            cardRect.centerX(),
            cardRect.top + 55f,
            periodPaint
        )

        // Divider inside card
        val innerDividerPaint = Paint().apply {
            color = PdfStyleKit.Colors.BG_GRAY
            strokeWidth = 0.5f
        }
        canvas.drawLine(
            cardRect.left + 40f, cardRect.top + 75f,
            cardRect.right - 40f, cardRect.top + 75f,
            innerDividerPaint
        )

        // Total label
        canvas.drawText(
            "إجمالي الاستهلاك",
            cardRect.centerX(),
            cardRect.top + 100f,
            periodLabelPaint
        )

        // BIG total value
        val totalPaint = android.text.TextPaint(fonts.display).apply {
            textAlign = Paint.Align.CENTER
            textSize = 56f
        }
        canvas.drawText(
            String.format(java.util.Locale.US, "%.2f", data.totalUsageGB),
            cardRect.centerX() - 25f,
            cardRect.top + 155f,
            totalPaint
        )

        val gbPaint = android.text.TextPaint(fonts.subtitle).apply {
            textAlign = Paint.Align.LEFT
            color = PdfStyleKit.Colors.GOLD_DARK
            textSize = 18f
        }
        val totalWidth = totalPaint.measureText(String.format(java.util.Locale.US, "%.2f", data.totalUsageGB))
        canvas.drawText(
            "GB",
            cardRect.centerX() - 25f + totalWidth / 2f + 8f,
            cardRect.top + 155f,
            gbPaint
        )

        // Limit info
        val limitPercent = if (data.limitGB > 0) {
            (data.totalUsageGB / data.limitGB * 100).toInt()
        } else 0
        val limitColor = PdfStyleKit.getStatusColor(limitPercent.toDouble())

        val limitPaint = android.text.TextPaint(fonts.body).apply {
            textAlign = Paint.Align.CENTER
            color = limitColor
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText(
            String.format(
                java.util.Locale.US,
                "%d%% من باقة \u202A%.1f GB\u202C",
                limitPercent,
                data.limitGB
            ),
            cardRect.centerX(),
            cardRect.top + 180f,
            limitPaint
        )

        // Mini progress bar
        val barWidth = 200f
        val barX = cardRect.centerX() - barWidth / 2f
        val barY = cardRect.top + 195f
        PdfStyleKit.drawProgressBar(
            canvas = canvas,
            x = barX, y = barY,
            width = barWidth, height = 6f,
            progress = (limitPercent / 100f).coerceIn(0f, 1f),
            fillColor = limitColor,
            trackColor = PdfStyleKit.Colors.BG_GRAY
        )

        // ═══ Bottom Stats Row (3 quick stats) ═══
        val statsY = cardY + cardHeight + 30f
        drawQuickStats(canvas, data, statsY, fonts)

        // ═══ Footer (generated date) ═══
        val footerY = (PdfStyleKit.PAGE_HEIGHT - 50).toFloat()
        val footerPaint = android.text.TextPaint(fonts.caption).apply {
            textAlign = Paint.Align.CENTER
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 9f
        }
        canvas.drawText(
            "تم الإنشاء في \u202A" + SimpleDateFormat(
                "d MMMM yyyy · HH:mm",
                Locale.forLanguageTag("ar-EG-u-nu-latn")
            ).format(Date()) + "\u202C",
            PdfStyleKit.PAGE_WIDTH / 2f,
            footerY,
            footerPaint
        )

        val confidentialPaint = android.text.TextPaint(fonts.caption).apply {
            textAlign = Paint.Align.CENTER
            color = PdfStyleKit.Colors.TEXT_LIGHT
            textSize = 8f
            letterSpacing = 0.3f
        }
        canvas.drawText(
            "خاص",
            PdfStyleKit.PAGE_WIDTH / 2f,
            footerY + 14f,
            confidentialPaint
        )
    }

    private fun drawDecorations(canvas: Canvas) {
        // Top-right corner decoration
        val decoPaint = Paint().apply {
            color = PdfStyleKit.Colors.GOLD
            isAntiAlias = true
            alpha = 30
        }
        canvas.drawCircle(PdfStyleKit.PAGE_WIDTH - 20f, 30f, 80f, decoPaint)
        canvas.drawCircle(PdfStyleKit.PAGE_WIDTH - 60f, 80f, 40f, decoPaint.apply { alpha = 20 })

        // Bottom-left decoration
        val decoPaint2 = Paint().apply {
            color = PdfStyleKit.Colors.GOLD
            isAntiAlias = true
            alpha = 25
        }
        canvas.drawCircle(20f, PdfStyleKit.PAGE_HEIGHT - 30f, 70f, decoPaint2)
        canvas.drawCircle(70f, PdfStyleKit.PAGE_HEIGHT - 80f, 35f, decoPaint2.apply { alpha = 15 })
    }

    private fun drawQuickStats(
        canvas: Canvas,
        data: UsageReportData,
        y: Float,
        fonts: PdfStyleKit.Fonts
    ) {
        val days = data.dailyUsage.size.coerceAtLeast(1)
        val avg = data.totalUsageGB / days

        val stats = listOf(
            Triple("أيام", "$days", PdfStyleKit.Colors.INFO),
            Triple("المعدل اليومي", String.format(java.util.Locale.US, "%.2f GB", avg), PdfStyleKit.Colors.GOLD),
            Triple("تطبيقات", "${data.topApps.size}", PdfStyleKit.Colors.SUCCESS)
        )

        val statWidth = 110f
        val totalWidth = statWidth * 3 + 20f
        val startX = (PdfStyleKit.PAGE_WIDTH - totalWidth) / 2f

        stats.forEachIndexed { index, (label, value, color) ->
            val x = startX + (statWidth + 10f) * index

            // Mini card
            val rect = RectF(x, y, x + statWidth, y + 60f)
            PdfStyleKit.drawCard(
                canvas = canvas,
                rect = rect,
                cornerRadius = 10f,
                backgroundColor = PdfStyleKit.Colors.BG_LIGHT,
                shadowEnabled = true
            )

            // Label
            val labelPaint = android.text.TextPaint(fonts.label).apply {
                textAlign = Paint.Align.CENTER
                this.color = PdfStyleKit.Colors.TEXT_MUTED
                textSize = 9f
            }
            canvas.drawText(label, rect.centerX(), rect.top + 22f, labelPaint)

            // Value
            val valuePaint = android.text.TextPaint(fonts.bodyBold).apply {
                textAlign = Paint.Align.CENTER
                this.color = color
                textSize = 16f
            }
            canvas.drawText(value, rect.centerX(), rect.top + 45f, valuePaint)
        }
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ar-EG-u-nu-latn")).format(Date(timestamp))
    }
}
