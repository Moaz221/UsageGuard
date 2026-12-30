package com.example.usageguard

import com.example.usageguard.ui.apps.AppItem
import com.example.usageguard.utils.LimitEvaluator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** الحجب التلقائي ممنوع يلمس النظام أو اللانشر أو خدمات جوجل، مهما كان استهلاكها */
class AutoBlockSafetyTest {

    private fun app(pkg: String, mb: Long) = AppItem(
        name = pkg,
        packageName = pkg,
        usageBytes = mb * 1024 * 1024,
        lastUsed = "",
        isVideoApp = false,
        isBlocked = false
    )

    @Test
    fun criticalPackagesAreNeverSelected() {
        val apps = listOf(
            app("com.android.systemui", 9_000),
            app("com.google.android.gms", 8_000),
            app("com.miui.home", 7_000),
            app("com.instagram.android", 6_000),
            app("com.whatsapp", 5_000)
        )
        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps, mode = "TOP_3", protectedPackages = emptySet(),
            alreadyBlocked = emptySet(), selfPackage = "com.moaz.usageguard",
            launcherPackages = setOf("com.miui.home")
        ).map { it.packageName }

        println("SELECTED=$selected")
        assertFalse("حجب النظام", selected.contains("com.android.systemui"))
        assertFalse("حجب خدمات جوجل", selected.contains("com.google.android.gms"))
        assertFalse("حجب اللانشر", selected.contains("com.miui.home"))
        assertTrue("التطبيقات العادية لازم تتحدد", selected.contains("com.instagram.android"))
    }

    @Test
    fun isCriticalCoversSystemPrefixes() {
        assertTrue(LimitEvaluator.isCritical("android"))
        assertTrue(LimitEvaluator.isCritical("com.android.phone"))
        assertTrue(LimitEvaluator.isCritical("com.google.android.gsf"))
        assertFalse(LimitEvaluator.isCritical("com.instagram.android"))
        // تطبيقات النظام اللي ليها واجهة ينفع تتحجب (زي Chrome) — البنية التحتية لأ
        assertFalse(LimitEvaluator.isCritical("com.android.chrome"))
        assertTrue(LimitEvaluator.isCritical("com.android.systemui"))
        assertTrue(LimitEvaluator.isCritical("com.android.bluetooth"))
        assertTrue(LimitEvaluator.isCritical("com.android.networkstack"))
    }
}
