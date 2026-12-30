package com.example.usageguard.utils.pdf

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint

/**
 * 🎨 PdfStyleKit - مكتبة الستايلات الموحدة لتقارير UsageGuard
 * 
 * فيها كل الألوان، الخطوط، والـ helpers لرسم العناصر الموحدة.
 */
object PdfStyleKit {

    // ═══════════════════════════════════════════════
    // 📐 Page Dimensions (A4)
    // ═══════════════════════════════════════════════
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN = 40f
    const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    // ═══════════════════════════════════════════════
    // 🎨 Color Palette
    // ═══════════════════════════════════════════════
    object Colors {
        // Brand Gold
        val GOLD_LIGHT = Color.parseColor("#FFD469")
        val GOLD = Color.parseColor("#F5B31B")
        val GOLD_DARK = Color.parseColor("#E8A311")
        val GOLD_DEEP = Color.parseColor("#B8790C")

        // Backgrounds
        // دارك زي التطبيق: #0B0B10 خلفية، #13131B كارت، #23232B خط
        val BG_WHITE = Color.parseColor("#0B0B10")
        val BG_CREAM = Color.parseColor("#12121A")
        val BG_LIGHT = Color.parseColor("#13131B")
        val BG_GRAY = Color.parseColor("#1B1B24")
        val LINE = Color.parseColor("#23232B")

        // Text
        val TEXT_PRIMARY = Color.parseColor("#F5F5F5")
        val TEXT_SECONDARY = Color.parseColor("#C9C9D1")
        val TEXT_MUTED = Color.parseColor("#8E8E93")
        val TEXT_LIGHT = Color.parseColor("#5F5F6A")

        // Status
        val SUCCESS = Color.parseColor("#F5B31B")
        val WARNING = Color.parseColor("#F59E0B")
        val DANGER = Color.parseColor("#EF4444")
        val INFO = Color.parseColor("#FFD469")

        // Chart Colors (palette)
        val CHART_PALETTE = listOf(
            Color.parseColor("#D4A017"), // Gold
            Color.parseColor("#3B82F6"), // Blue
            Color.parseColor("#34C759"), // Green
            Color.parseColor("#F59E0B"), // Orange
            Color.parseColor("#8B5CF6"), // Purple
            Color.parseColor("#EC4899"), // Pink
            Color.parseColor("#06B6D4"), // Cyan
            Color.parseColor("#EF4444")  // Red
        )

        // Shadow
        val SHADOW = Color.argb(40, 0, 0, 0)
        val SHADOW_LIGHT = Color.argb(20, 0, 0, 0)
    }

    // ═══════════════════════════════════════════════
    // 📝 Typography (تحتاج Context لتحميل الخطوط)
    // ═══════════════════════════════════════════════
    class Fonts(context: Context) {

        private val cairoRegular = FontLoader.cairoRegular(context)
        private val cairoBold = FontLoader.cairoBold(context)
        private val cairoSemiBold = FontLoader.cairoSemiBold(context)
        private val galdeano = FontLoader.galdeano(context)
        private val protestRevolution = FontLoader.protestRevolution(context)

        /** للـ branding في الـ Cover (UsageGuard) */
        val brand = TextPaint().apply {
            color = Colors.GOLD_DARK
            textSize = 36f
            typeface = protestRevolution
            isAntiAlias = true
            letterSpacing = 0.05f
        }

        /** للأرقام الكبيرة (45.32 GB) */
        val display = TextPaint().apply {
            color = Colors.GOLD_DARK
            textSize = 48f
            typeface = galdeano
            isAntiAlias = true
        }

        /** للأرقام المتوسطة (KPIs) */
        val displayMedium = TextPaint().apply {
            color = Colors.GOLD_DARK
            textSize = 28f
            typeface = galdeano
            isAntiAlias = true
        }

        /** عناوين الصفحات */
        val title = TextPaint().apply {
            color = Colors.TEXT_PRIMARY
            textSize = 22f
            typeface = cairoBold
            isAntiAlias = true
        }

        /** عناوين الأقسام */
        val subtitle = TextPaint().apply {
            color = Colors.TEXT_PRIMARY
            textSize = 16f
            typeface = cairoSemiBold
            isAntiAlias = true
        }

