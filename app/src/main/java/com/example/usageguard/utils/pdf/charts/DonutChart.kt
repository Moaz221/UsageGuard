package com.example.usageguard.utils.pdf.charts

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.TextRenderer

/**
 * 🍩 DonutChart - رسم بياني دائري مع legend
 * 
 * Features:
 * - Smooth arcs
 * - Center value
 * - Color palette
 * - Legend on the side
 * - Percentages
 */
object DonutChart {

    data class Slice(
        val label: String,
        val value: Double,
        val color: Int? = null  // null = استخدم palette
    )

    data class Config(
        val centerLabel: String = "الإجمالي",
        val centerValue: String = "",
        val showLegend: Boolean = true,
        val showPercentages: Boolean = true,
        val strokeWidth: Float = 35f
    )

    fun draw(
        canvas: Canvas,
        rect: RectF,
        slices: List<Slice>,
        config: Config = Config()
    ) {
        if (slices.isEmpty()) return

        val total = slices.sumOf { it.value }
        if (total <= 0) return

        // ═══ تقسيم المساحة (donut على الشمال، legend على اليمين) ═══
        val donutSize = minOf(rect.height(), rect.width() * 0.45f)
        val donutLeft = rect.left + 10f
        val donutTop = rect.top + (rect.height() - donutSize) / 2f
        val donutRect = RectF(donutLeft, donutTop, donutLeft + donutSize, donutTop + donutSize)

        // ═══ رسم الـ Donut ═══
        var startAngle = -90f  // يبدأ من فوق
        val palette = PdfStyleKit.Colors.CHART_PALETTE

        slices.forEachIndexed { index, slice ->
            val sweepAngle = (slice.value / total * 360.0).toFloat()
            val sliceColor = slice.color ?: palette[index % palette.size]

            val arcPaint = Paint().apply {
                color = sliceColor
                style = Paint.Style.STROKE
                strokeWidth = config.strokeWidth
                isAntiAlias = true
                strokeCap = Paint.Cap.BUTT
            }

            // Inset rect عشان الـ stroke يبقى في الـ middle
            val arcRect = RectF(donutRect).apply {
                inset(config.strokeWidth / 2f, config.strokeWidth / 2f)
            }

            canvas.drawArc(arcRect, startAngle, sweepAngle, false, arcPaint)
            startAngle += sweepAngle
        }

        // ═══ Center Text ═══
        val centerX = donutRect.centerX()
        val centerY = donutRect.centerY()

        // Label (e.g., "الإجمالي")
        val labelPaint = Paint().apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 9f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
            letterSpacing = 0.15f
        }
        canvas.drawText(config.centerLabel, centerX, centerY - 5f, labelPaint)

        // Value
        if (config.centerValue.isNotEmpty()) {
            val valuePaint = Paint().apply {
                color = PdfStyleKit.Colors.TEXT_PRIMARY
                textSize = 16f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            canvas.drawText(config.centerValue, centerX, centerY + 12f, valuePaint)
        }

        // ═══ Legend (يمين) ═══
        if (config.showLegend) {
            drawLegend(
                canvas = canvas,
                slices = slices,
                total = total,
                rect = RectF(
                    donutRect.right + 25f,
                    rect.top + 10f,
                    rect.right - 5f,
                    rect.bottom - 10f
                ),
                showPercentages = config.showPercentages
            )
        }
    }

    private fun drawLegend(
        canvas: Canvas,
        slices: List<Slice>,
        total: Double,
        rect: RectF,
        showPercentages: Boolean
    ) {
        val itemHeight = 22f
        val palette = PdfStyleKit.Colors.CHART_PALETTE
        var y = rect.top + 5f

        slices.forEachIndexed { index, slice ->
            if (y + itemHeight > rect.bottom) return  // مش هيكفي

            val sliceColor = slice.color ?: palette[index % palette.size]
            val percent = (slice.value / total * 100)

            // Color dot
            val dotPaint = Paint().apply {
                color = sliceColor
                isAntiAlias = true
            }
            canvas.drawCircle(rect.left + 6f, y + 7f, 5f, dotPaint)

            // Label
            val labelPaint = Paint().apply {
                color = PdfStyleKit.Colors.TEXT_PRIMARY
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            
            val truncatedLabel = TextRenderer.truncateText(
                slice.label,
                labelPaint,
                rect.width() - 80f
            )
            canvas.drawText(truncatedLabel, rect.left + 18f, y + 11f, labelPaint)

            // Percentage / Value (right aligned)
            if (showPercentages) {
                val percentPaint = Paint().apply {
                    color = sliceColor
                    textSize = 10f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }
                canvas.drawText(
                    String.format(java.util.Locale.US, "%.1f%%", percent),
                    rect.right,
                    y + 11f,
                    percentPaint
                )
            }

            y += itemHeight
        }
    }
}
