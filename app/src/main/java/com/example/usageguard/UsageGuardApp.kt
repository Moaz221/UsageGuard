package com.example.usageguard

import android.app.Application
import android.content.Context
import kotlinx.coroutines.launch
import com.example.usageguard.utils.AppLocale

class UsageGuardApp : Application() {

    private val appScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        // ⭐ أي كراش بيتسجل في ملف وبيتعرض في شاشة عربية بدل ما التطبيق يقفل
        CrashHandler.install(this)

        // ترحيل الدورة القديمة (DAILY الافتراضية) قبل أي شاشة تقرا القيمة
        appScope.launch {
            runCatching { com.example.usageguard.data.settings.SettingsDataStore(this@UsageGuardApp).migrateLegacyCycleIfNeeded() }
        }

        // مزامنة الأجهزة كل ١٥ دقيقة لو فيه ربط محفوظ (من غير ربط مفيش أي شغل)
        appScope.launch {
            runCatching { com.example.usageguard.data.service.DeviceSyncWorker.ensureScheduled(this@UsageGuardApp) }
        }
    }
}
