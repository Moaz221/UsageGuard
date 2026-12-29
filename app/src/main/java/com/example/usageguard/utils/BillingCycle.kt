package com.example.usageguard.utils

import java.util.Calendar

/**
 * حساب بداية دورة الفاتورة اللي المستخدم ظابطها في الإعدادات
 * (limitPeriod = DAILY / WEEKLY / MONTHLY و billingCycleStartDay = 1..31).
 *
 * الخدمات كانت بتقارن استهلاك "النهاردة" بحد شهري، فكانت الإنذارات بتطلع في وقت غلط.
 */
object BillingCycle {

    fun startMillis(period: String, startDay: Int): Long {
        val cal = Calendar.getInstance()
        return when (period.uppercase()) {
            "DAILY" -> {
                startOfDay(cal).timeInMillis
            }
            "WEEKLY" -> {
                // بداية الأسبوع = نفس يوم الأسبوع الحالي الساعة 12 بالليل
                startOfDay(cal).apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
            }
            else -> {
                // MONTHLY: من يوم billingCycleStartDay (مثلاً 25) للشهر اللي فات لو لسه مجاش
                val day = startDay.coerceIn(1, 28)
                val cycleStart = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (cycleStart.after(Calendar.getInstance())) {
                    cycleStart.add(Calendar.MONTH, -1)
                }
                cycleStart.timeInMillis
            }
        }
    }

    private fun startOfDay(cal: Calendar): Calendar = (cal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
