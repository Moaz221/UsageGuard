package com.example.usageguard.data.model

/**
 * كل الـ actions الممكنة لما المستخدم يضغط على زرار في insight.
 * بنستخدم sealed class عشان الـ compiler يحذرنا لو نسينا action.
 */
sealed class InsightAction {
    object BlockAll : InsightAction()
    object ActivateShield : InsightAction()
    object ViewStatistics : InsightAction()
    object SetAppLimits : InsightAction()
    object EnableSmartMode : InsightAction()
    object AddNightSchedule : InsightAction()
    
    data class BlockApp(val packageName: String) : InsightAction()
    data class ReviewApp(val packageName: String) : InsightAction()
    data class SetWifiOnly(val packageName: String) : InsightAction()
    
    object Unknown : InsightAction()

    companion object {
        /**
         * بيحول الـ actionRoute (string) لـ InsightAction.
         */
        fun fromRoute(route: String?): InsightAction {
            if (route.isNullOrBlank()) return Unknown
            
            return when {
                route == "block_all" -> BlockAll
                route == "activate_shield" -> ActivateShield
                route == "view_stats" -> ViewStatistics
                route == "set_app_limits" -> SetAppLimits
                route == "smart_mode" -> EnableSmartMode
                route == "add_night_schedule" -> AddNightSchedule
                
                route.startsWith("block:") -> BlockApp(route.removePrefix("block:"))
                route.startsWith("review:") -> ReviewApp(route.removePrefix("review:"))
                route.startsWith("wifi_only:") -> SetWifiOnly(route.removePrefix("wifi_only:"))
                
                else -> Unknown
            }
        }
    }
}
