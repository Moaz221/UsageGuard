package com.example.usageguard.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
    cornerRadius: Int = 12
) {
    val context = LocalContext.current
    
    // ⭐ نحمل الأيقونة مرة واحدة فقط (remember عشان الـ Performance)
    val iconPainter = remember(packageName) {
        try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            BitmapPainter(drawable.toBitmap().asImageBitmap())
        } catch (e: Exception) {
            null // لو التطبيق مش موجود أو حصل خطأ
        }
    }

    if (iconPainter != null) {
        Image(
            painter = iconPainter,
            contentDescription = "أيقونة التطبيق",
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius.dp))
        )
    } else {
        // ⭐ Fallback لو مفيش أيقونة
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius.dp))
                .background(AppColors.TrackGray),
            contentAlignment = Alignment.Center
        ) {
            Text("APP", fontSize = 9.sp)
        }
    }
}
