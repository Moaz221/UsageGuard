package com.example.usageguard

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.ui.statistics.StatisticsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * أسماء الشهور لازم تكون ١٢ بالظبط وديسمبر (index 11) يشتغل — ده اللي كان بيرمي
 * ArrayIndexOutOfBoundsException على الجهاز لما مصفوفة الشهور تيجي ١٢ عنصر بدون
 * العنصر الفاضي في الأول.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rSA-w411dp-h914dp-xxhdpi")
class StatisticsMonthNamesTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun twelveMonthsAndDecemberWorks() {
        val vm = StatisticsViewModel(app)

        val names = (0..11).map { vm.getMonthShortName(it) }
        println("MONTHS=$names")
        assertEquals("عدد الشهور مش ١٢", 12, names.size)
        assertTrue("فيه شهر فاضي", names.none { it.isBlank() })

        // ديسمبر = 11 — الحالة اللي كانت بتكسر
        val december = vm.getMonthShortName(11)
        assertTrue("ديسمبر فاضي", december.isNotBlank())

        // والعرض الافتراضي للشاشة لازم يكون فيه اسم شهر + سنة
        val label = vm.state.value.selectedMonthName
        println("SELECTED=$label")
        assertTrue("اسم الشهر المعروض فاضي", label.isNotBlank())
        assertTrue("السنة مش في العنوان", label.any { it.isDigit() })
    }
}
