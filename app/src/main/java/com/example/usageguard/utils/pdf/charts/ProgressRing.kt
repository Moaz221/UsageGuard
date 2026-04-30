package com.example.usageguard.utils.pdf.charts

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.example.usageguard.utils.pdf.PdfStyleKit

/**
 * ⭕ ProgressRing - حلقة تقدم دائرية
 * 
 * مفيدة للـ KPIs (e.g., "75% of limit used")
 */
object ProgressRing {

    data class Config(
        val strokeWidth: Float = 8f,
        val trackColor: Int = PdfStyleKit.Colors.BG_GRAY,
        val fillColor: Int? = null,  // null = smart color based on percentage
        val showPercentage: Boolean = true,
        val showLabel: Boolean = true,
        val label: String = ""
    )

    fun draw(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        progress: Float,  // 0f..∞ (مش محدود بـ 1)
        config: Config = Config()
    ) {
        // ✅ النسبة الحقيقية (ممكن تتخطى 100%)
        val rawPercent = (progress * 100).coerceAtLeast(0f)
        val isOverLimit = rawPercent > 100f
        
        // اللون الذكي حسب النسبة الحقيقية
        val color = config.fillColor ?: PdfStyleKit.getStatusColor(rawPercent.toDouble())

        val ringRect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        // ═══ Track (full circle) ═══
        val trackPaint = Paint().apply {
            this.color = config.trackColor
            style = Paint.Style.STROKE
            strokeWidth = config.strokeWidth
            isAntiAlias = true
        }
        canvas.drawCircle(centerX, centerY, radius, trackPaint)

        // ═══ Progress arc (الـ visual يفضل full circle لو exceeded) ═══
        val visualProgress = progress.coerceIn(0f, 1f)
        val sweepAngle = 360f * visualProgress
        val fillPaint = Paint().apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = config.strokeWidth
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }
        canvas.drawArc(ringRect, -90f, sweepAngle, false, fillPaint)

        // ═══ لو exceeded - ارسم arc ثاني فوقه بلون داكن ═══
        if (isOverLimit) {
            val overflowPaint = Paint().apply {
                this.color = PdfStyleKit.Colors.DANGER
                style = Paint.Style.STROKE
                strokeWidth = config.strokeWidth + 2f
                strokeCap = Paint.Cap.ROUND
                isAntiAlias = true
                alpha = 200
            }
            canvas.drawArc(ringRect, -90f, 360f, false, overflowPaint)
        }

        // ═══ Center text (النسبة الحقيقية) ═══
        if (config.showPercentage) {
            val displayInt = rawPercent.toInt()
            
            // لو الرقم كبير، نقلل الـ font size
            val fontSize = when {
                displayInt >= 1000 -> radius * 0.32f  // 1000%+
                displayInt >= 100 -> radius * 0.38f   // 100-999%
                else -> radius * 0.45f                 // 0-99%
            }
            
            val percentPaint = Paint().apply {
                this.color = color
                textSize = fontSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            val textY = if (config.showLabel) centerY - 2f 
                        else centerY + percentPaint.textSize / 3f
            canvas.drawText(
                "${displayInt}%",
                centerX,
                textY,
                percentPaint
            )
        }

        // ═══ Label تحت الرقم ═══
        if (config.showLabel) {
            val labelText = if (isOverLimit) "EXCEEDED" else config.label
            val labelColor = if (isOverLimit) PdfStyleKit.Colors.DANGER 
                             else PdfStyleKit.Colors.TEXT_MUTED
            
            val labelPaint = Paint().apply {
                this.color = labelColor
                textSize = radius * 0.18f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                if (isOverLimit) {
                    typeface = Typeface.DEFAULT_BOLD
                    letterSpacing = 0.1f
                }
            }
            canvas.drawText(
                labelText,
                centerX,
                centerY + radius * 0.35f,
                labelPaint
            )
        }
    }
}
