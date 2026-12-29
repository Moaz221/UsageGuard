package com.example.usageguard

import com.example.usageguard.ui.apps.AppItem
import com.example.usageguard.utils.LimitEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات منطق الحد: النسبة، التوقع، واختيار التطبيقات اللي تتحجب حسب blockMode.
 */
class LimitEvaluatorTest {

    private fun app(
        pkg: String,
        gb: Double,
        video: Boolean = false
    ): AppItem = AppItem(
        name = pkg,
        packageName = pkg,
        usageBytes = (gb * 1024 * 1024 * 1024).toLong(),
        lastUsed = "",
        isVideoApp = video,
        isBlocked = false
    )

    // ── النسبة ──
    @Test
    fun percent_isUsageOverLimit() {
        assertEquals(0.5, LimitEvaluator.percent(5.0, 10.0), 0.0001)
    }

    @Test
    fun percent_withZeroLimit_isZero() {
        assertEquals(0.0, LimitEvaluator.percent(5.0, 0.0), 0.0001)
    }

    @Test
    fun threshold_and_limit_flags() {
        assertTrue(LimitEvaluator.isOverThreshold(0.85, 0.8))
        assertFalse(LimitEvaluator.isOverThreshold(0.79, 0.8))
        assertTrue(LimitEvaluator.isOverLimit(1.0))
        assertFalse(LimitEvaluator.isOverLimit(0.99))
    }

    // ── توقع الباقة ──
    @Test
    fun daysUntilLimit_usesDailyAverage() {
        // 2 جيجا في 4 أيام = 0.5 جيجا/يوم، فاضل 8 جيجا → 16 يوم
        assertEquals(16, LimitEvaluator.daysUntilLimit(2.0, 10.0, 4))
    }

    @Test
    fun daysUntilLimit_returnsZeroWhenAlreadyOver() {
        assertEquals(0, LimitEvaluator.daysUntilLimit(11.0, 10.0, 5))
    }

    @Test
    fun daysUntilLimit_nullWhenNoUsageYet() {
        assertNull(LimitEvaluator.daysUntilLimit(0.0, 10.0, 3))
    }

    @Test
    fun daysUntilLimit_nullWhenLimitIsZero() {
        assertNull(LimitEvaluator.daysUntilLimit(1.0, 0.0, 3))
    }

    // ── اختيار التطبيقات للحجب ──
    @Test
    fun top3_picksBiggestAndSkipsProtectedBlockedAndSelf() {
        val apps = listOf(
            app("big", 5.0),
            app("protected", 4.5),
            app("blockedAlready", 4.0),
            app("self", 3.5),
            app("second", 2.0),
            app("third", 1.0),
            app("small", 0.1)
        )

        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "TOP_3",
            protectedPackages = setOf("protected"),
            alreadyBlocked = setOf("blockedAlready"),
            selfPackage = "self"
        )

        assertEquals(listOf("big", "second", "third"), selected.map { it.packageName })
    }

    @Test
    fun videoOnly_selectsVideoAppsOnly() {
        val apps = listOf(
            app("youtube", 5.0, video = true),
            app("browser", 4.0),
            app("netflix", 1.0, video = true)
        )

        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "VIDEO_ONLY",
            protectedPackages = emptySet(),
            alreadyBlocked = emptySet(),
            selfPackage = null
        )

        assertEquals(listOf("youtube", "netflix"), selected.map { it.packageName })
    }

    @Test
    fun allLimited_canTakeUpToTen() {
        val apps = (1..12).map { app("app$it", it.toDouble()) }

        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "ALL_LIMITED",
            protectedPackages = emptySet(),
            alreadyBlocked = emptySet(),
            selfPackage = null
        )

        assertEquals(10, selected.size)
        assertEquals("app12", selected.first().packageName)
    }

    @Test
    fun unknownMode_fallsBackToTop3() {
        val apps = (1..5).map { app("app$it", it.toDouble()) }

        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "SOMETHING_ELSE",
            protectedPackages = emptySet(),
            alreadyBlocked = emptySet(),
            selfPackage = null
        )

        assertEquals(3, selected.size)
    }

    @Test
    fun appsWithNoUsage_areIgnored() {
        val apps = listOf(app("zero", 0.0), app("real", 1.0))

        val selected = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "TOP_3",
            protectedPackages = emptySet(),
            alreadyBlocked = emptySet(),
            selfPackage = null
        )

        assertEquals(listOf("real"), selected.map { it.packageName })
    }
}
