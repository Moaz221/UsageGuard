package com.example.usageguard.utils.pdf.charts

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.example.usageguard.utils.pdf.PdfStyleKit
import kotlin.math.max

/**
 * 📊 BarChart - رسم بياني عمودي مع gradient
 * 
 * Features:
 * - Vertical bars with gradient
 * - Grouped bars (e.g., WiFi vs Mobile)
 * - Highlight peak
 * - Smart label spacing
 */
object BarChart {

    data class Bar(
        val label: String,
        val value: Double,
        val secondaryValue: Double? = null  // للـ grouped bars
    )

    data class Config(
        val primaryColor: Int = PdfStyleKit.Colors.GOLD,
        val secondaryColor: Int = PdfStyleKit.Colors.WARNING,
        val showGrid: Boolean = true,
        val showLabels: Boolean = true,
        val highlightMax: Boolean = true,
        val cornerRadius: Float = 3f
    )

    fun draw(
        canvas: Canvas,
        rect: RectF,
        bars: List<Bar>,
        config: Config = Config()
    ) {
        if (bars.isEmpty()) return

        // ═══ حساب القيم ═══
        val isGrouped = bars.first().secondaryValue != null
        val maxValue = if (isGrouped) {
            max(
                bars.maxOf { it.value },
                bars.maxOf { it.secondaryValue ?: 0.0 }
            )
        } else {
            bars.maxOf { it.value }
        }.coerceAtLeast(0.1)

        // ═══ Padding ═══
        val paddingLeft = 30f
        val paddingRight = 10f
        val paddingTop = 15f
        val paddingBottom = if (config.showLabels) 25f else 10f

        val chartLeft = rect.left + paddingLeft
        val chartTop = rect.top + paddingTop
        val chartRight = rect.right - paddingRight
        val chartBottom = rect.bottom - paddingBottom
        val chartWidth = chartRight - chartLeft
        val chartHeight = chartBottom - chartTop

        // ═══ Background ═══
        val bgPaint = Paint().apply {
            color = PdfStyleKit.Colors.BG_LIGHT
            isAntiAlias = true
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)

        // ═══ Grid ═══
        if (config.showGrid) {
            val gridPaint = Paint().apply {
                color = Color.parseColor("#E5E5E5")
                strokeWidth = 0.5f
                isAntiAlias = true
            }
            for (i in 0..4) {
                val y = chartTop + (chartHeight * i / 4f)
                canvas.drawLine(chartLeft, y, chartRight, y, gridPaint)

                // Y-axis label
                val gridValue = maxValue * (4 - i) / 4f
                val labelPaint = Paint().apply {
                    color = PdfStyleKit.Colors.TEXT_MUTED
                    textSize = 8f
                    textAlign = Paint.Align.RIGHT
                    isAntiAlias = true
                }
                canvas.drawText(
                    String.format(java.util.Locale.US, "%.1f", gridValue),
                    chartLeft - 4f,
                    y + 3f,
                    labelPaint
                )
            }
        }

        // ═══ رسم الـ Bars ═══
        val barCount = bars.size
        val totalSpace = chartWidth
        val barGroupWidth = totalSpace / barCount
        val barWidth = if (isGrouped) {
            (barGroupWidth * 0.35f).coerceAtMost(15f)
        } else {
            (barGroupWidth * 0.6f).coerceAtMost(28f)
        }

        bars.forEachIndexed { index, bar ->
            val groupCenterX = chartLeft + barGroupWidth * (index + 0.5f)

            if (isGrouped) {
                // Bar 1 (primary)
                val x1 = groupCenterX - barWidth - 1f
                drawBar(
                    canvas, x1, chartBottom, barWidth,
                    chartHeight * (bar.value / maxValue).toFloat(),
                    config.primaryColor, config.cornerRadius
                )

                // Bar 2 (secondary)
                val x2 = groupCenterX + 1f
                drawBar(
                    canvas, x2, chartBottom, barWidth,
                    chartHeight * ((bar.secondaryValue ?: 0.0) / maxValue).toFloat(),
                    config.secondaryColor, config.cornerRadius
                )
            } else {
                // Single bar
                val x = groupCenterX - barWidth / 2f
                val isMax = config.highlightMax && bar.value == maxValue
                val color = if (isMax) PdfStyleKit.Colors.GOLD_DARK else config.primaryColor

                drawBar(
                    canvas, x, chartBottom, barWidth,
                    chartHeight * (bar.value / maxValue).toFloat(),
                    color, config.cornerRadius
                )

                // Value on top of max bar
                if (isMax) {
                    val valuePaint = Paint().apply {
                        this.color = PdfStyleKit.Colors.GOLD_DARK
                        textSize = 8f
                        textAlign = Paint.Align.CENTER
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        isAntiAlias = true
                    }
                    val barTop = chartBottom - chartHeight * (bar.value / maxValue).toFloat()
                    canvas.drawText(
                        String.format(java.util.Locale.US, "%.1f", bar.value),
                        groupCenterX,
                        barTop - 4f,
                        valuePaint
                    )
                }
            }

            // X-axis label (with skipping)
            if (config.showLabels) {
                val skip = max(1, barCount / 10)
                if (index % skip == 0 || index == barCount - 1) {
                    val labelPaint = Paint().apply {
                        color = PdfStyleKit.Colors.TEXT_MUTED
                        textSize = 8f
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    canvas.drawText(
                        bar.label,
                        groupCenterX,
                        chartBottom + 12f,
                        labelPaint
                    )
                }
            }
        }
    }

    private fun drawBar(
        canvas: Canvas,
        x: Float,
        bottom: Float,
        width: Float,
        height: Float,
        color: Int,
        cornerRadius: Float
    ) {
        if (height <= 0) return

        val top = bottom - height
        val rect = RectF(x, top, x + width, bottom)

        // Gradient (lighter on top, darker on bottom)
        val gradient = LinearGradient(
            0f, top, 0f, bottom,
            intArrayOf(
                lightenColor(color, 0.15f),
                color
            ),
            null,
            Shader.TileMode.CLAMP
        )

        val paint = Paint().apply {
            shader = gradient
            isAntiAlias = true
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
    }

    private fun lightenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
