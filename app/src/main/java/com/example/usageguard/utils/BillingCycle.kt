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

            // WEEKLY: من بداية الأسبوع (الاثنين) — زي ما مكتوب في الإعدادات
            "WEEKLY" -> startOfDay(now).apply {
                val dayOfWeek = get(Calendar.DAY_OF_WEEK)
                val back = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
                add(Calendar.DAY_OF_YEAR, -back)
            }.timeInMillis

            else -> {
                // MONTHLY: من يوم billingCycleStartDay، ولو اليوم ده لسه مجاش نرجع للشهر اللي فات
                val cycleStart = (now.clone() as Calendar).apply {
                    setDayClamped(startDay)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cycleStart.after(now)) {
                    cycleStart.addMonthClamped(-1, startDay)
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

    /** نهاية الدورة الحالية (أول لحظة في الدورة اللي بعدها) */
    fun endMillis(
        period: String,
        startDay: Int,
        now: Calendar = Calendar.getInstance()
    ): Long {
        val start = startMillis(period, startDay, now)
        return when (period.uppercase()) {
            "DAILY" -> (now.clone() as Calendar).apply {
                timeInMillis = start
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            "WEEKLY" -> (now.clone() as Calendar).apply {
                timeInMillis = start
                add(Calendar.DAY_OF_YEAR, 7)
            }.timeInMillis
            else -> {
                (now.clone() as Calendar).apply {
                    timeInMillis = start
                    addMonthClamped(1, startDay)
                }.timeInMillis
            }
        }
    }

    /** كام يوم فاضل على آخر الدورة (١ على الأقل، و٠ لو خلصت) */
    fun daysRemaining(
        period: String,
        startDay: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val end = endMillis(period, startDay, now)
        val diff = end - nowMillis
        if (diff <= 0L) return 0
        return TimeUnit.MILLISECONDS.toDays(diff).toInt().coerceAtLeast(1)
    }

    /** يوم البداية مع مراعاة الشهور القصيرة (31 → آخر يوم في الشهر) */
    private fun Calendar.setDayClamped(day: Int) {
        set(Calendar.DAY_OF_MONTH, 1)
        val max = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, max))
    }

    private fun Calendar.addMonthClamped(months: Int, day: Int) {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, months)
        val max = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, max))
    }

    private fun startOfDay(cal: Calendar): Calendar = (cal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
