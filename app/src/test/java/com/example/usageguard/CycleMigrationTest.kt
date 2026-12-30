package com.example.usageguard

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.data.settings.settingsDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** الترحيل: DAILY القديمة (من غير ما المستخدم يختار) بتبقى MONTHLY/1، واختيار المستخدم مايتلمسش */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CycleMigrationTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun legacyDailyBecomesMonthly() = runBlocking {
        val store = SettingsDataStore(app)
        // نسخة قديمة: DAILY مكتوبة من غير flag اختيار
        app.settingsDataStore.edit { prefs ->
            prefs[SettingsDataStore.LIMIT_PERIOD_KEY] = "DAILY"
            prefs[SettingsDataStore.BILLING_CYCLE_START_DAY_KEY] = 1
            prefs.remove(SettingsDataStore.CYCLE_CHOSEN_KEY)
        }

        val migrated = store.migrateLegacyCycleIfNeeded()
        val period = store.limitPeriod.first()
        val day = store.billingCycleStartDay.first()

        println("MIGRATED=$migrated PERIOD=$period DAY=$day")
        assertEquals(true, migrated)
        assertEquals("MONTHLY", period)
        assertEquals(1, day)

        // الترحيل مابيتكررش
        assertEquals(false, store.migrateLegacyCycleIfNeeded())
    }

    @Test
    fun userChoiceIsKept() = runBlocking {
        val store = SettingsDataStore(app)
        app.settingsDataStore.edit { prefs ->
            prefs[SettingsDataStore.LIMIT_PERIOD_KEY] = "DAILY"
            prefs[SettingsDataStore.BILLING_CYCLE_START_DAY_KEY] = 5
            prefs[SettingsDataStore.CYCLE_CHOSEN_KEY] = true
        }

        store.migrateLegacyCycleIfNeeded()
        assertEquals("DAILY", store.limitPeriod.first())
        assertEquals(5, store.billingCycleStartDay.first())
    }
}
