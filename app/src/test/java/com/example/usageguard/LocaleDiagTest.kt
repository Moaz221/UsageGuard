package com.example.usageguard

import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.utils.AppLocale
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * تشخيص: نفس مفتاح النص بيتقرأ من ٤ مصادر مختلفة عشان نعرف مين بيلف العربية ومين لأ.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LocaleDiagTest {

    @Test
    fun whereDoesTheArabicGo() {
        val app: Application = RuntimeEnvironment.getApplication()
        AppLocale.set(app, AppLocale.ARABIC)

        val key = R.string.notif_limit_warning_title

        val fromWrapped = AppLocale.wrap(app).getString(key)
        val fromRaw = app.getString(key)

        val cfg = Configuration(app.resources.configuration).apply {
            setLocale(Locale("ar"))
            setLocales(LocaleList(Locale("ar")))
        }
        val fromCfgCtx = app.createConfigurationContext(cfg).getString(key)
        val fromAppCtxWrapped = AppLocale.wrap(app.applicationContext).getString(key)

        val report = buildString {
            appendLine("wrapped=${fromWrapped}")
            appendLine("raw=${fromRaw}")
            appendLine("cfgCtx=${fromCfgCtx}")
            appendLine("appCtxWrapped=${fromAppCtxWrapped}")
            appendLine("localeDefault=${Locale.getDefault()}")
            appendLine("configLocales=${app.resources.configuration.locales}")
        }
        java.io.File("/tmp/locale-diag.txt").writeText(report)
        println("DIAG-BEGIN")
        println(report)
        println("DIAG-END")
    }
}
