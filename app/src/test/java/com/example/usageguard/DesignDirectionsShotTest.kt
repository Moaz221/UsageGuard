package com.example.usageguard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * أربع اتجاهات تصميم مختلفة للهوم، على نفس الترتيب المتفق عليه:
 * الكلي (موبايل + واي فاي) → الباقة كسياق → التوزيع → مين بياكل أكتر → التطبيقات آخر حاجة.
 * ده ملف رندر بس، مش مربوط بالتطبيق.
 */
private class Dir {
    val totalValue = "1.62"; val totalUnit = "GB"
    val cap = "2.00 GB"; val left = "389 MB"; val pct = 81
    val mobile = "1.12 GB"; val wifi = "512 MB"
    val top = listOf("YouTube" to "240 MB", "Instagram" to "180 MB", "Gangster Vegas" to "96 MB")
    val apps = listOf("Instagram" to "20 MB", "YouTube" to "12 MB", "Chrome" to "8 MB", "WhatsApp" to "3 MB")
}
private val D = Dir()

@Composable
private fun label(t: String, c: Color, size: Int = 12, w: FontWeight = FontWeight.Normal) {
    Text(t, color = c, fontSize = size.sp, fontWeight = w, maxLines = 2)
}

// ───────────────────────── ١) نيون جيمينج ─────────────────────────
@Composable
private fun DirectionNeon() {
    val bg = Color(0xFF05060A)
    val accent = Color(0xFFC8FF3D)
    val dim = Color(0xFF6B7280)
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            label("ENDURE FLOW", accent, 16, FontWeight.Black)
            Box(Modifier.clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                label("مباشر", accent, 11, FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        // الهيرو
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0D14))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                .padding(16.dp)
        ) {
            Column {
                label("الاستهلاك الكلي", dim, 11, FontWeight.Bold)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(D.totalValue, color = accent, fontSize = 84.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(6.dp))
                    Text(D.totalUnit, color = accent.copy(alpha = 0.8f), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 14.dp))
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.padding(bottom = 16.dp).clip(RoundedCornerShape(3.dp)).border(1.dp, accent, RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        label("${D.pct}%", accent, 12, FontWeight.Bold)
                    }
                }
                label("موبايل + واي فاي", dim, 12)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.15f))) {
                    Box(Modifier.fillMaxWidth(0.81f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(accent))
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    label("الباقة ${D.cap}", dim, 11)
                    label("فاضل ${D.left}", accent, 11, FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // التوزيع
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)).border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(6.dp)).padding(12.dp)) {
                Column {
                    label("توزيع النت", dim, 11, FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    label("موبايل", Color.White, 12); label(D.mobile, accent, 15, FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    label("واي فاي", Color.White, 12); label(D.wifi, Color(0xFF9CA3AF), 15, FontWeight.Bold)
                }
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)).border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(6.dp)).padding(12.dp)) {
                Column {
                    label("مين بياكل أكتر", dim, 11, FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    D.top.forEach { (n, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            label(n, Color.White, 11); label(v, accent, 11, FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF0A0D14)).border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(6.dp)).padding(12.dp)) {
            Column {
                label("استهلاك التطبيقات", dim, 11, FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                D.apps.forEach { (n, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        label(n, Color.White, 12); label(v, Color(0xFF9CA3AF), 12)
                    }
                }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}

// ───────────────────────── ٢) بريميوم هادي ─────────────────────────
@Composable
private fun DirectionPremium() {
    val bg = Color(0xFF0A0A0C)
    val gold = Color(0xFFD4A017)
    val soft = Color(0xFFE8D9A8)
    val dim = Color(0xFF8A8A93)
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            label("ENDURE FLOW", soft, 15, FontWeight.Bold)
            label("1/12 — 31/12", dim, 11)
        }
        Spacer(Modifier.height(26.dp))
        label("الاستهلاك الكلي", dim, 12)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(D.totalValue, color = soft, fontSize = 62.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.width(6.dp))
            Text(D.totalUnit, color = gold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 12.dp))
        }
        label("موبايل + واي فاي", dim, 12)
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            label("الباقة", dim, 12); label(D.cap, Color.White, 12)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            label("فاضل", dim, 12); label(D.left, gold, 12, FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.08f))) {
            Box(Modifier.fillMaxWidth(0.81f).height(2.dp).background(gold))
        }
        Spacer(Modifier.height(26.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            Column(Modifier.weight(1f)) {
                label("موبايل", dim, 11); Spacer(Modifier.height(3.dp)); label(D.mobile, Color.White, 17, FontWeight.Medium)
            }
            Column(Modifier.weight(1f)) {
                label("واي فاي", dim, 11); Spacer(Modifier.height(3.dp)); label(D.wifi, Color.White, 17, FontWeight.Medium)
            }
            Column(Modifier.weight(1f)) {
                label("النسبة", dim, 11); Spacer(Modifier.height(3.dp)); label("${D.pct}%", gold, 17, FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(22.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
        Spacer(Modifier.height(16.dp))
        label("مين بياكل أكتر", dim, 12)
        Spacer(Modifier.height(10.dp))
        D.top.forEach { (n, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                label(n, Color.White, 13); label(v, soft, 13)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
        Spacer(Modifier.height(16.dp))
        label("استهلاك التطبيقات", dim, 12)
        Spacer(Modifier.height(10.dp))
        D.apps.forEach { (n, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                label(n, Color(0xFFB9B9C2), 13); label(v, dim, 13)
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}

// ───────────────────────── ٣) زجاج وعمق ─────────────────────────
@Composable
private fun DirectionGlass() {
    val accent = Color(0xFFE9C46A)
    val dim = Color(0xFF9AA0AE)
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF141826), Color(0xFF08090F), Color(0xFF050508)))
        )
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                label("ENDURE FLOW", Color.White, 16, FontWeight.Bold)
                Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f)).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    label("مباشر", accent, 11, FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                    .padding(18.dp)
            ) {
                Column {
                    label("الاستهلاك الكلي · موبايل + واي فاي", dim, 11)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(D.totalValue, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text(D.totalUnit, color = accent, fontSize = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f)).border(3.dp, accent, CircleShape), contentAlignment = Alignment.Center) {
                            label("${D.pct}%", Color.White, 14, FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        label("الباقة ${D.cap}", dim, 11); label("فاضل ${D.left}", accent, 11, FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)).padding(14.dp)) {
                    Column {
                        label("توزيع النت", dim, 11)
                        Spacer(Modifier.height(8.dp))
                        label("موبايل", Color.White, 12); label(D.mobile, Color.White, 16, FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        label("واي فاي", Color.White, 12); label(D.wifi, dim, 16, FontWeight.Bold)
                    }
                }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)).padding(14.dp)) {
                    Column {
                        label("مين بياكل أكتر", dim, 11)
                        Spacer(Modifier.height(8.dp))
                        D.top.forEach { (n, v) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                label(n, Color.White, 10); label(v, accent, 10, FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)).padding(14.dp)) {
                Column {
                    label("استهلاك التطبيقات", dim, 11)
                    Spacer(Modifier.height(8.dp))
                    D.apps.forEach { (n, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            label(n, Color.White, 12); label(v, dim, 12)
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

// ───────────────────────── ٤) جريء بأرقام ضخمة ─────────────────────────
@Composable
private fun DirectionBold() {
    val bg = Color(0xFF000000)
    val accent = Color(0xFFF5B31B)
    val dim = Color(0xFF7A7A7A)
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                label("ENDURE FLOW", Color.White, 14, FontWeight.Black)
                label("مباشر", accent, 11, FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        // رقم ضخم لازق في الحرف
        Text(
            D.totalValue,
            color = accent,
            fontSize = 118.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(start = 12.dp)
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            label("جيجا · موبايل + واي فاي", dim, 12, FontWeight.Bold)
            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(accent).padding(horizontal = 10.dp, vertical = 4.dp)) {
                label("${D.pct}% من الباقة", Color.Black, 12, FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF161616))) {
            Box(Modifier.fillMaxWidth(0.81f).height(10.dp).background(accent))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            label("الباقة ${D.cap}", dim, 12); label("فاضل ${D.left}", accent, 12, FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f)) { label("موبايل", dim, 11); Text(D.mobile, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black) }
            Column(Modifier.weight(1f)) { label("واي فاي", dim, 11); Text(D.wifi, color = Color(0xFF9E9E9E), fontSize = 26.sp, fontWeight = FontWeight.Black) }
        }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E1E1E)))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            label("مين بياكل أكتر", dim, 12, FontWeight.Bold)
            label("آخر ٧ أيام", dim, 11)
        }
        Spacer(Modifier.height(8.dp))
        D.top.forEach { (n, v) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(n, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(v, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1E1E1E)))
        Spacer(Modifier.height(14.dp))
        label("استهلاك التطبيقات", dim, 12, FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        D.apps.forEach { (n, v) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(n, color = Color(0xFFCFCFCF), fontSize = 15.sp)
                Text(v, color = dim, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}

abstract class DesignShotBase {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    fun capture(name: String, content: @Composable () -> Unit) {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/workspace/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h1500dp-xxhdpi")
class DesignWideShotTest : DesignShotBase() {
    @Test fun d1() = capture("d1-wide") { DirectionNeon() }
    @Test fun d2() = capture("d2-wide") { DirectionPremium() }
    @Test fun d3() = capture("d3-wide") { DirectionGlass() }
    @Test fun d4() = capture("d4-wide") { DirectionBold() }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w320dp-h1500dp-xhdpi")
class DesignNarrowShotTest : DesignShotBase() {
    @Test fun d1() = capture("d1-narrow") { DirectionNeon() }
    @Test fun d2() = capture("d2-narrow") { DirectionPremium() }
    @Test fun d3() = capture("d3-narrow") { DirectionGlass() }
    @Test fun d4() = capture("d4-narrow") { DirectionBold() }
}
