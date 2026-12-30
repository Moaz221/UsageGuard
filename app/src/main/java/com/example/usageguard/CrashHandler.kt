package com.example.usageguard

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * بيمسك أي كراش غير متوقع: بيسجّل الـstack trace كامل في ملف جوه التطبيق
 * (filesDir/last_crash.txt) وبيشغّل شاشة عربية مفهومة بدل ما التطبيق يقفل فجأة.
 */
class CrashHandler(
    private val app: Application,
    private val defaultHandler: Thread.UncaughtExceptionHandler? =
        Thread.getDefaultUncaughtExceptionHandler()
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val trace = StringWriter().also { sw ->
                PrintWriter(sw).use { pw ->
                    pw.println("time=${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
                    pw.println("thread=${thread.name}")
                    pw.println("android=${Build.VERSION.SDK_INT} (${Build.MANUFACTURER} ${Build.MODEL})")
                    pw.println("app=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    pw.println("--- stack ---")
                    throwable.printStackTrace(pw)
                    var cause = throwable.cause
                    while (cause != null) {
                        pw.println("--- cause ---")
                        cause.printStackTrace(pw)
                        cause = cause.cause
                    }
                }
            }.toString()

            writeLog(trace)

            val intent = Intent(app, CrashActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(CrashActivity.EXTRA_TRACE, trace)
            }
            app.startActivity(intent)
        } catch (_: Throwable) {
            // لو حتى التسجيل وقع، رجّع السلوك الافتراضي
        } finally {
            try {
                Process.killProcess(Process.myPid())
            } catch (_: Throwable) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    /** بيكتب آخر ٥ كراشات (الأحدث فوق) — عشان نقدر نقراها من adb أو من الشاشة */
    private fun writeLog(trace: String) {
        val file = File(app.filesDir, LOG_NAME)
        val previous = if (file.exists()) file.readText() else ""
        file.writeText(trace + "\n\n" + previous.take(60_000))
        // نسخة على التخزين الخارجي لو متاح (سهلة السحب بالـadb)
        try {
            app.getExternalFilesDir(null)?.let { dir ->
                File(dir, LOG_NAME).writeText(file.readText())
            }
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val LOG_NAME = "last_crash.txt"

        fun install(app: Application) {
            Thread.setDefaultUncaughtExceptionHandler(CrashHandler(app))
        }

        fun readLog(context: Context): String {
            val f = File(context.filesDir, LOG_NAME)
            return if (f.exists()) f.readText() else ""
        }

        fun clearLog(context: Context) {
            runCatching { File(context.filesDir, LOG_NAME).delete() }
        }
    }
}
