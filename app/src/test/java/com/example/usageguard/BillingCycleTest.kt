package com.example.usageguard

import com.example.usageguard.utils.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/**
 * اختبارات حساب دورة الفاتورة: اليوم اللي الباقة بتبدأ فيه، الشهر القصير، وتغيير السنة.
 */
class BillingCycleTest {

    /** helper: الشهور هنا 0-based زي Calendar (11 = ديسمبر) */
    private fun cal(year: Int, month: Int, day: Int, hour: Int = 12): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0, 0)
        }

    @Test
    fun monthly_cycleStartBeforeStartDay_goesToPreviousMonth() {
        // النهاردة 10 ديسمبر والفاتورة بتبدأ يوم 25 → الدورة بدأت 25 نوفمبر
        val now = cal(2026, Calendar.DECEMBER, 10)
        val result = BillingCycle.startMillis("MONTHLY", 25, now)

        assertEquals(cal(2026, Calendar.NOVEMBER, 25, 0).timeInMillis, result)
    }

    @Test
    fun monthly_cycleStartOnStartDay_usesToday() {
        val now = cal(2026, Calendar.DECEMBER, 25)
        val result = BillingCycle.startMillis("MONTHLY", 25, now)

        assertEquals(cal(2026, Calendar.DECEMBER, 25, 0).timeInMillis, result)
    }

    @Test
    fun monthly_cycleStartAfterStartDay_usesSameMonth() {
        val now = cal(2026, Calendar.DECEMBER, 29)
        val result = BillingCycle.startMillis("MONTHLY", 25, now)

        assertEquals(cal(2026, Calendar.DECEMBER, 25, 0).timeInMillis, result)
    }

    @Test
    fun monthly_shortMonth_handlesFebruary() {
        // 5 مارس والفاتورة بتبدأ 25 → 25 فبراير (شهر 28 يوم)
        val now = cal(2026, Calendar.MARCH, 5)
        val result = BillingCycle.startMillis("MONTHLY", 25, now)

        assertEquals(cal(2026, Calendar.FEBRUARY, 25, 0).timeInMillis, result)
    }

    @Test
    fun monthly_acrossYearBoundary_goesToPreviousYear() {
        // 5 يناير 2026 والفاتورة بتبدأ 25 → 25 ديسمبر 2025
        val now = cal(2026, Calendar.JANUARY, 5)
        val result = BillingCycle.startMillis("MONTHLY", 25, now)

        assertEquals(cal(2025, Calendar.DECEMBER, 25, 0).timeInMillis, result)
    }

    @Test
    fun monthly_startDayOutOfRange_isClamped() {
        val now = cal(2026, Calendar.DECEMBER, 29)
        val result = BillingCycle.startMillis("MONTHLY", 31, now)

        // 29 ديسمبر والدورة بتبدأ يوم 31 → الدورة الحالية بدأت 30 نوفمبر (آخر يوم في نوفمبر)
        assertEquals(cal(2026, Calendar.NOVEMBER, 30, 0).timeInMillis, result)
    }

    @Test
    fun daily_startsAtMidnight() {
        val now = cal(2026, Calendar.DECEMBER, 29, hour = 18)
        val result = BillingCycle.startMillis("DAILY", 1, now)

        assertEquals(cal(2026, Calendar.DECEMBER, 29, 0).timeInMillis, result)
    }

    @Test
    fun weekly_startsOnMonday() {
        // 29 ديسمبر 2026 = ثلاثاء → الأسبوع بدأ الاثنين 28
        val now = cal(2026, Calendar.DECEMBER, 29, hour = 18)
        val result = BillingCycle.startMillis("WEEKLY", 1, now)

        assertEquals(cal(2026, Calendar.DECEMBER, 28, 0).timeInMillis, result)
    }

    @Test
    fun elapsedDays_countsFullDays() {
        val start = cal(2026, Calendar.DECEMBER, 20, 0).timeInMillis
        val now = cal(2026, Calendar.DECEMBER, 25, 0).timeInMillis

        assertEquals(5, BillingCycle.elapsedDays(start, now))
    }

    @Test
    fun elapsedDays_sameDay_isAtLeastOne() {
        val start = cal(2026, Calendar.DECEMBER, 25, 0).timeInMillis
        val now = cal(2026, Calendar.DECEMBER, 25, 18).timeInMillis

        assertEquals(1, BillingCycle.elapsedDays(start, now))
    }
}
