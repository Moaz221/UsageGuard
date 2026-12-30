package com.example.usageguard.utils

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/**
 * لغة التطبيق: زي الموبايل (افتراضي) أو عربي أو إنجليزي، بغض النظر عن لغة النظام.
 */
object AppLocale {

    private const val PREFS = "app_locale"
    private const val KEY = "language"

    const val SYSTEM = "system"
    const val ARABIC = "ar"
    const val ENGLISH = "en"

    /** الافتراضي عربي: التطبيق عربي حتى لو لغة الموبايل إنجليزي (ميزو بيستخدمه عربي). */
    fun current(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, ARABIC) ?: ARABIC

    fun set(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language)
            .apply()
    }

    /** بيلف الـContext بلغة التطبيق المختارة */
    fun wrap(base: Context): Context {
        val language = current(base)
        if (language == SYSTEM) return base

        val locale = Locale(language)
        Locale.setDefault(locale)

        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)

        return base.createConfigurationContext(config)
    }
}
