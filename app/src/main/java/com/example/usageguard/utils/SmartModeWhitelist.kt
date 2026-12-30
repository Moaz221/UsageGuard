package com.example.usageguard.utils

/**
 * الوضع الذكي بيحجب كل حاجة ما عدا التطبيق اللي قدام المستخدم.
 * القاعدة اللي مينفعش تتكسر: عمرنا ما نحجب حاجة الموبايل محتاجها عشان يفضل شغال
 * (خدمات النظام اللي من غير واجهة، الكيبورد، اللانشر، الشاشة الرئيسية، خدمات جوجل).
 * ولو ماعرفناش نحدد التطبيق اللي قدام المستخدم، مانحجبش خالص (monitor-only).
 *
 * الدالة pure عشان تتختبر من غير أندرويد.
 */
object SmartModeWhitelist {

    /** بيانات التطبيق اللي بنحتاجها من الـPackageManager */
    data class InstalledApp(
        val packageName: String,
        val isSystem: Boolean,
        val hasLauncherActivity: Boolean
    )

    /**
     * التطبيقات اللي تتستثنى من الحجب في الوضع الذكي.
     *
     * @param apps كل التطبيقات المثبتة
     * @param imePackages لوحات المفاتيح المفعّلة (الكيبورد لازم يشتغل)
     * @param launcherPackages كل اللانشرات
     * @param protectedPackages التطبيقات اللي المستخدم حماها بنفسه
     * @param selfPackage تطبيقنا نفسه
     */
    fun compute(
        apps: List<InstalledApp>,
        imePackages: Set<String> = emptySet(),
        launcherPackages: Set<String> = emptySet(),
        protectedPackages: Set<String> = emptySet(),
        selfPackage: String? = null
    ): Set<String> {
        val installed = apps.mapTo(HashSet()) { it.packageName }
        val result = HashSet<String>()

        fun add(pkg: String?) {
            if (pkg != null && installed.contains(pkg)) result += pkg
        }

        add(selfPackage)
        protectedPackages.forEach { add(it) }
        imePackages.forEach { add(it) }
        launcherPackages.forEach { add(it) }

        apps.forEach { app ->
            when {
                LimitEvaluator.isCritical(app.packageName) -> result += app.packageName
                // تطبيق نظام من غير واجهة = خدمة خلفية (شبكة، بلوتوث، إشعارات، تصوير...)
                app.isSystem && !app.hasLauncherActivity -> result += app.packageName
            }
        }

        return result
    }

    /**
     * هل ينفع نبدأ الوضع الذكي؟ لو مفيش تطبيق نشط معروف، الحجب الكامل هيقفل الموبايل،
     * فالأمان إننا نرجع لـmonitor-only.
     */
    fun canBlockEverythingExcept(allowedApp: String?): Boolean =
        !allowedApp.isNullOrBlank()
}
