package com.example.usageguard.utils

import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * حساب بداية دورة الفاتورة اللي المستخدم ظابطها في الإعدادات
 * (limitPeriod = DAILY / WEEKLY / MONTHLY و billingCycleStartDay = 1..31).
 *
 * كل الدوال بتاخد `now` عشان تتختبر من غير ما نعتمد على ساعة الجهاز.
 */
object BillingCycle {

    fun startMillis(
        period: String,
        startDay: Int,
        now: Calendar = Calendar.getInstance()
    ): Long {
        return when (period.uppercase()) {
            "DAILY" -> startOfDay(now).timeInMillis

            "WEEKLY" -> startOfDay(now).apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis

            else -> {
                // MONTHLY: من يوم billingCycleStartDay، ولو اليوم ده لسه مجاش نرجع للشهر اللي فات
                val day = startDay.coerceIn(1, 28)
                val cycleStart = (now.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cycleStart.after(now)) {
                    cycleStart.add(Calendar.MONTH, -1)
                }
                cycleStart.timeInMillis
            }
        }
    }

    /** عدد الأيام اللي عدّت من بداية الدورة (بحد أدنى 1 عشان القسمة) */
    fun elapsedDays(
        cycleStartMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val diff = nowMillis - cycleStartMillis
        if (diff <= 0L) return 1
        return TimeUnit.MILLISECONDS.toDays(diff).toInt().coerceAtLeast(1)
    }

    private fun startOfDay(cal: Calendar): Calendar = (cal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
