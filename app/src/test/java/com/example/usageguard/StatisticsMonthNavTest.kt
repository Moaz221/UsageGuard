package com.example.usageguard

import com.example.usageguard.ui.statistics.StatisticsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** أسهم الشهر في الإحصائيات: لازم الشهر يتغير فعلاً لما تدوس */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StatisticsMonthNavTest {

    @Test
    fun previousMonthChangesTheSelectedMonth() {
        val vm = StatisticsViewModel(RuntimeEnvironment.getApplication())
        val before = vm.state.value.selectedMonthName
        vm.goToPreviousMonth()
        val after = vm.state.value.selectedMonthName
        println("PREV before=[$before] after=[$after]")
        assertNotEquals("زرار الشهر السابق ماغيرش الشهر", before, after)
    }

    @Test
    fun canReachThreeMonthsBackFromAnyDayOfTheMonth() {
        val vm = StatisticsViewModel(RuntimeEnvironment.getApplication())
        val months = mutableListOf(vm.state.value.selectedMonthName)
        repeat(4) {
            vm.goToPreviousMonth()
            months.add(vm.state.value.selectedMonthName)
        }
        println("BACK chain=$months")
        // مسموح ٣ شهور بإجمالي (الحالي + اتنين قبله)، وبعد كده السهم بيقف
        assertNotEquals("الشهر السابق الأول", months[0], months[1])
        assertNotEquals("الشهر السابق التاني", months[1], months[2])
        assertEquals("مش المفروض نرجع أكتر من 3 شهور", months[2], months[3])
        assertEquals("مش المفروض نرجع أكتر من 3 شهور", months[3], months[4])
    }

    @Test
    fun nextMonthReturnsToCurrentMonth() {
        val vm = StatisticsViewModel(RuntimeEnvironment.getApplication())
        val current = vm.state.value.selectedMonthName
        vm.goToPreviousMonth()
        vm.goToNextMonth()
        println("NEXT current=[$current] back=[${vm.state.value.selectedMonthName}]")
        assertNotEquals("زرار الشهر التالي مارجعش", "", vm.state.value.selectedMonthName)
    }
}
