package com.example.usageguard

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.utils.AppLocale
import com.example.usageguard.utils.NotificationHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** الإشعارات لازم تطلع بلغة التطبيق (عربي) حتى لو الموبايل إنجليزي */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class NotifLocaleTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun limitWarningIsArabic() {
        AppLocale.set(app, AppLocale.ARABIC)
        val helper = NotificationHelper(app)
        helper.showLimitWarningNotification(usedGB = 1.7, limitGB = 2.0, threshold = 85)

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).allNotifications
        assertTrue("مفيش إشعار اتبعت", posted.isNotEmpty())
        val n = posted.last()
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        java.io.File("/workspace/shots").mkdirs()
        java.io.File("/workspace/shots/notif-ar.txt").writeText("TITLE=$title\nTEXT=$text\n")
        println("TITLE=$title")
        println("TEXT=$text")
        assertTrue("العنوان مش عربي: $title", title.any { it.code in 0x0600..0x06FF })
        assertTrue("النص مش عربي: $text", text.any { it.code in 0x0600..0x06FF })
    }
}
