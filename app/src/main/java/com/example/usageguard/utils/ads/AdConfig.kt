package com.example.usageguard.utils.ads

import android.content.Context
import com.example.usageguard.BuildConfig
import com.example.usageguard.R

/**
 * 🎯 AdConfig - مركز التحكم في الإعلانات
 * 
 * - في Debug mode: يستخدم Test IDs (آمن)
 * - في Release mode: يستخدم Production IDs (الحقيقية)
 */
object AdConfig {

    /**
     * هل نستخدم Test Ads؟
     * - true في Debug
     * - false في Release
     */
    private val USE_TEST_ADS = BuildConfig.DEBUG

    /**
     * Banner Ad Unit ID
     */
    fun getBannerUnitId(context: Context): String {
        return if (USE_TEST_ADS) {
            context.getString(R.string.admob_test_banner_unit_id)
        } else {
            context.getString(R.string.admob_banner_unit_id)
        }
    }

    /**
     * App ID (للـ logging أو الـ debugging)
     */
    fun getAppId(context: Context): String {
        return if (USE_TEST_ADS) {
            context.getString(R.string.admob_test_app_id)
        } else {
            context.getString(R.string.admob_app_id)
        }
    }

    /**
     * هل الإعلانات مفعّلة؟ (ممكن تربطها بإعدادات Premium لاحقاً)
     */
    fun isAdsEnabled(): Boolean {
        // ⭐ مفيش إعلانات في نسخ الـdebug (كانت بتظهر إعلانات Google التجريبية فوق المحتوى)
        return !BuildConfig.DEBUG
    }
}