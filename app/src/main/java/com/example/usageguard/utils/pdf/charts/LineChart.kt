package com.example.usageguard.utils.pdf.charts

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.usageguard.utils.pdf.PdfStyleKit
import kotlin.math.max

/**
 * 📈 LineChart - رسم بياني خطي بمنحنيات ناعمة (Cubic Bezier)
 * 
 * Features:
 * - Smooth curves (cubic bezier)
 * - Gradient fill تحت الخط
 * - Grid lines
 * - X/Y axis labels
 * - Dots على البيانات
 * - Peak indicator
 */
object LineChart {

    data class DataPoint(
        val label: String,    // اللي هيظهر تحت (e.g. "01", "Mon")
        val value: Double,    // القيمة الفعلية
        val tooltip: String? = null  // اختياري للـ peak
    )

    data class Config(
        val lineColor: Int = PdfStyleKit.Colors.GOLD,
        val fillEnabled: Boolean = true,
        val showDots: Boolean = true,
        val showGrid: Boolean = true,
        val showPeakIndicator: Boolean = true,
        val showAxisLabels: Boolean = true,
        val yAxisSuffix: String = " GB"
    )

    fun draw(
        canvas: Canvas,
        rect: RectF,
        data: List<DataPoint>,
        config: Config = Config()
    ) {
        if (data.isEmpty()) return

        // ═══ 1. حساب القيم ═══
        val maxValue = data.maxOf { it.value }.coerceAtLeast(0.1)
        val minValue = 0.0
        val valueRange = maxValue - minValue

        // ═══ 2. مساحة الرسم (مع padding للـ labels) ═══
        val paddingLeft = if (config.showAxisLabels) 35f else 10f
        val paddingRight = 10f
        val paddingTop = 25f  // مساحة للـ peak label
        val paddingBottom = if (config.showAxisLabels) 25f else 10f

        val chartLeft = rect.left + paddingLeft
        val chartTop = rect.top + paddingTop
        val chartRight = rect.right - paddingRight
        val chartBottom = rect.bottom - paddingBottom
        val chartWidth = chartRight - chartLeft
        val chartHeight = chartBottom - chartTop

        // ═══ 3. الخلفية ═══
        val bgPaint = Paint().apply {
            color = PdfStyleKit.Colors.BG_LIGHT
            isAntiAlias = true
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)

        // ═══ 4. Grid Lines (4 خطوط أفقية) ═══
        if (config.showGrid) {
            val gridPaint = Paint().apply {
                color = PdfStyleKit.Colors.LINE
                strokeWidth = 0.5f
                isAntiAlias = true
            }
            for (i in 0..4) {
                val gridY = chartTop + (chartHeight * i / 4f)
                canvas.drawLine(chartLeft, gridY, chartRight, gridY, gridPaint)

                // Y-axis label
                if (config.showAxisLabels) {
                    val gridValue = maxValue - (valueRange * i / 4f)
                    val labelPaint = Paint().apply {
                        color = PdfStyleKit.Colors.TEXT_MUTED
                        textSize = 8f
                        textAlign = Paint.Align.RIGHT
                        isAntiAlias = true
                    }
                    canvas.drawText(
                        String.format(
                            java.util.Locale.US,
                            if (valueRange / 4f >= 0.1f) "%.1f" else "%.2f",
                            gridValue
                        ),
                        chartLeft - 5f,
                        gridY + 3f,
                        labelPaint
                    )
                }
            }
        }

        // ═══ 5. حساب نقاط الـ X/Y ═══
        val points = data.mapIndexed { index, dp ->
            val x = chartLeft + (chartWidth * index / max(data.size - 1, 1).toFloat())
            val y = chartBottom - (chartHeight * (dp.value - minValue) / valueRange).toFloat()
            Pair(x, y)
        }

        // ═══ 6. رسم الـ Path (Smooth Curve) ═══
        val linePath = Path()
        val fillPath = Path()

        if (points.isNotEmpty()) {
            linePath.moveTo(points[0].first, points[0].second)
            fillPath.moveTo(points[0].first, chartBottom)
            fillPath.lineTo(points[0].first, points[0].second)

            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                
                // Cubic Bezier control points (smooth curve)
                val controlX1 = prev.first + (curr.first - prev.first) / 2f
                val controlY1 = prev.second
                val controlX2 = prev.first + (curr.first - prev.first) / 2f
                val controlY2 = curr.second

                linePath.cubicTo(controlX1, controlY1, controlX2, controlY2, curr.first, curr.second)
                fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, curr.first, curr.second)
            }

            fillPath.lineTo(points.last().first, chartBottom)
            fillPath.close()
        }

        // ═══ 7. رسم الـ Fill (gradient) ═══
        if (config.fillEnabled) {
            val gradient = LinearGradient(
                0f, chartTop, 0f, chartBottom,
                intArrayOf(
                    Color.argb(80, Color.red(config.lineColor), Color.green(config.lineColor), Color.blue(config.lineColor)),
                    Color.argb(0, Color.red(config.lineColor), Color.green(config.lineColor), Color.blue(config.lineColor))
                ),
                null,
                Shader.TileMode.CLAMP
            )
            val fillPaint = Paint().apply {
                shader = gradient
                isAntiAlias = true
            }
            canvas.drawPath(fillPath, fillPaint)
        }

        // ═══ 8. رسم الخط ═══
        val linePaint = Paint().apply {
            color = config.lineColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        canvas.drawPath(linePath, linePaint)

        // ═══ 9. رسم الـ Dots ═══
        if (config.showDots) {
            val dotOuterPaint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }
            val dotInnerPaint = Paint().apply {
                color = config.lineColor
                isAntiAlias = true
            }
            points.forEach { (x, y) ->
                canvas.drawCircle(x, y, 3.5f, dotOuterPaint)
                canvas.drawCircle(x, y, 2f, dotInnerPaint)
            }
        }

        // ═══ 10. Peak Indicator ═══
        if (config.showPeakIndicator) {
            val peakIndex = data.indexOfFirst { it.value == maxValue }
            if (peakIndex >= 0) {
                val (px, py) = points[peakIndex]
                
                // Big highlight dot
                val highlightPaint = Paint().apply {
                    color = config.lineColor
                    isAntiAlias = true
                }
                canvas.drawCircle(px, py, 6f, highlightPaint)
                
                val whiteRing = Paint().apply {
                    color = Color.WHITE
                    isAntiAlias = true
                }
                canvas.drawCircle(px, py, 3f, whiteRing)

                // Peak label
                val peakValue = String.format(java.util.Locale.US, "%.2f%s", maxValue, config.yAxisSuffix)
                val peakPaint = Paint().apply {
                    color = config.lineColor
                    textSize = 9f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                canvas.drawText(peakValue, px, py - 12f, peakPaint)
            }
        }

        // ═══ 11. X-Axis Labels (مع تخطي عشان مايتزحموش) ═══
        if (config.showAxisLabels) {
            val labelPaint = Paint().apply {
                color = PdfStyleKit.Colors.TEXT_MUTED
                textSize = 8f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            
            val skip = max(1, data.size / 7)
            data.forEachIndexed { index, dp ->
                if (index % skip == 0 || index == data.size - 1) {
                    val (x, _) = points[index]
                    canvas.drawText(dp.label, x, chartBottom + 12f, labelPaint)
                }
            }
        }
    }
}
