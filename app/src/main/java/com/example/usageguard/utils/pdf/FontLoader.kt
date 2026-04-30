package com.example.usageguard.utils.pdf

import android.content.Context
import android.graphics.Typeface
import android.util.Log

/**
 * 🔤 FontLoader - تحميل الخطوط المخصصة من assets
 * 
 * بيعمل cache للخطوط عشان مايحملهاش كل مرة.
 */
object FontLoader {

    private const val TAG = "FontLoader"
    private val cache = mutableMapOf<String, Typeface>()

    // ═══════════════════════════════════════════════
    // 🎨 Available Fonts
    // ═══════════════════════════════════════════════
    
    /** Cairo Regular - للنصوص العادية (يدعم العربي) */
    fun cairoRegular(context: Context): Typeface =
        loadFont(context, "fonts/Cairo-Regular.ttf", Typeface.NORMAL)

    /** Cairo Bold - للعناوين (يدعم العربي) */
    fun cairoBold(context: Context): Typeface =
        loadFont(context, "fonts/Cairo-Bold.ttf", Typeface.BOLD)

    /** Cairo SemiBold - للـ subtitles */
    fun cairoSemiBold(context: Context): Typeface =
        loadFont(context, "fonts/Cairo-SemiBold.ttf", Typeface.NORMAL)

    /** Galdeano - للأرقام الكبيرة (display) */
    fun galdeano(context: Context): Typeface =
        loadFont(context, "fonts/Galdeano-Regular.ttf", Typeface.NORMAL)

    /** Protest Revolution - للـ branding (logo / cover) */
    fun protestRevolution(context: Context): Typeface =
        loadFont(context, "fonts/ProtestRevolution-Regular.ttf", Typeface.NORMAL)

    // ═══════════════════════════════════════════════
    // 🔧 Internal Loader
    // ═══════════════════════════════════════════════
    private fun loadFont(context: Context, path: String, fallbackStyle: Int): Typeface {
        // Check cache first
        cache[path]?.let { return it }

        return try {
            val typeface = Typeface.createFromAsset(context.assets, path)
            cache[path] = typeface
            Log.d(TAG, "✅ Loaded font: $path")
            typeface
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to load font: $path - using fallback", e)
            Typeface.create(Typeface.DEFAULT, fallbackStyle)
        }
    }

    /** Clear cache (للـ testing فقط) */
    fun clearCache() {
        cache.clear()
    }
}
