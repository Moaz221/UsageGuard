package com.example.usageguard.ui.tour

import com.example.usageguard.R

/**
 * نصوص ومواضع التلميحات لكل شاشة.
 * الإحداثيات نِسَب من مقاس الشاشة (0 لـ1).
 */
object Tours {

    /** الداشبورد: الدايرة، استهلاك النهاردة، أعلى التطبيقات، زرار الحجب، التابات */
    val dashboard = listOf(
        TourStep(
            R.string.tour_dash_1_t, R.string.tour_dash_1_d,
            left = 0.03f, top = 0.125f, right = 0.42f, bottom = 0.245f
        ),
        TourStep(
            R.string.tour_dash_2_t, R.string.tour_dash_2_d,
            left = 0.03f, top = 0.125f, right = 0.97f, bottom = 0.345f
        ),
        TourStep(
            R.string.tour_dash_3_t, R.string.tour_dash_3_d,
            left = 0.03f, top = 0.555f, right = 0.97f, bottom = 0.78f
        ),
        TourStep(
            R.string.tour_dash_4_t, R.string.tour_dash_4_d,
            left = 0.03f, top = 0.845f, right = 0.97f, bottom = 0.925f
        ),
        TourStep(
            R.string.tour_dash_5_t, R.string.tour_dash_5_d,
            left = 0.02f, top = 0.935f, right = 0.98f, bottom = 0.995f
        )
    )

    /** الإحصائيات: اختيار الشهر، الرسم البياني، تفصيل الشبكة */
    val statistics = listOf(
        TourStep(
            R.string.tour_stats_1_t, R.string.tour_stats_1_d,
            left = 0.03f, top = 0.075f, right = 0.97f, bottom = 0.155f
        ),
        TourStep(
            R.string.tour_stats_2_t, R.string.tour_stats_2_d,
            left = 0.03f, top = 0.175f, right = 0.97f, bottom = 0.52f
        ),
        TourStep(
            R.string.tour_stats_3_t, R.string.tour_stats_3_d,
            left = 0.03f, top = 0.53f, right = 0.97f, bottom = 0.72f
        )
    )

    /** التطبيقات: البحث، استهلاك كل تطبيق، الحد */
    val apps = listOf(
        TourStep(
            R.string.tour_apps_1_t, R.string.tour_apps_1_d,
            left = 0.03f, top = 0.115f, right = 0.97f, bottom = 0.185f
        ),
        TourStep(
            R.string.tour_apps_2_t, R.string.tour_apps_2_d,
            left = 0.03f, top = 0.195f, right = 0.97f, bottom = 0.47f
        ),
        TourStep(
            R.string.tour_apps_3_t, R.string.tour_apps_3_d,
            left = 0.03f, top = 0.48f, right = 0.97f, bottom = 0.66f
        )
    )

    /** الإعدادات: الأقسام، بند التلميحات */
    val settings = listOf(
        TourStep(
            R.string.tour_settings_1_t, R.string.tour_settings_1_d,
            left = 0.03f, top = 0.08f, right = 0.97f, bottom = 0.40f
        ),
        TourStep(
            R.string.tour_settings_2_t, R.string.tour_settings_2_d,
            left = 0.03f, top = 0.41f, right = 0.97f, bottom = 0.60f
        )
    )

    /** سجل الحجب */
    val history = listOf(
        TourStep(
            R.string.tour_hist_1_t, R.string.tour_hist_1_d,
            left = 0.03f, top = 0.10f, right = 0.97f, bottom = 0.45f
        ),
        TourStep(
            R.string.tour_hist_2_t, R.string.tour_hist_2_d,
            left = 0.03f, top = 0.46f, right = 0.97f, bottom = 0.72f
        )
    )
}
