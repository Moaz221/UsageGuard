package com.example.usageguard

import com.example.usageguard.utils.SmartModeWhitelist
import com.example.usageguard.utils.SmartModeWhitelist.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** الوضع الذكي مايحجبش أبدًا حاجة الموبايل محتاجها */
class SmartModeWhitelistTest {

    private val apps = listOf(
        InstalledApp("com.example.usageguard", isSystem = false, hasLauncherActivity = true),
        InstalledApp("com.whatsapp", isSystem = false, hasLauncherActivity = true),
        InstalledApp("com.android.chrome", isSystem = true, hasLauncherActivity = true),
        InstalledApp("com.android.systemui", isSystem = true, hasLauncherActivity = false),
        InstalledApp("com.google.android.gms", isSystem = true, hasLauncherActivity = false),
        InstalledApp("com.google.android.inputmethod.latin", isSystem = true, hasLauncherActivity = false),
        InstalledApp("com.android.bluetooth", isSystem = true, hasLauncherActivity = false),
        InstalledApp("com.miui.home", isSystem = true, hasLauncherActivity = true),
        InstalledApp("com.moaz.protected", isSystem = false, hasLauncherActivity = true)
    )

    @Test
    fun systemServicesAndKeyboardAndLauncherAreNeverBlocked() {
        val wl = SmartModeWhitelist.compute(
            apps = apps,
            imePackages = setOf("com.google.android.inputmethod.latin"),
            launcherPackages = setOf("com.miui.home"),
            protectedPackages = setOf("com.moaz.protected"),
            selfPackage = "com.example.usageguard"
        )

        // خدمات النظام والكيبورد واللانشر وتطبيقنا والمحمي: مسموح
        listOf(
            "com.android.systemui",
            "com.google.android.gms",
            "com.google.android.inputmethod.latin",
            "com.android.bluetooth",
            "com.miui.home",
            "com.example.usageguard",
            "com.moaz.protected"
        ).forEach { assertTrue("$it لازم يكون مسموح", wl.contains(it)) }

        // التطبيقات اللي ليها واجهة (حتى لو نظام) بتتحجب لو مش هي النشطة
        assertFalse("whatsapp المفروض يتحجب", wl.contains("com.whatsapp"))
        assertFalse("chrome المفروض يتحجب", wl.contains("com.android.chrome"))
    }

    @Test
    fun onlyInstalledPackagesEndUpInWhitelist() {
        val wl = SmartModeWhitelist.compute(
            apps = apps,
            imePackages = setOf("com.not.installed"),
            launcherPackages = setOf("com.also.not.installed"),
            protectedPackages = emptySet(),
            selfPackage = "com.example.usageguard"
        )
        assertFalse(wl.contains("com.not.installed"))
        assertFalse(wl.contains("com.also.not.installed"))
    }

    @Test
    fun unknownForegroundMeansNoBlocking() {
        assertFalse(SmartModeWhitelist.canBlockEverythingExcept(null))
        assertFalse(SmartModeWhitelist.canBlockEverythingExcept(""))
        assertFalse(SmartModeWhitelist.canBlockEverythingExcept("   "))
        assertTrue(SmartModeWhitelist.canBlockEverythingExcept("com.whatsapp"))
    }

    @Test
    fun whitelistHasNoDuplicates() {
        val wl = SmartModeWhitelist.compute(
            apps = apps,
            imePackages = setOf("com.google.android.inputmethod.latin"),
            launcherPackages = setOf("com.google.android.inputmethod.latin"),
            protectedPackages = setOf("com.google.android.inputmethod.latin"),
            selfPackage = "com.example.usageguard"
        )
        assertEquals(wl.size, wl.toSet().size)
    }
}
