package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.utils.pdf.PdfStyleKit
import com.example.usageguard.utils.pdf.TextRenderer

/**
 * 🏆 AppRankItem - صف التطبيق مع ranking badge
 * 
 * بيعرض: Rank circle + App name + Category + Usage + Mini bar
 */
object AppRankItem {

    data class Config(
        val rank: Int,
        val name: String,
        val category: String,
        val usageGB: Double,
        val percentage: Double,
        val maxPercentage: Double = 100.0  // للـ relative bar
    )

    private const val ROW_HEIGHT = 44f

    fun draw(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        config: Config,
        fonts: PdfStyleKit.Fonts
    ): Float {
        // Alternating background for readability
        if (config.rank % 2 == 0) {
            val bgPaint = Paint().apply {
                color = PdfStyleKit.Colors.BG_LIGHT
                isAntiAlias = true
            }
            canvas.drawRoundRect(
                RectF(x, y, x + width, y + ROW_HEIGHT),
                6f, 6f, bgPaint
            )
        }

        // ═══ Rank Badge ═══
        val rankColor = when (config.rank) {
            1 -> PdfStyleKit.Colors.GOLD          // 🥇
            2 -> Color.parseColor("#C0C0C0")      // 🥈 silver
            3 -> Color.parseColor("#CD7F32")      // 🥉 bronze
            else -> PdfStyleKit.Colors.BG_GRAY
        }
        val rankTextColor = if (config.rank <= 3) Color.WHITE else PdfStyleKit.Colors.TEXT_SECONDARY

        // Badge circle
        val badgePaint = Paint().apply {
            color = rankColor
            isAntiAlias = true
        }
        canvas.drawCircle(x + 18f, y + ROW_HEIGHT / 2f, 13f, badgePaint)

        // Top 3 ring
        if (config.rank <= 3) {
            val ringPaint = Paint().apply {
                color = rankColor
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                isAntiAlias = true
                alpha = 100
            }
            canvas.drawCircle(x + 18f, y + ROW_HEIGHT / 2f, 16f, ringPaint)
        }

        // Rank number
        val rankPaint = Paint().apply {
            color = rankTextColor
            textSize = 11f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        canvas.drawText(
            "${config.rank}",
            x + 18f,
            y + ROW_HEIGHT / 2f + 4f,
            rankPaint
        )

        // ═══ App Name ═══
        val nameStartX = x + 40f
        val namePaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = PdfStyleKit.Colors.TEXT_PRIMARY
            textSize = 12f
        }
        val truncatedName = TextRenderer.truncateText(
            config.name, namePaint, width * 0.4f
        )
        canvas.drawText(truncatedName, nameStartX, y + 18f, namePaint)

        // ═══ Category Tag ═══
        val categoryPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 8.5f
        }
        canvas.drawText(
            config.category,
            nameStartX,
            y + 32f,
            categoryPaint
        )

        // ═══ Mini Progress Bar ═══
        val barX = nameStartX + width * 0.4f + 10f
        val barY = y + ROW_HEIGHT / 2f - 3f
        val barWidth = width * 0.25f
        val progress = (config.percentage / config.maxPercentage).toFloat().coerceIn(0f, 1f)

        PdfStyleKit.drawProgressBar(
            canvas = canvas,
            x = barX,
            y = barY,
            width = barWidth,
            height = 6f,
            progress = progress,
            fillColor = PdfStyleKit.Colors.GOLD,
            trackColor = PdfStyleKit.Colors.BG_GRAY
        )

        // ═══ Usage Value (right) ═══
        val valuePaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = PdfStyleKit.Colors.GOLD_DARK
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            String.format(java.util.Locale.US, "%.2f GB", config.usageGB),
            x + width - 10f,
            y + 16f,
            valuePaint
        )

        // Percentage
        val percentPaint = android.text.TextPaint(fonts.caption).apply {
            color = PdfStyleKit.Colors.TEXT_MUTED
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            String.format(java.util.Locale.US, "%.1f%%", config.percentage),
            x + width - 10f,
            y + 30f,
            percentPaint
        )

        return ROW_HEIGHT
    }
}
