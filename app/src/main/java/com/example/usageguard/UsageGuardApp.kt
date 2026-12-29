package com.example.usageguard

import android.app.Application
import android.content.Context
import com.example.usageguard.utils.AppLocale

class UsageGuardApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }
}
