package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Paint
import com.example.usageguard.utils.pdf.PdfStyleKit

/**
 * 📊 CategoryBar - شريط أفقي لفئة مع label و value
 */
object CategoryBar {

    data class Config(
        val name: String,
        val usageGB: Double,
        val percentage: Double,
        val color: Int = PdfStyleKit.Colors.GOLD,
        val maxPercentage: Double = 100.0
    )

    private const val ROW_HEIGHT = 38f

    fun draw(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        config: Config,
        fonts: PdfStyleKit.Fonts
    ): Float {
        // Color dot
        val dotPaint = Paint().apply {
            color = config.color
            isAntiAlias = true
        }
        canvas.drawCircle(x + 6f, y + 8f, 5f, dotPaint)

        // Category name
        val namePaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 12f
        }
        canvas.drawText(config.name, x + 18f, y + 11f, namePaint)

        // Usage value (right)
        val valuePaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = config.color
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "%.2f GB".format(config.usageGB),
            x + width,
            y + 11f,
            valuePaint
        )

        // Progress bar
        val progress = (config.percentage / config.maxPercentage).toFloat().coerceIn(0f, 1f)
        PdfStyleKit.drawProgressBar(
            canvas = canvas,
            x = x,
            y = y + 18f,
            width = width,
            height = 8f,
            progress = progress,
            fillColor = config.color,
            trackColor = android.graphics.Color.parseColor("#EEEEEE")
        )

        // Percentage label below
        val percentPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 8f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            "%.1f%% of total".format(config.percentage),
            x + width,
            y + ROW_HEIGHT,
            percentPaint
        )

        return ROW_HEIGHT + 4f  // padding
    }
}
