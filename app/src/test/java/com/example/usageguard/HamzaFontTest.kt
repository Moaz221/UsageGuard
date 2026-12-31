package com.example.usageguard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.design.CairoFamily
import com.example.usageguard.ui.design.UgColors
import com.example.usageguard.ui.theme.UsageGuardTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** فحص خط Cairo: هل «آ» (ألف بالمدّة) بتترسم صح ولا بتطلع «أ» */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h891dp-xxhdpi")
class HamzaFontTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rendersAlefMadda() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                UsageGuardTheme {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(UgColors.Bg)
                            .padding(16.dp)
                    ) {
                        Text("آخر 7 أيام", color = UgColors.Text, fontFamily = CairoFamily, fontSize = 28.sp)
                        Text("أخر 7 أيام", color = UgColors.Text, fontFamily = CairoFamily, fontSize = 28.sp)
                        Text("آخر تحديث · آخر الدورة", color = UgColors.Text, fontFamily = CairoFamily, fontSize = 22.sp)
                        Text("آ إ آ إ آ", color = UgColors.Gold, fontFamily = CairoFamily, fontSize = 34.sp)
                    }
                }
            }
        }
        rule.waitForIdle()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("/workspace/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "53-font-hamza.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
