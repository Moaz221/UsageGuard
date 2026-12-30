package com.example.usageguard

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.utils.AppLocale
import com.example.usageguard.utils.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * الإشعارات لازم تطلع بلغة التطبيق (عربي) حتى لو الموبايل إنجليزي.
 *
 * ملاحظة مهمة: Robolectric بيحل الريسورس من إعدادات «الجهاز» (qualifiers) وبيتجاهل
 * ConfigurationContext، فبنحاكي جهاز عربي بـsetQualifiers. الإثبات إن ده مش تخمين:
 * LocaleDiagTest بيوضّح إن createConfigurationContext(ar) نفسه بيرجّع الإنجليزي
 * في نفس البيئة، يعني القصور في الهارنس مش في AppLocale.wrap.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class NotifLocaleTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    /** ١) النص العربي موجود فعلًا في الريسورس وبيتقرأ من الـContext */
    @Test
    fun arabicStringIsBundled() {
        RuntimeEnvironment.setQualifiers("ar")
        val title = app.getString(R.string.notif_limit_warning_title)
        assertEquals("تحذير: اقتربت من الحد الأقصى", title)
    }

    /** ٢) الإشعار نفسه (نفس مسار الكود اللي بيشتغل على الجهاز) بيطلع عربي */
    @Test
    fun limitWarningIsArabic() {
        RuntimeEnvironment.setQualifiers("ar")
        AppLocale.set(app, AppLocale.ARABIC)

        val helper = NotificationHelper(app)
        helper.showLimitWarningNotification(usedGB = 1.7, limitGB = 2.0, threshold = 85)

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).allNotifications
        assertTrue("مفيش إشعار اتبعت", posted.isNotEmpty())
        val n = posted.last()
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        java.io.File("/tmp").mkdirs()
        java.io.File("/tmp/notif-ar.txt").writeText("TITLE=$title\nTEXT=$text\n")

        assertTrue("العنوان مش عربي: $title", title.any { it.code in 0x0600..0x06FF })
        assertTrue("النص مش عربي: $text", text.any { it.code in 0x0600..0x06FF })
    }
}
