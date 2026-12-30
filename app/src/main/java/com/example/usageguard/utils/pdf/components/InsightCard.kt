package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.TextRenderer

/**
 * 💡 InsightCard - كارت يعرض رؤية/نصيحة
 * 
 * أنواع: WARNING / INFO / SUCCESS / TIP
 */
object InsightCard {

    enum class Type(val color: Int, val symbol: String, val labelEn: String) {
        WARNING(PdfStyleKit.Colors.WARNING, "!", "تحذير"),
        DANGER(PdfStyleKit.Colors.DANGER, "✕", "تنبيه"),
        SUCCESS(PdfStyleKit.Colors.SUCCESS, "✓", "كويس"),
        INFO(PdfStyleKit.Colors.INFO, "i", "معلومة"),
        TIP(PdfStyleKit.Colors.GOLD, "★", "نصيحة")
    }

    data class Config(
        val type: Type,
        val title: String,
        val message: String
    )

    /**
     * Draw insight card. Returns the actual height used.
     */
    fun draw(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        config: Config,
        fonts: PdfStyleKit.Fonts
    ): Float {
        val padding = 14f
        val iconSize = 28f
        val textStartX = x + padding + iconSize + 10f
        val textWidth = (width - padding * 2 - iconSize - 10f).toInt()

        val safeMessage = PdfStyleKit.latinDigits(config.message)
        val safeTitle = PdfStyleKit.latinDigits(config.title)

        // Measure message height first
        val messagePaint = android.text.TextPaint(fonts.body).apply {
            color = PdfStyleKit.Colors.TEXT_SECONDARY
            textSize = 11f
        }
        val messageHeight = TextRenderer.measureTextHeight(
            safeMessage, messagePaint, textWidth
        )

        val cardHeight = (padding * 2 + 22f + 6f + messageHeight).coerceAtLeast(60f)
        val rect = RectF(x, y, x + width, y + cardHeight)

        // Card background (light tint of accent color)
        val bgColor = Color.argb(
            20,
            Color.red(config.type.color),
            Color.green(config.type.color),
            Color.blue(config.type.color)
        )
        PdfStyleKit.drawCard(
            canvas = canvas,
            rect = rect,
            cornerRadius = 10f,
            backgroundColor = bgColor,
            shadowEnabled = false,
            borderColor = Color.argb(
                60,
                Color.red(config.type.color),
                Color.green(config.type.color),
                Color.blue(config.type.color)
            )
        )

        // Left accent stripe (4px)
        val stripePaint = Paint().apply {
            color = config.type.color
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(x, y, x + 4f, y + cardHeight),
            2f, 2f, stripePaint
        )

        // Icon circle
        val iconBgPaint = Paint().apply {
            color = config.type.color
            isAntiAlias = true
        }
        canvas.drawCircle(
            x + padding + iconSize / 2f,
            y + padding + iconSize / 2f,
            iconSize / 2f,
            iconBgPaint
        )

        // Icon symbol
        val symbolPaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        canvas.drawText(
            config.type.symbol,
            x + padding + iconSize / 2f,
            y + padding + iconSize / 2f + 5f,
            symbolPaint
        )

        // Type label (small uppercase)
        val typeLabelPaint = android.text.TextPaint(fonts.label).apply {
            color = config.type.color
            textSize = 8f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.15f
        }
        canvas.drawText(
            config.type.labelEn,
            textStartX,
            y + padding + 3f,
            typeLabelPaint
        )

        // Title
        val titlePaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 13f
        }
        canvas.drawText(
            safeTitle,
            textStartX,
            y + padding + 20f,
            titlePaint
        )

        // Message (multi-line)
        TextRenderer.drawSmartText(
            canvas = canvas,
            text = safeMessage,
            paint = messagePaint,
            x = textStartX,
            y = y + padding + 35f,
            maxWidth = textWidth,
            alignment = Layout.Alignment.ALIGN_NORMAL
        )

        return cardHeight
    }
}
