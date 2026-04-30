package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.utils.pdf.PdfStyleKit

/**
 * 🎴 StatCard - كارت إحصائي صغير
 * 
 * بيعرض: Label + Value + اختيارياً icon ولون مميز
 */
object StatCard {

    data class Config(
        val label: String,
        val value: String,
        val subtitle: String? = null,
        val accentColor: Int = PdfStyleKit.Colors.GOLD,
        val iconChar: String? = null  // e.g., "▲" "●" "◆"
    )

    fun draw(
        canvas: Canvas,
        rect: RectF,
        config: Config,
        fonts: PdfStyleKit.Fonts
    ) {
        // Card background with shadow
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = rect,
            cornerRadius = 10f,
            backgroundColor = PdfStyleKit.Colors.BG_WHITE,
            shadowEnabled = true,
            borderColor = Color.argb(20, Color.red(config.accentColor), Color.green(config.accentColor), Color.blue(config.accentColor))
        )

        // Top accent bar (3px)
        val accentRect = RectF(
            rect.left,
            rect.top,
            rect.right,
            rect.top + 3f
        )
        val accentPaint = Paint().apply {
            color = config.accentColor
            isAntiAlias = true
        }
        canvas.drawRoundRect(accentRect, 10f, 10f, accentPaint)
        // Hide bottom corners
        canvas.drawRect(
            RectF(rect.left, rect.top + 1.5f, rect.right, rect.top + 3f),
            accentPaint
        )

        val padding = 14f

        // Icon (top-right)
        if (config.iconChar != null) {
            val iconBgPaint = Paint().apply {
                color = config.accentColor
                isAntiAlias = true
                alpha = 30
            }
            canvas.drawCircle(
                rect.right - 18f,
                rect.top + 22f,
                10f,
                iconBgPaint
            )

            val iconPaint = Paint().apply {
                color = config.accentColor
                textSize = 12f
                textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            canvas.drawText(
                config.iconChar,
                rect.right - 18f,
                rect.top + 26f,
                iconPaint
            )
        }

        // Label (top-left, uppercase, small)
        val labelPaint = android.text.TextPaint(fonts.label).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
        }
        canvas.drawText(
            config.label.uppercase(),
            rect.left + padding,
            rect.top + 22f,
            labelPaint
        )

        // Value (big, accent color)
        val valuePaint = android.text.TextPaint(fonts.displayMedium).apply {
            color = config.accentColor
            textSize = 22f
        }
        canvas.drawText(
            config.value,
            rect.left + padding,
            rect.top + 50f,
            valuePaint
        )

        // Subtitle (small gray)
        if (config.subtitle != null) {
            val subPaint = android.text.TextPaint(fonts.caption).apply {
                color = PdfStyleKit.Colors.TEXT_MUTED
                textSize = 9f
            }
            canvas.drawText(
                config.subtitle,
                rect.left + padding,
                rect.top + 65f,
                subPaint
            )
        }
    }
}
