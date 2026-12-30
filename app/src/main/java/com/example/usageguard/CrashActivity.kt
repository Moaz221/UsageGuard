package com.example.usageguard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** شاشة عربية مفهومة بدل ما التطبيق يقفل فجأة — وفيها نسخ تفاصيل الخطأ */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent.getStringExtra(EXTRA_TRACE).orEmpty()
        setContent { CrashScreen(trace) { copyTrace(trace) } }
    }

    private fun copyTrace(trace: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("crash", trace))
        Toast.makeText(this, "اتنسخ — ابعته لميزو", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_TRACE = "extra_trace"
    }
}

@Composable
private fun CrashScreen(trace: String, onCopy: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B10))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "التطبيق وقف بسبب خطأ",
            color = Color(0xFFF5F5F5),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "التفاصيل اتسجلت في التطبيق. دوس «انسخ التفاصيل» وابعت النص لميزو عشان يتصلح بسرعة.",
            color = Color(0xFF9A9AA5),
            fontSize = 14.sp
        )
        Button(
            onClick = onCopy,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4A017))
        ) {
            Text(text = "انسخ التفاصيل", color = Color(0xFF12121A), fontWeight = FontWeight.Bold)
        }
        Text(
            text = trace.takeLast(4000),
            color = Color(0xFF7A7A85),
            fontSize = 11.sp
        )
    }
}
