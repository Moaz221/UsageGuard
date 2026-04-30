package com.example.usageguard.utils.pdf

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint

/**
 * ✍️ TextRenderer - رسم النصوص بدعم RTL والعربي
 * 
 * يستخدم StaticLayout بدل canvas.drawText() عشان:
 * - يدعم العربي (RTL)
 * - يدعم الـ wrapping تلقائياً
 * - يدعم multi-line
 */
object TextRenderer {

    /**
     * رسم نص عادي (LTR - English)
     */
    fun drawText(
        canvas: Canvas,
        text: String,
        paint: Paint,
        x: Float,
        y: Float
    ) {
        canvas.drawText(text, x, y, paint)
    }

    /**
     * رسم نص بدعم RTL + wrapping
     * 
     * @param maxWidth أقصى عرض للنص (بيلف لو زاد)
     * @param alignment محاذاة النص
     * @param isRtl لو true → RTL (عربي), false → LTR (إنجليزي)
     */
    fun drawSmartText(
        canvas: Canvas,
        text: String,
        paint: Paint,
        x: Float,
        y: Float,
        maxWidth: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        isRtl: Boolean = isArabic(text)
    ): Float {
        val textPaint = if (paint is TextPaint) paint else TextPaint(paint)

        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxWidth)
            .setAlignment(alignment)
            .setTextDirection(
                if (isRtl) TextDirectionHeuristics.RTL
                else TextDirectionHeuristics.LTR
            )
            .setLineSpacing(0f, 1.2f)
            .setIncludePad(false)
            .build()

        canvas.save()
        // y - paint.textSize عشان يحاذي النص من baseline
        canvas.translate(x, y - paint.textSize)
        layout.draw(canvas)
        canvas.restore()

        return layout.height.toFloat()
    }

    /**
     * رسم نص ثنائي اللغة (عربي + إنجليزي جنب بعض)
     */
    fun drawBilingualText(
        canvas: Canvas,
        englishText: String,
        arabicText: String,
        paint: Paint,
        x: Float,
        y: Float,
        maxWidth: Int
    ) {
        // English on the left
        canvas.drawText(englishText, x, y, paint)

        // Arabic on the right (RTL)
        val arabicPaint = TextPaint(paint).apply {
            textAlign = Paint.Align.RIGHT
        }
        drawSmartText(
            canvas = canvas,
            text = arabicText,
            paint = arabicPaint,
            x = x + maxWidth.toFloat(),
            y = y,
            maxWidth = maxWidth,
            alignment = Layout.Alignment.ALIGN_OPPOSITE,
            isRtl = true
        )
    }

    /**
     * قياس عرض النص
     */
    fun measureText(text: String, paint: Paint): Float {
        return paint.measureText(text)
    }

    /**
     * قياس ارتفاع النص (مهم للـ layout)
     */
    fun measureTextHeight(text: String, paint: Paint, maxWidth: Int): Int {
        val textPaint = if (paint is TextPaint) paint else TextPaint(paint)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxWidth)
            .setLineSpacing(0f, 1.2f)
            .setIncludePad(false)
            .build()
        return layout.height
    }

    /**
     * كشف لو النص عربي
     */
    fun isArabic(text: String): Boolean {
        return text.any { char ->
            val code = char.code
            // Arabic block: U+0600 - U+06FF
            // Arabic Supplement: U+0750 - U+077F
            // Arabic Extended-A: U+08A0 - U+08FF
            code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x08A0..0x08FF ||
            code in 0xFB50..0xFDFF || // Arabic Presentation Forms-A
            code in 0xFE70..0xFEFF    // Arabic Presentation Forms-B
        }
    }

    /**
     * تقسيم النص إلى سطور (للـ truncation)
     */
    fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text

        var truncated = text
        while (paint.measureText("$truncated...") > maxWidth && truncated.length > 1) {
            truncated = truncated.dropLast(1)
        }
        return "$truncated..."
    }
}
