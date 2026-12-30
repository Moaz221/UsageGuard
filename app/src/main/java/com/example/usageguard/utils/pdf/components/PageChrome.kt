package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.utils.pdf.PdfStyleKit

/**
 * 🎯 PageHeader - الهيدر العلوي لكل صفحة
 * 🦶 PageFooter - الفوتر السفلي مع رقم الصفحة
 */
object PageChrome {

    /**
     * Header مع gradient ذهبي + logo صغير + عنوان الصفحة
     */
    fun drawHeader(
        canvas: Canvas,
        title: String,
        subtitle: String? = null,
        fonts: PdfStyleKit.Fonts,
        height: Float = 70f
    ) {
        // Gradient background
        PdfStyleKit.drawGradientRect(
            canvas = canvas,
            rect = RectF(0f, 0f, PdfStyleKit.PAGE_WIDTH.toFloat(), height),
            colors = intArrayOf(
                android.graphics.Color.parseColor("#141420"),
                PdfStyleKit.Colors.BG_LIGHT
            ),
            vertical = true
        )

        // خط ذهبي رفيع تحت الهيدر
        canvas.drawRect(
            RectF(0f, height - 2f, PdfStyleKit.PAGE_WIDTH.toFloat(), height),
            android.graphics.Paint().apply { color = PdfStyleKit.Colors.GOLD }
        )

        // Logo (small)
        PdfStyleKit.drawLogo(
            canvas = canvas,
            x = PdfStyleKit.MARGIN,
            y = (height - 40f) / 2f,
            size = 35f,
            color = android.graphics.Color.WHITE
        )

        // Title
        val titlePaint = android.text.TextPaint(fonts.title).apply {
            color = PdfStyleKit.Colors.GOLD
            textSize = 18f
        }
        canvas.drawText(
            title,
            PdfStyleKit.MARGIN + 50f,
            height / 2f - 2f,
            titlePaint
        )

        // Subtitle (e.g., date range)
        if (subtitle != null) {
            val subtitlePaint = android.text.TextPaint(fonts.body).apply {
                color = android.graphics.Color.WHITE
                textSize = 10f
                alpha = 220
            }
            canvas.drawText(
                subtitle,
                PdfStyleKit.MARGIN + 50f,
                height / 2f + 14f,
                subtitlePaint
            )
        }

        // Decorative accent on right
        val accentPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
            alpha = 60
        }
        canvas.drawCircle(
            PdfStyleKit.PAGE_WIDTH - 30f,
            height / 2f,
            25f,
            accentPaint
        )
        canvas.drawCircle(
            PdfStyleKit.PAGE_WIDTH - 60f,
            height / 2f - 15f,
            12f,
            accentPaint.apply { alpha = 40 }
        )
    }

    /**
     * Footer مع رقم الصفحة
     */
    fun drawFooter(
        canvas: Canvas,
        currentPage: Int,
        totalPages: Int,
        fonts: PdfStyleKit.Fonts
    ) {
        val footerY = (PdfStyleKit.PAGE_HEIGHT - 25).toFloat()

        // Divider line
        PdfStyleKit.drawDivider(
            canvas = canvas,
            startX = PdfStyleKit.MARGIN,
            endX = PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN,
            y = footerY - 10f,
            color = PdfStyleKit.Colors.BG_GRAY
        )

        // Left: Branding
        val brandPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 8f
        }
        canvas.drawText(
            "حارس الاستهلاك",
            PdfStyleKit.MARGIN,
            footerY,
            brandPaint
        )

        // Center: Confidential note
        val centerPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_LIGHT
            textSize = 7f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "خاص",
            PdfStyleKit.PAGE_WIDTH / 2f,
            footerY,
            centerPaint
        )

        // Right: Page number
        val pagePaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.GOLD_DARK
            textSize = 9f
            textAlign = Paint.Align.RIGHT
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText(
            "$currentPage / $totalPages",
            (PdfStyleKit.PAGE_WIDTH - PdfStyleKit.MARGIN),
            footerY,
            pagePaint
        )
    }
}