        /** نص عادي */
        val body = TextPaint().apply {
            color = Colors.TEXT_SECONDARY
            textSize = 12f
            typeface = cairoRegular
            isAntiAlias = true
        }

        /** نص عريض */
        val bodyBold = TextPaint().apply {
            color = Colors.TEXT_PRIMARY
            textSize = 12f
            typeface = cairoBold
            isAntiAlias = true
        }

        /** كابشن صغير */
        val caption = TextPaint().apply {
            color = Colors.TEXT_MUTED
            textSize = 9f
            typeface = cairoRegular
            isAntiAlias = true
        }

        /** Labels (uppercase usually) */
        val label = TextPaint().apply {
            color = Colors.TEXT_MUTED
            textSize = 10f
            typeface = cairoBold
            isAntiAlias = true
            letterSpacing = 0.1f
        }

        /** نص أبيض على خلفية ذهبية */
        val onGold = TextPaint().apply {
            color = Colors.BG_WHITE
            textSize = 14f
            typeface = cairoBold
            isAntiAlias = true
        }

        /** نص ذهبي */
        val gold = TextPaint().apply {
            color = Colors.GOLD_DARK
            textSize = 14f
            typeface = cairoBold
            isAntiAlias = true
        }
    }

    // ═══════════════════════════════════════════════
    // 🛡️ Logo Drawer
    // ═══════════════════════════════════════════════
    fun drawLogo(canvas: Canvas, x: Float, y: Float, size: Float, color: Int = Colors.GOLD) {
        // Shield outline
        val shield = Path().apply {
            val w = size
            val h = size * 1.15f
            
            moveTo(x + w * 0.5f, y)
            lineTo(x + w, y + h * 0.15f)
            lineTo(x + w, y + h * 0.55f)
            cubicTo(
                x + w, y + h * 0.85f,
                x + w * 0.75f, y + h,
                x + w * 0.5f, y + h
            )
            cubicTo(
                x + w * 0.25f, y + h,
                x, y + h * 0.85f,
                x, y + h * 0.55f
            )
            lineTo(x, y + h * 0.15f)
            close()
        }

        // Gradient fill
        val gradient = LinearGradient(
            x, y, x + size, y + size,
            intArrayOf(Colors.GOLD_LIGHT, color, Colors.GOLD_DARK),
            null,
            Shader.TileMode.CLAMP
        )

        val shieldPaint = Paint().apply {
            this.shader = gradient
            isAntiAlias = true
        }
        canvas.drawPath(shield, shieldPaint)

        // Inner border
        val borderPaint = Paint().apply {
            this.color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = size * 0.04f
            isAntiAlias = true
            alpha = 180
        }
        canvas.drawPath(shield, borderPaint)

        // Checkmark inside
        val check = Path().apply {
            moveTo(x + size * 0.28f, y + size * 0.55f)
            lineTo(x + size * 0.45f, y + size * 0.72f)
            lineTo(x + size * 0.72f, y + size * 0.38f)
        }

        val checkPaint = Paint().apply {
            this.color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = size * 0.08f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        canvas.drawPath(check, checkPaint)
    }

    // ═══════════════════════════════════════════════
    // 📦 Card with Shadow
    // ═══════════════════════════════════════════════
    fun drawCard(
        canvas: Canvas,
        rect: RectF,
        cornerRadius: Float = 12f,
        backgroundColor: Int = Colors.BG_WHITE,
        shadowEnabled: Boolean = true,
        borderColor: Int? = null
    ) {
        // Shadow
        if (shadowEnabled) {
            val shadowPaint = Paint().apply {
                color = Colors.SHADOW
                isAntiAlias = true
                maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
            }
            val shadowRect = RectF(rect).apply {
                offset(0f, 3f)
            }
            canvas.drawRoundRect(shadowRect, cornerRadius, cornerRadius, shadowPaint)
        }

        // Background
        val bgPaint = Paint().apply {
            color = backgroundColor
            isAntiAlias = true
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)

        // Border
        if (borderColor != null) {
            val borderPaint = Paint().apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = 1f
                isAntiAlias = true
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
        }
    }

    // ═══════════════════════════════════════════════
    // 🌈 Gradient Background
    // ═══════════════════════════════════════════════
    fun drawGradientRect(
        canvas: Canvas,
        rect: RectF,
        colors: IntArray,
        cornerRadius: Float = 0f,
        vertical: Boolean = false
    ) {
        val gradient = if (vertical) {
            LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                colors, null, Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                rect.left, rect.top, rect.right, rect.top,
                colors, null, Shader.TileMode.CLAMP
            )
        }

        val paint = Paint().apply {
            shader = gradient
            isAntiAlias = true
        }

        if (cornerRadius > 0) {
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
        } else {
            canvas.drawRect(rect, paint)
        }
    }

