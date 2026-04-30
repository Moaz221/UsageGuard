package com.example.usageguard.utils.pdf.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.usageguard.utils.pdf.PdfStyleKit

/**
 * 📋 DataTable - جدول مرتب وأنيق
 */
object DataTable {

    data class Column(
        val header: String,
        val widthWeight: Float,  // نسبة العرض (e.g., 0.3f)
        val alignment: Paint.Align = Paint.Align.LEFT
    )

    data class Row(
        val cells: List<String>,
        val highlight: Boolean = false  // لو true → خلفية ذهبية فاتحة
    )

    private const val HEADER_HEIGHT = 28f
    private const val ROW_HEIGHT = 24f

    fun draw(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        columns: List<Column>,
        rows: List<Row>,
        fonts: PdfStyleKit.Fonts,
        maxRows: Int = Int.MAX_VALUE
    ): Float {
        val totalWeight = columns.sumOf { it.widthWeight.toDouble() }.toFloat()
        val colWidths = columns.map { (it.widthWeight / totalWeight) * width }
        val colXs = mutableListOf<Float>()
        var currentX = x
        colWidths.forEach {
            colXs.add(currentX)
            currentX += it
        }

        // ═══ Header ═══
        val headerRect = RectF(x, y, x + width, y + HEADER_HEIGHT)
        val headerPaint = Paint().apply {
            color = PdfStyleKit.Colors.GOLD_DARK
            isAntiAlias = true
        }
        canvas.drawRoundRect(headerRect, 6f, 6f, headerPaint)

        val headerTextPaint = android.text.TextPaint(fonts.bodyBold).apply {
            color = Color.WHITE
            textSize = 11f
        }

        columns.forEachIndexed { i, col ->
            headerTextPaint.textAlign = col.alignment
            val cellX = when (col.alignment) {
                Paint.Align.LEFT -> colXs[i] + 10f
                Paint.Align.RIGHT -> colXs[i] + colWidths[i] - 10f
                Paint.Align.CENTER -> colXs[i] + colWidths[i] / 2f
            }
            canvas.drawText(col.header, cellX, y + 18f, headerTextPaint)
        }

        // ═══ Rows ═══
        var rowY = y + HEADER_HEIGHT
        val rowsToDraw = rows.take(maxRows)

        rowsToDraw.forEachIndexed { rowIndex, row ->
            // Alternating background
            val bgColor = when {
                row.highlight -> Color.argb(40, 212, 160, 23)  // Gold tint
                rowIndex % 2 == 0 -> PdfStyleKit.Colors.BG_LIGHT
                else -> Color.TRANSPARENT
            }
            if (bgColor != Color.TRANSPARENT) {
                val rowBgPaint = Paint().apply {
                    color = bgColor
                    isAntiAlias = true
                }
                canvas.drawRect(
                    RectF(x, rowY, x + width, rowY + ROW_HEIGHT),
                    rowBgPaint
                )
            }

            // Cells
            val rowTextPaint = android.text.TextPaint(fonts.body).apply {
                color = PdfStyleKit.Colors.TEXT_PRIMARY
                textSize = 10f
            }

            row.cells.forEachIndexed { colIndex, cellText ->
                if (colIndex >= columns.size) return@forEachIndexed
                val col = columns[colIndex]
                rowTextPaint.textAlign = col.alignment
                val cellX = when (col.alignment) {
                    Paint.Align.LEFT -> colXs[colIndex] + 10f
                    Paint.Align.RIGHT -> colXs[colIndex] + colWidths[colIndex] - 10f
                    Paint.Align.CENTER -> colXs[colIndex] + colWidths[colIndex] / 2f
                }
                canvas.drawText(cellText, cellX, rowY + 16f, rowTextPaint)
            }

            rowY += ROW_HEIGHT
        }

        // Bottom border
        PdfStyleKit.drawDivider(
            canvas = canvas,
            startX = x,
            endX = x + width,
            y = rowY,
            color = PdfStyleKit.Colors.BG_GRAY
        )

        return rowY - y  // total height used
    }
}
