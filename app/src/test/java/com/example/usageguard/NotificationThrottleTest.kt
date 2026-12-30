package com.example.usageguard

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.utils.AppLocale
import com.example.usageguard.utils.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** الإشعارات ما تتكررش ورا بعضها: واحد لكل نوع، وبعدها لازم cooldown أو زيادة واضحة */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class NotificationThrottleTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun limitWarningIsSentOnceThenThrottled() {
        RuntimeEnvironment.setQualifiers("ar")
        AppLocale.set(app, AppLocale.ARABIC)
        app.getSharedPreferences("notif_gate", Context.MODE_PRIVATE).edit().clear().commit()

        val helper = NotificationHelper(app)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // أول مرة: الإشعار بيتسجل فعلاً
        helper.showLimitWarningNotification(usedGB = 1.7, limitGB = 2.0, threshold = 85)
        assertEquals("أول إشعار ما اتبعتش", 1, Shadows.shadowOf(nm).allNotifications.size)

        // نفس النسبة تقريبًا → البوابة بترفض (مافيش تكرار)
        assertFalse("الإشعار اتكرر من غير داعي", helper.shouldPost("limit_warning", 86))

        // زيادة ١٠ نقاط مئوية أو أكتر → البوابة بتسمح
        assertTrue("البوابة ما سمحتش بعد زيادة واضحة", helper.shouldPost("limit_warning", 97))
    }

    @Test
    fun gateIsPerKind() {
        app.getSharedPreferences("notif_gate", Context.MODE_PRIVATE).edit().clear().commit()
        val helper = NotificationHelper(app)

        assertTrue(helper.shouldPost("limit_warning", 85))
        assertFalse("نفس النوع اتكرر", helper.shouldPost("limit_warning", 86))
        assertTrue("نوع تاني اتخنق غلط", helper.shouldPost("limit_reached", 100))
    }
}
