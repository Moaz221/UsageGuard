package com.example.usageguard

import com.example.usageguard.utils.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** الدورة: نفس الحساب في كل مكان (شاشة/خدمة/ويدجت/إشعارات) */
class BillingCycleFlowTest {

    private fun cal(y: Int, m: Int, d: Int, h: Int = 12): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun monthlyCycleWrapsAroundStartDay() {
        // النهاردة 5 يناير، الدورة بتبدأ يوم 30 → بدأت 30 ديسمبر
        val now = cal(2026, Calendar.JANUARY, 5)
        val start = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.startMillis("MONTHLY", 30, now)
        }
        assertEquals(Calendar.DECEMBER, start.get(Calendar.MONTH))
        assertEquals(30, start.get(Calendar.DAY_OF_MONTH))

        val end = BillingCycle.endMillis("MONTHLY", 30, now)
        assertTrue("نهاية الدورة لازم تكون بعد النهاردة", end > now.timeInMillis)
        val days = BillingCycle.daysRemaining("MONTHLY", 30, now.timeInMillis)
        assertTrue("أيام متبقية غلط: $days", days in 1..31)
    }

    @Test
    fun monthlyCycleSameMonthWhenStartDayPassed() {
        val now = cal(2026, Calendar.JANUARY, 30)
        val start = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.startMillis("MONTHLY", 30, now)
        }
        assertEquals(Calendar.JANUARY, start.get(Calendar.MONTH))
        assertEquals(30, start.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun dailyCycleIsToday() {
        val now = cal(2026, Calendar.MARCH, 3, 23)
        val start = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.startMillis("DAILY", 1, now)
        }
        assertEquals(3, start.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, start.get(Calendar.HOUR_OF_DAY))
        assertEquals(1, BillingCycle.daysRemaining("DAILY", 1, now.timeInMillis))
    }

    @Test
    fun weeklyCycleStartsMonday() {
        // 3 مارس 2026 = ثلاثاء
        val now = cal(2026, Calendar.MARCH, 3)
        val start = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.startMillis("WEEKLY", 1, now)
        }
        assertEquals(Calendar.MONDAY, start.get(Calendar.DAY_OF_WEEK))
        val days = BillingCycle.daysRemaining("WEEKLY", 1, now.timeInMillis)
        assertTrue("أيام الأسبوع غلط: $days", days in 1..7)
    }

    @Test
    fun startDayIsClampedForShortMonths() {
        val now = cal(2026, Calendar.FEBRUARY, 15)
        val start = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.startMillis("MONTHLY", 31, now)
        }
        // 15 فبراير والدورة بتبدأ يوم 31 → الدورة الحالية بدأت 31 يناير
        assertEquals(Calendar.JANUARY, start.get(Calendar.MONTH))
        assertEquals(31, start.get(Calendar.DAY_OF_MONTH))

        // وفي فبراير نفسه يوم البداية بيتقص لآخر يوم في الشهر
        val midMarch = cal(2026, Calendar.MARCH, 31)
        val febCycle = Calendar.getInstance().apply {
            timeInMillis = BillingCycle.endMillis("MONTHLY", 31, midMarch)
        }
        assertEquals(Calendar.APRIL, febCycle.get(Calendar.MONTH))
        assertEquals(30, febCycle.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun cycleAlwaysContainsNow() {
        val now = cal(2026, Calendar.JULY, 12, 9)
        listOf("DAILY", "WEEKLY", "MONTHLY").forEach { period ->
            val start = BillingCycle.startMillis(period, 30, now)
            val end = BillingCycle.endMillis(period, 30, now)
            assertTrue("$period: البداية بعد النهاردة", start <= now.timeInMillis)
            assertTrue("$period: النهاية قبل النهاردة", end > now.timeInMillis)
            assertTrue("$period: النهاية قبل البداية", end > start)
        }
    }
}
