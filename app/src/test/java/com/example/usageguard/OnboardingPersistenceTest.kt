package com.example.usageguard

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.PreferenceManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** الفلاج لازم يفضل محفوظ بعد الكتابة، ومقروء من instance جديد (زي process جديد) */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h914dp-xxhdpi")
class OnboardingPersistenceTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun flagSurvivesNewReader() {
        runBlocking { PreferenceManager(app).resetIntro() }

        // ١) القراءة الأولى قبل أي كتابة
        val before = runBlocking { PreferenceManager(app).isOnboardingCompleted.first() }
        println("BEFORE=$before")

        // ٢) الكتابة زي ما بيحصل عند «ابدأ الآن»
        runBlocking { PreferenceManager(app).saveOnboardingCompleted() }

        // ٣) قارئ جديد تمامًا
        val after = runBlocking { PreferenceManager(app).isOnboardingCompleted.first() }
        println("AFTER=$after")

        // ٤) والملف نفسه على الديسك
        val files = File(app.filesDir, "datastore").listFiles()?.joinToString { it.name + ":" + it.length() }
        println("DATASTORE_FILES=$files")

        assertTrue("الفلاج ماتحفظش", after)
        assertTrue("ملف الداتا ستور مش موجود", files?.contains("settings") == true)
    }
}