    // ═══════════════════════════════════════════════
    // 📏 Divider Line
    // ═══════════════════════════════════════════════
    fun drawDivider(
        canvas: Canvas,
        startX: Float,
        endX: Float,
        y: Float,
        color: Int = Colors.BG_GRAY,
        thickness: Float = 1f
    ) {
        val paint = Paint().apply {
            this.color = color
            strokeWidth = thickness
            isAntiAlias = true
        }
        canvas.drawLine(startX, y, endX, y, paint)
    }

    // ═══════════════════════════════════════════════
    // 🎯 Section Title with accent bar
    // ═══════════════════════════════════════════════
    fun drawSectionTitle(
        canvas: Canvas,
        title: String,
        x: Float,
        y: Float,
        accentColor: Int = Colors.GOLD,
        fonts: Fonts? = null
    ) {
        // Accent bar (vertical)
        val barPaint = Paint().apply {
            color = accentColor
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(x, y - 14f, x + 4f, y + 4f),
            2f, 2f, barPaint
        )

        // Title text
        val titlePaint = fonts?.subtitle ?: Paint().apply {
            color = Colors.TEXT_PRIMARY
            textSize = 16f
            isAntiAlias = true
        }
        canvas.drawText(title, x + 12f, y, titlePaint)
    }

    // ═══════════════════════════════════════════════
    // 📊 Progress Bar
    // ═══════════════════════════════════════════════
    fun drawProgressBar(
        canvas: Canvas,
        x: Float, y: Float,
        width: Float, height: Float,
        progress: Float, // 0f..1f
        fillColor: Int = Colors.GOLD,
        trackColor: Int = Colors.BG_GRAY
    ) {
        val cornerRadius = height / 2f

        // Track
        val trackPaint = Paint().apply {
            color = trackColor
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(x, y, x + width, y + height),
            cornerRadius, cornerRadius, trackPaint
        )

        // Fill
        val fillWidth = width * progress.coerceIn(0f, 1f)
        if (fillWidth > 0) {
            val fillPaint = Paint().apply {
                color = fillColor
                isAntiAlias = true
            }
            canvas.drawRoundRect(
                RectF(x, y, x + fillWidth, y + height),
                cornerRadius, cornerRadius, fillPaint
            )
        }
    }

    // ═══════════════════════════════════════════════
    // 🎨 Smart Color (based on percentage)
    // ═══════════════════════════════════════════════
    fun getStatusColor(percentage: Double): Int {
        return when {
            percentage >= 90 -> Colors.DANGER
            percentage >= 70 -> Colors.WARNING
            percentage >= 50 -> Colors.GOLD
            else -> Colors.SUCCESS
        }
    }

    // ═══════════════════════════════════════════════
    // 🔢 Format Helpers
    // ═══════════════════════════════════════════════
    /**
     * عزل الأرقام (و%s والوحدات) في مقطع LTR عشان متتقلبش جوه نص عربي
     */
    fun isolateNumbers(text: String): String {
        val regex = Regex("""(\d+(?:\.\d+)?\s*(?:جيجابايت|جيجا|GB|%)?)""")
        return regex.replace(text) { m ->
            val v = m.value
            if (v.isEmpty()) v else "\u202A$v\u202C"
        }
    }

    /** يحوّل أي أرقام عربية-هندية لأرقام لاتينية */
    fun latinDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                    in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun formatGB(value: Double): String = String.format(java.util.Locale.US, "%.2f GB", value)
    fun formatPercent(value: Double): String = String.format(java.util.Locale.US, "%.1f%%", value)
    fun formatPercentInt(value: Double): String = "${value.toInt()}%"
}
