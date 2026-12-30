package com.example.usageguard

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usageguard.data.model.AppCategory
import com.example.usageguard.ui.categories.CategoriesViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * التصنيف مابقاش يعتمد على مطابقة الاسم بس: تصنيف أندرويد الرسمي الأول،
 * وبعده مطابقة الباكدج، وبعده Others — واختيار المستخدم فوق كل حاجة.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CategoryMappingTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    private fun info(pkg: String, category: Int = ApplicationInfo.CATEGORY_UNDEFINED) =
        ApplicationInfo().apply {
            packageName = pkg
            this.category = category
        }

    @Test
    fun androidCategoryWinsThenPackageThenOther() {
        val vm = CategoriesViewModel(app)

        // تصنيف أندرويد الرسمي
        assertEquals(
            AppCategory.GAMES,
            vm.resolveCategory(info("com.unknown.game.zz", ApplicationInfo.CATEGORY_GAME), emptyMap())
        )
        assertEquals(
            AppCategory.SOCIAL_MEDIA,
            vm.resolveCategory(info("com.unknown.soc.zz", ApplicationInfo.CATEGORY_SOCIAL), emptyMap())
        )

        // مطابقة الباكدج لما أندرويد يقول UNDEFINED
        assertEquals(
            AppCategory.COMMUNICATION,
            vm.resolveCategory(info("com.whatsapp"), emptyMap())
        )

        // اختيار المستخدم فوق الكل
        assertEquals(
            AppCategory.WORK,
            vm.resolveCategory(info("com.whatsapp"), mapOf("com.whatsapp" to AppCategory.WORK))
        )

        // Others بس لو فعلاً مش معروف
        assertEquals(
            AppCategory.OTHER,
            vm.resolveCategory(info("com.zzqx.nothing.here"), emptyMap())
        )
    }
}
