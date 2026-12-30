package com.example.usageguard.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usageguard.ui.theme.AppColors

/**
 * كاش بسيط للأيقونات: الرسم بيتعمل مرة واحدة لكل تطبيق بدل كل مرة الصف يترسم
 * (قوايم التطبيقات بتعيد الرسم كتير وقت السكرول).
 */
private val iconCache = android.util.LruCache<String, Bitmap>(96)

private fun cachedIcon(packageName: String): Bitmap? = iconCache.get(packageName)

// ⭐ دالة مساعدة لتحويل Drawable لـ Bitmap
private fun Drawable.toBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(
        intrinsicWidth.coerceAtLeast(1),
        intrinsicHeight.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap
}

// ⭐ الكومبوننت الرئيسي لعرض الأيقونة
@Composable
fun AppIcon(
    packageName: String,
    modifier: Modifier = Modifier,
    cornerRadius: Int = 12,
    circle: Boolean = false
) {
    val context = LocalContext.current
    val shape = if (circle) CircleShape else RoundedCornerShape(cornerRadius.dp)

    // ⭐ نحمل الأيقونة مرة واحدة فقط (كاش + remember) — الأيقونة الحقيقية من النظام
    val iconPainter = remember(packageName) {
        try {
            val bitmap = cachedIcon(packageName) ?: run {
                val pm = context.packageManager
                val drawable = try {
                    pm.getApplicationIcon(packageName)
                } catch (e: Exception) {
                    // التطبيق اتشال أو مش موجود: أيقونة النظام الافتراضية بدل بلوك فاضي
                    context.getDrawable(android.R.drawable.sym_def_app_icon)
                } ?: context.getDrawable(android.R.drawable.sym_def_app_icon)
                drawable!!.toBitmap().also { iconCache.put(packageName, it) }
            }
            BitmapPainter(bitmap.asImageBitmap())
        } catch (e: Exception) {
            null
        }
    }

    if (iconPainter != null) {
        Image(
            painter = iconPainter,
            contentDescription = null,
            modifier = modifier.clip(shape)
        )
    } else {
        // ⭐ Fallback لو مفيش أيقونة
        Box(
            modifier = modifier
                .clip(shape)
                .background(AppColors.TrackGray),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                painter = androidx.compose.ui.res.painterResource(android.R.drawable.sym_def_app_icon),
                contentDescription = null,
                tint = AppColors.TextGray,
                modifier = Modifier.fillMaxSize(0.7f)
            )
        }
    }
}
