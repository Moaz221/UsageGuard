package com.example.usageguard.utils

import com.example.usageguard.ui.apps.AppItem
import kotlin.math.ceil

/**
 * كل حسابات الحد في مكان واحد، دوال pure (من غير Android) عشان تتختبر.
 */
object LimitEvaluator {

    fun percent(usedGB: Double, limitGB: Double): Double {
        if (limitGB <= 0.0) return 0.0
        return usedGB / limitGB
    }

    fun isOverThreshold(percent: Double, threshold: Double): Boolean = percent >= threshold

    fun isOverLimit(percent: Double): Boolean = percent >= 1.0

    /**
     * توقع كام يوم باقي على ما الباقة تخلص، بناءً على متوسط الاستهلاك اليومي.
     * بيرجع null لو مفيش بيانات كفاية.
     */
    fun daysUntilLimit(usedGB: Double, limitGB: Double, elapsedDays: Int): Int? {
        if (limitGB <= 0.0) return null
        val remaining = limitGB - usedGB
        if (remaining <= 0.0) return 0
        if (elapsedDays <= 0) return null

        val perDay = usedGB / elapsedDays
        if (perDay <= 0.0) return null

        return ceil(remaining / perDay).toInt().coerceAtLeast(1)
    }

    /**
     * اختيار التطبيقات اللي تتحجب لما نوصل للحد.
     * mode: TOP_3 (افتراضي) / VIDEO_ONLY / ALL_LIMITED
     */
    /**
     * تطبيقات ممنوع حجبها مهما كان استهلاكها: النظام، الـlauncher، خدمات جوجل الأساسية.
     * لو اتقفلت، الموبايل ممكن يبقى من غير نت أو من غير شاشة رئيسية.
     */
    private val CRITICAL_EXACT = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.shell",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher",
        "com.android.launcher3"
    )

    /**
     * بادئات البنية التحتية اللي بتموت لو اتحجبت: اتصال، شبكة، إشعارات، أذونات، كيبورد.
     * ⚠️ ممنوع نحط "com.android." كله هنا: كان بيخلي Chrome وباقي تطبيقات النظام
     * مستحيل تتحجب حتى لو المستخدم طلب بنفسه.
     */
    private val CRITICAL_PREFIXES = listOf(
        "com.android.systemui",
        "com.android.phone",
        "com.android.settings",
        "com.android.shell",
        "com.android.bluetooth",
        "com.android.networkstack",
        "com.android.providers.",
        "com.android.server.",
        "com.android.internal.",
        "com.android.permissioncontroller",
        "com.android.nfc",
        "com.android.ims",
        "com.android.cellbroadcast",
        "com.android.keychain",
        "com.android.certinstaller",
        "com.android.stk",
        "com.android.emergency",
        "com.android.dynsystem",
        "com.android.vpndialogs",
        "com.android.wallpaper",
        "com.android.launcher",
        "com.android.inputmethod",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.packageinstaller",
        "com.google.android.setupwizard",
        "com.google.android.networkstack",
        "com.google.android.permissioncontroller",
        "com.google.android.apps.nexuslauncher"
    )

    fun isCritical(packageName: String): Boolean =
        CRITICAL_EXACT.contains(packageName) || CRITICAL_PREFIXES.any { packageName.startsWith(it) }

    fun selectAutoBlock(
        apps: List<AppItem>,
        mode: String,
        protectedPackages: Set<String>,
        alreadyBlocked: Set<String>,
        selfPackage: String?,
        maxCount: Int? = null,
        launcherPackages: Set<String> = emptySet()
    ): List<AppItem> {
        val limit = maxCount ?: if (mode.uppercase() == "ALL_LIMITED") 10 else 3

        return apps
            .asSequence()
            .filter { it.usageBytes > 0L }
            .filter { selfPackage == null || it.packageName != selfPackage }
            .filter { !protectedPackages.contains(it.packageName) }
            .filter { !isCritical(it.packageName) }                 // 🛡️ نظام/لانشر/خدمات جوجل
            .filter { !launcherPackages.contains(it.packageName) }  // 🛡️ أي لانشر تاني
            .filter { !alreadyBlocked.contains(it.packageName) }
            .filter { mode.uppercase() != "VIDEO_ONLY" || it.isVideoApp }
            .sortedByDescending { it.usageBytes }
            .take(limit)
            .toList()
    }
}
