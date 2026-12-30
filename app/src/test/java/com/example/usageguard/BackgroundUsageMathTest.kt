package com.example.usageguard

import com.example.usageguard.data.repository.BackgroundUsageItem
import com.example.usageguard.data.repository.BackgroundUsageMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** تجميع استهلاك الخلفية لكل UID */
class BackgroundUsageMathTest {

    private fun bucket(uid: Int, state: Int, bytes: Long) =
        BackgroundUsageMath.RawBucket(uid, state, bytes)

    @Test
    fun backgroundAndForegroundAreSplitPerUid() {
        val result = BackgroundUsageMath.aggregate(
            listOf(
                bucket(1001, BackgroundUsageMath.STATE_BACKGROUND, 300),
                bucket(1001, BackgroundUsageMath.STATE_FOREGROUND, 700),
                bucket(1002, BackgroundUsageMath.STATE_BACKGROUND, 50)
            )
        )
        assertEquals(700L, result[1001]!!.first)
        assertEquals(300L, result[1001]!!.second)
        assertEquals(0L, result[1002]!!.first)
        assertEquals(50L, result[1002]!!.second)
    }

    @Test
    fun repeatedBucketsAreSummed() {
        val result = BackgroundUsageMath.aggregate(
            listOf(
                bucket(5, BackgroundUsageMath.STATE_BACKGROUND, 10),
                bucket(5, BackgroundUsageMath.STATE_BACKGROUND, 15)
            )
        )
        assertEquals(25L, result[5]!!.second)
    }

    @Test
    fun invalidUidsAndEmptyBucketsAreIgnored() {
        val result = BackgroundUsageMath.aggregate(
            listOf(
                bucket(0, BackgroundUsageMath.STATE_BACKGROUND, 100),
                bucket(-1, BackgroundUsageMath.STATE_BACKGROUND, 100),
                bucket(7, BackgroundUsageMath.STATE_BACKGROUND, 0)
            )
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun rowsWithNoUsageAreDroppedAndBackgroundFirst() {
        val rows = listOf(
            BackgroundUsageItem(1, "a", "A", backgroundBytes = 100, foregroundBytes = 900),
            BackgroundUsageItem(2, "b", "B", backgroundBytes = 0, foregroundBytes = 500),
            BackgroundUsageItem(3, "c", "C", backgroundBytes = 800, foregroundBytes = 200),
            BackgroundUsageItem(4, "d", "D", backgroundBytes = 0, foregroundBytes = 0)
        )
        val sorted = BackgroundUsageMath.sortByBackground(rows)
        // اللي في الخلفية الأول، وبعده اللي في المقدمة بس، والصفوف الفاضية بتخرج
        assertEquals(listOf("c", "a", "b"), sorted.map { it.packageName })
    }

    @Test
    fun backgroundShareIsSafeWhenNothingUsed() {
        val empty = BackgroundUsageItem(1, "a", "A", 0, 0)
        assertEquals(0f, empty.backgroundShare, 0.0001f)
        val half = BackgroundUsageItem(1, "a", "A", 50, 50)
        assertEquals(0.5f, half.backgroundShare, 0.0001f)
    }
}
