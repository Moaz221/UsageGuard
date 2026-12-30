package com.example.usageguard

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** يتأكد إن أي كراش بيتسجل في ملف بالـstack trace الكامل */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CrashHandlerTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun crashIsWrittenToFile() {
        File(app.filesDir, CrashHandler.LOG_NAME).delete()

        val boom = IllegalStateException("قسمة على صفر في شارت الإحصائيات")
        val handler = CrashHandler(app, defaultHandler = { _, _ -> })

        // بننادي المسجّل من غير ما نقتل العملية (ده اللي بيحصل على الجهاز)
        runCatching { handler.uncaughtException(Thread.currentThread(), boom) }

        val log = CrashHandler.readLog(app)
        println("CRASHLOG=$log")
        assertTrue("الملف مش اتكتب", log.isNotBlank())
        assertTrue("الـstack trace مش كامل", log.contains("IllegalStateException"))
        assertTrue("سبب الاستثناء مش مسجل", log.contains("قسمة على صفر"))
        assertTrue("مسار الاستدعاء مش مسجل", log.contains("CrashHandlerTest"))
    }
}
