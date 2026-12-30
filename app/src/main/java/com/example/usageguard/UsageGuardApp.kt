package com.example.usageguard

import android.app.Application
import android.content.Context
import com.example.usageguard.utils.AppLocale

class UsageGuardApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        // ⭐ أي كراش بيتسجل في ملف وبيتعرض في شاشة عربية بدل ما التطبيق يقفل
        CrashHandler.install(this)
    }
}
